"""
Text-to-SQL Analytics Assistant - v2-extended: bound, clause-aware RLS.

v2 adds ONE capability over v1: a safer row-level-security step.
DESIGN 6 says RLS appends a WHERE clause and the design diagram says the
predicate is parameterized. v1 pastes the tenant id into the SQL text
(a quote in the id changes the query) and appends " AND tenant_id = ..."
to the end of the statement, so a WHERE with OR lets other tenants'
rows through and a trailing ORDER BY or LIMIT breaks the query. In v2
enforce_row_level_security returns (sql, params): the tenant id is a
bound ``?`` value, an existing WHERE condition is wrapped in
parentheses, and the predicate goes before any top-level GROUP BY,
HAVING, ORDER BY or LIMIT. It fails closed
with SafetyError on SQL it cannot scope safely: comments, query
placeholders (?, :name, $n, $name, @name), backtick or bracket quoting,
unclosed quotes and anything with a second SELECT keyword
(UNION, INTERSECT, EXCEPT, subqueries, CTEs). SandboxExecutor takes the params.

This is NOT a security boundary against adversarial SQL. The guard is
a small text scanner (it masks quoted text and tracks parentheses), not
a SQL parser, and it only appends a predicate: it does not check which
tables or columns the statement touches. Other v1 behavior is unchanged.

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
from dataclasses import dataclass, field
from typing import Any, Dict, List, Optional, Tuple

MAX_CORRECTION_ATTEMPTS = 2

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


_TAIL_RE = re.compile(
    r"^(group\s+by|having|order\s+by|limit)\b", re.IGNORECASE)
_WHERE_RE = re.compile(r"^where\b", re.IGNORECASE)


def _mask_quoted(sql: str) -> str:
    """
    Same-length copy of ``sql`` with the text inside '...' and "..." blanked.
    Fails closed on a backtick or square bracket outside a string (other
    identifier quoting this scanner does not understand) and on an unclosed
    quote.
    """
    out = []
    quote = ""
    for char in sql:
        if quote:
            if char == quote:
                quote = ""
                out.append(char)
            else:
                out.append(" ")
        else:
            if char in ("`", "[", "]"):
                raise SafetyError("backtick and bracket quoting are not allowed")
            if char in ("'", '"'):
                quote = char
            out.append(char)
    if quote:
        raise SafetyError("unbalanced quote")
    return "".join(out)


_SELECT_RE = re.compile(r"\bselect\b", re.IGNORECASE)


def _reject_unscopable(masked: str) -> None:
    """Fails closed on SQL the predicate cannot be added to safely."""
    if re.search(r"--|/\*", masked):
        raise SafetyError("SQL comments are not allowed")
    if re.search(r"\?|:[a-z_]|[$@][a-z_0-9]", masked, re.IGNORECASE):
        raise SafetyError("query parameters are not allowed")
    if len(_SELECT_RE.findall(masked)) != 1:
        raise SafetyError("only a single SELECT is allowed")
    depth = 0
    for char in masked:
        if char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
            if depth < 0:
                break
    if depth != 0:
        raise SafetyError("unbalanced parentheses")


def _top_level_positions(masked: str) -> Tuple[Optional[int], Optional[int]]:
    """
    Returns (where_start, tail_start): the offsets of the first top-level
    WHERE and of the first top-level tail keyword (GROUP BY, ORDER BY,
    LIMIT) after it, ignoring parentheses. ``masked`` has its quoted
    text blanked (see _mask_quoted).
    """
    depth = 0
    where_start: Optional[int] = None
    tail_start: Optional[int] = None
    index = 0
    while index < len(masked):
        char = masked[index]
        if char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
        elif depth == 0 and (index == 0 or not (masked[index - 1].isalnum() or masked[index - 1] == "_")):
            rest = masked[index:]
            if where_start is None and _WHERE_RE.match(rest):
                where_start = index
            elif tail_start is None and _TAIL_RE.match(rest):
                tail_start = index
                break
        index += 1
    return where_start, tail_start


def _checked(final_sql: str) -> str:
    """Last check on the rewritten SQL: one placeholder, no comment marker."""
    masked = _mask_quoted(final_sql)
    if masked.count("?") != 1 or re.search(r"--|/\*", masked):
        raise SafetyError("rewritten SQL is not scoped to exactly one tenant parameter")
    return final_sql


def enforce_row_level_security(sql: str, tenant_id: str) -> Tuple[str, Tuple[str, ...]]:
    """
    Adds the tenant predicate (DESIGN 6) as a bound parameter. Returns
    (sql, params). An existing top-level WHERE condition is wrapped in
    parentheses so an OR cannot bypass the predicate.
    """
    if not tenant_id:
        raise SafetyError("tenant_id is required for row-level security")
    stripped = sql.strip().rstrip(";")
    masked = _mask_quoted(stripped)
    _reject_unscopable(masked)
    where_start, tail_start = _top_level_positions(masked)
    head = stripped if tail_start is None else stripped[:tail_start].rstrip()
    tail = "" if tail_start is None else " " + stripped[tail_start:]
    if where_start is None:
        return _checked("%s WHERE tenant_id = ?%s" % (head, tail)), (tenant_id,)
    condition = head[where_start + len("where"):].strip()
    prefix = head[:where_start].rstrip()
    return _checked("%s WHERE (%s) AND tenant_id = ?%s" % (prefix, condition, tail)), (tenant_id,)


class SandboxExecutor:
    """Read-only sandbox over an in-memory SQLite warehouse."""

    def __init__(self, connection: sqlite3.Connection):
        self._connection = connection

    def execute(self, sql: str, params: Tuple[Any, ...] = ()) -> List[Tuple[Any, ...]]:
        cursor = self._connection.execute(sql, params)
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
                 max_corrections: int = MAX_CORRECTION_ATTEMPTS):
        if top_k <= 0 or max_corrections < 0:
            raise ValueError("top_k must be positive, max_corrections >= 0")
        self._retriever = retriever
        self._generator = generator
        self._executor = executor
        self._top_k = top_k
        self._max_corrections = max_corrections
        self._cache: Dict[Tuple[str, str], QueryResult] = {}
        # Execution-accuracy log (DESIGN 7): (question, success).
        self.execution_log: List[Tuple[str, bool]] = []

    def ask(self, question: str, tenant_id: str) -> QueryResult:
        if not question or not question.strip():
            raise ValueError("question cannot be empty")
        if not tenant_id:
            raise SafetyError("tenant_id is required")
        question = question.strip()
        key = (question, tenant_id)
        cached = self._cache.get(key)
        if cached is not None:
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
                safe_sql, params = enforce_row_level_security(sql, tenant_id)
                try:
                    rows = self._executor.execute(safe_sql, params)
                    result = QueryResult(question=question, sql=safe_sql,
                                         rows=rows, corrections=corrections)
                    self._cache[key] = result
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
