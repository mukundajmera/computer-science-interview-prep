"""
Text-to-SQL Analytics Assistant - v3-optimized: bounded, normalized cache.

v3 adds ONE capability over v1: a better cache. DESIGN 8 expects caching
to cut model calls, but the v1 cache keys on the exact question text and
never evicts, so "Show Orders" and "show   orders" each pay for a model
call and the cache grows without limit. In v3 the key is the tenant plus
the question lower-cased with runs of whitespace collapsed to one space,
and the cache holds at most max_cache_entries results with
least-recently-used eviction (a hit refreshes the entry). cache_hits and
cache_misses count lookups. Known limits: case folding treats questions
that differ only by case as the same (wrong if a question carries a
case-sensitive literal), there is no expiry when warehouse data changes,
and the other v1 behavior is unchanged.

The smallest in-memory version of the system in DESIGN.md:

    question -> cache check -> schema retrieval (RAG over table docs)
             -> semantic layer -> SQL generation (LLM stub)
             -> validation (read-only AST guard) -> RLS WHERE clause
             -> sandbox execution (in-memory SQLite)
             -> self-correction loop on execution error

The LLM sits behind a small interface and the bundled generator is a
deterministic fake: no network, no provider SDK, standard library only,
Python 3.8-safe (sqlite3 is the in-memory stand-in for the data
warehouse). The fake makes no quality claims; it exists so retrieval,
validation, row-level security, self-correction, caching and
execution-accuracy logging are testable offline. Nothing here calls a
real LLM or a real warehouse.
"""

import re
import sqlite3
from abc import ABC, abstractmethod
from collections import OrderedDict
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional, Tuple

MAX_CORRECTION_ATTEMPTS = 2
DEFAULT_CACHE_ENTRIES = 128

# Read-only guard: only SELECT/WITH statements may run (DESIGN 6).
_FORBIDDEN = re.compile(
    r"\b(insert|update|delete|drop|alter|create|truncate|replace|attach|pragma)\b",
    re.IGNORECASE)
_WORD_RE = re.compile(r"[a-z0-9]+")


class SafetyError(Exception):
    """The SQL failed the read-only guard or RLS enforcement."""


class GenerationError(Exception):
    """The generator could not produce correctable SQL."""


@dataclass(frozen=True)
class TableSchema:
    """One table's schema document for retrieval."""
    name: str
    description: str
    columns: Tuple[str, ...]


@dataclass
class QueryResult:
    """The assistant's answer for one question."""
    question: str
    sql: Optional[str]
    rows: List[Tuple[Any, ...]]
    cached: bool = False
    corrections: int = 0
    error: Optional[str] = None


# --- Model-call interfaces (fakes are deterministic, offline) -----------------


class SchemaRetriever(ABC):
    """Schema retrieval (RAG) interface."""

    @abstractmethod
    def retrieve(self, question: str, top_k: int) -> List[TableSchema]:
        """Returns the top-k relevant table schemas."""


class SqlGenerator(ABC):
    """SQL generation model interface."""

    @abstractmethod
    def generate(self, question: str, schemas: List[TableSchema],
                 error_feedback: Optional[str]) -> str:
        """Returns candidate SQL; error_feedback is set on corrections."""


class FakeSchemaRetriever(SchemaRetriever):
    """Fake vector retrieval: word overlap over table descriptions."""

    def __init__(self, schemas: List[TableSchema]):
        if not schemas:
            raise ValueError("schemas cannot be empty")
        self._schemas = list(schemas)

    def retrieve(self, question: str, top_k: int) -> List[TableSchema]:
        if top_k <= 0:
            raise ValueError("top_k must be positive")
        terms = set(_WORD_RE.findall(question.lower()))

        def score(schema: TableSchema) -> float:
            doc_terms = set(_WORD_RE.findall(
                (schema.description + " " + " ".join(schema.columns)).lower()))
            return len(terms & doc_terms) / max(1, len(terms))

        ranked = sorted(self._schemas, key=lambda s: (-score(s), s.name))
        return ranked[:top_k]


class FakeSqlGenerator(SqlGenerator):
    """
    Fake generator: builds a SELECT over the best-matching schema from
    the semantic layer mapping. With error feedback mentioning
    'no such column', it falls back to the table's first column (the
    self-correction path).
    """

    def __init__(self, semantic_layer: Optional[Dict[str, str]] = None):
        # Business term -> column name (DESIGN: semantic layer mapping).
        self._semantic_layer = semantic_layer or {}

    def generate(self, question: str, schemas: List[TableSchema],
                 error_feedback: Optional[str]) -> str:
        if not schemas:
            raise GenerationError("no schema retrieved for the question")
        table = schemas[0]
        column = None
        for term, mapped in self._semantic_layer.items():
            if term in question.lower() and mapped in table.columns:
                column = mapped
                break
        if column is None:
            column = table.columns[0]
        # Correction path: the mapping already yields a known column, so it
        # wins; the fallback stays the table's first column.
        return "SELECT %s FROM %s" % (column, table.name)


class BrokenThenFixedGenerator(SqlGenerator):
    """
    Test/demo double: emits SQL with a bogus column first, then corrects
    it when the executor's error is fed back.
    """

    def __init__(self, inner: FakeSqlGenerator):
        self._inner = inner
        self.attempts = 0

    def generate(self, question: str, schemas: List[TableSchema],
                 error_feedback: Optional[str]) -> str:
        self.attempts += 1
        if error_feedback is None:
            return "SELECT nonexistent_column FROM %s" % schemas[0].name
        return self._inner.generate(question, schemas, error_feedback)


# --- Validation, RLS, execution -------------------------------------------------


def validate_read_only(sql: str) -> None:
    """The read-only AST guard (DESIGN 6): SELECT/WITH only."""
    stripped = sql.strip().rstrip(";")
    if not stripped:
        raise SafetyError("empty SQL")
    first = stripped.split(None, 1)[0].lower()
    if first not in ("select", "with"):
        raise SafetyError("only SELECT statements are allowed")
    match = _FORBIDDEN.search(stripped)
    if match:
        raise SafetyError("forbidden statement keyword: %s" % match.group(0))


def enforce_row_level_security(sql: str, tenant_id: str) -> str:
    """Appends the tenant predicate (DESIGN 6: RLS via WHERE clause)."""
    if not tenant_id:
        raise SafetyError("tenant_id is required for row-level security")
    stripped = sql.strip().rstrip(";")
    if re.search(r"\bwhere\b", stripped, re.IGNORECASE):
        return "%s AND tenant_id = '%s'" % (stripped, tenant_id)
    return "%s WHERE tenant_id = '%s'" % (stripped, tenant_id)


class SandboxExecutor:
    """Read-only sandbox over an in-memory SQLite warehouse."""

    def __init__(self, connection: sqlite3.Connection):
        self._connection = connection

    def execute(self, sql: str) -> List[Tuple[Any, ...]]:
        cursor = self._connection.execute(sql)
        return cursor.fetchall()


# --- Orchestrator -----------------------------------------------------------------


class TextToSqlService:
    """
    The Text2SQL service from the architecture diagram: cache, schema
    retrieval, generation, validation, RLS, sandbox execution, and the
    self-correction loop that feeds execution errors back to the
    generator (DESIGN 7).
    """

    def __init__(self, retriever: SchemaRetriever, generator: SqlGenerator,
                 executor: SandboxExecutor, top_k: int = 3,
                 max_corrections: int = MAX_CORRECTION_ATTEMPTS,
                 max_cache_entries: int = DEFAULT_CACHE_ENTRIES):
        if top_k <= 0 or max_corrections < 0:
            raise ValueError("top_k must be positive, max_corrections >= 0")
        if max_cache_entries <= 0:
            raise ValueError("max_cache_entries must be positive")
        self._retriever = retriever
        self._generator = generator
        self._executor = executor
        self._top_k = top_k
        self._max_corrections = max_corrections
        self._max_cache_entries = max_cache_entries
        self._cache: "OrderedDict[Tuple[str, str], QueryResult]" = OrderedDict()
        self.cache_hits = 0
        self.cache_misses = 0
        # Execution-accuracy log (DESIGN 7): (question, success).
        self.execution_log: List[Tuple[str, bool]] = []

    def ask(self, question: str, tenant_id: str) -> QueryResult:
        if not question or not question.strip():
            raise ValueError("question cannot be empty")
        if not tenant_id:
            raise SafetyError("tenant_id is required")
        question = question.strip()
        key = (" ".join(question.lower().split()), tenant_id)
        cached = self._cache.get(key)
        if cached is None:
            self.cache_misses += 1
        else:
            self.cache_hits += 1
            self._cache.move_to_end(key)
            return QueryResult(question=question, sql=cached.sql,
                               rows=list(cached.rows), cached=True,
                               corrections=cached.corrections)

        try:
            schemas = self._retriever.retrieve(question, self._top_k)
            feedback: Optional[str] = None
            corrections = 0
            while True:
                sql = self._generator.generate(question, schemas, feedback)
                validate_read_only(sql)
                safe_sql = enforce_row_level_security(sql, tenant_id)
                try:
                    rows = self._executor.execute(safe_sql)
                    result = QueryResult(question=question, sql=safe_sql,
                                         rows=rows, corrections=corrections)
                    self._cache[key] = result
                    self._cache.move_to_end(key)
                    while len(self._cache) > self._max_cache_entries:
                        self._cache.popitem(last=False)
                    self.execution_log.append((question, True))
                    return result
                except sqlite3.Error as exc:
                    self.execution_log.append((question, False))
                    if corrections >= self._max_corrections:
                        return QueryResult(question=question, sql=safe_sql,
                                           rows=[], corrections=corrections,
                                           error="execution failed: %s" % exc)
                    corrections += 1
                    feedback = str(exc)
        except (SafetyError, GenerationError) as exc:
            self.execution_log.append((question, False))
            return QueryResult(question=question, sql=None, rows=[],
                               error=str(exc))


def build_demo_warehouse() -> sqlite3.Connection:
    """A tiny in-memory warehouse used by the tests and examples."""
    connection = sqlite3.Connection(":memory:")
    connection.execute(
        "CREATE TABLE orders (order_id INTEGER, tenant_id TEXT, total REAL, status TEXT)")
    connection.execute(
        "CREATE TABLE customers (customer_id INTEGER, tenant_id TEXT, name TEXT, region TEXT)")
    connection.executemany(
        "INSERT INTO orders VALUES (?, ?, ?, ?)",
        [(1, "acme", 99.50, "shipped"), (2, "acme", 12.00, "pending"),
         (3, "globex", 250.00, "shipped")])
    connection.executemany(
        "INSERT INTO customers VALUES (?, ?, ?, ?)",
        [(1, "acme", "Ada", "west"), (2, "globex", "Grace", "east")])
    return connection
