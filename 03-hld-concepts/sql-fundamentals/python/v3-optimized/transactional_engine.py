from typing import Any, Callable, Dict, List, Optional, Tuple


class Column:
    def __init__(self, name: str, col_type: type, primary_key: bool = False, unique: bool = False):
        self.name = name
        self.col_type = col_type
        self.primary_key = primary_key
        self.unique = unique


Undo = Callable[[], None]


class Table:
    """Rows plus undo-returning writes.

    Every write returns a list of undo callables. Applying them in reverse order puts the
    table back exactly as it was, including row order. The database collects these into a
    transaction log, and also uses them to make each single statement all-or-nothing.
    """

    def __init__(self, name: str, columns: List[Column]):
        self.name = name
        self.columns = {col.name: col for col in columns}
        self.rows: List[Dict[str, Any]] = []
        self.primary_keys = [c.name for c in columns if c.primary_key]
        self.unique_columns = [c.name for c in columns if c.unique or c.primary_key]

    def _validate(self, row: Dict[str, Any], is_update: bool, original: Optional[Dict[str, Any]]) -> None:
        for col_name, value in row.items():
            if col_name in self.columns and value is not None:
                col = self.columns[col_name]
                if not isinstance(value, col.col_type):
                    raise ValueError(f"Column '{col_name}' expects {col.col_type.__name__}, got {type(value).__name__}")
        # Primary keys can never be null, on insert or when an update sets one to None
        for pk in self.primary_keys:
            if row.get(pk) is None:
                raise ValueError(f"Primary key '{pk}' cannot be null")
        for col_name in self.unique_columns:
            value = row.get(col_name)
            if value is None:
                continue
            for other in self.rows:
                if other is not original and other.get(col_name) == value:
                    raise ValueError(f"Unique constraint failed for column '{col_name}'")

    def insert(self, row: Dict[str, Any], undo: List[Undo]) -> None:
        full_row = {name: row.get(name) for name in self.columns}
        self._validate(full_row, False, None)
        self.rows.append(full_row)

        def remove() -> None:
            self.rows = [r for r in self.rows if r is not full_row]

        undo.append(remove)

    def update(self, predicate: Callable[[Dict[str, Any]], bool], updates: Dict[str, Any], undo: List[Undo]) -> None:
        for row in self.rows:
            if predicate(row):
                new_row = dict(row)
                new_row.update(updates)
                self._validate(new_row, True, row)
                before = dict(row)
                row.update(updates)
                undo.append(lambda r=row, b=before: (r.clear(), r.update(b)))

    def delete(self, predicate: Callable[[Dict[str, Any]], bool], undo: List[Undo]) -> None:
        removed: List[Tuple[int, Dict[str, Any]]] = [(i, r) for i, r in enumerate(self.rows) if predicate(r)]
        self.rows = [r for r in self.rows if not predicate(r)]

        def restore() -> None:
            for index, row in removed:  # ascending, so each insert lands at its old index
                self.rows.insert(index, row)

        undo.append(restore)

    def select(self, predicate: Optional[Callable[[Dict[str, Any]], bool]] = None) -> List[Dict[str, Any]]:
        return [dict(r) for r in self.rows if predicate is None or predicate(r)]


class Database:
    """Single-connection transactions: begin, commit, rollback and named savepoints."""

    def __init__(self):
        self.tables: Dict[str, Table] = {}
        self._log: Optional[List[Undo]] = None
        self._savepoints: List[Tuple[str, int]] = []

    @property
    def in_transaction(self) -> bool:
        return self._log is not None

    def create_table(self, table: Table) -> None:
        self.tables[table.name] = table

    def begin(self) -> None:
        if self._log is not None:
            raise RuntimeError("Transaction already active")
        self._log = []

    def commit(self) -> None:
        self._require_tx()
        self._end()

    def rollback(self) -> None:
        self._require_tx()
        self._unwind(0)
        self._end()

    def savepoint(self, name: str) -> None:
        self._require_tx()
        self._savepoints.append((name, len(self._log)))

    def rollback_to(self, name: str) -> None:
        self._require_tx()
        for i in range(len(self._savepoints) - 1, -1, -1):
            if self._savepoints[i][0] == name:
                self._unwind(self._savepoints[i][1])
                del self._savepoints[i + 1:]  # the savepoint itself stays usable
                return
        raise KeyError(f"Unknown savepoint '{name}'")

    def _end(self) -> None:
        self._log = None
        self._savepoints = []

    def _require_tx(self) -> None:
        if self._log is None:
            raise RuntimeError("No active transaction")

    def _unwind(self, keep: int) -> None:
        while len(self._log) > keep:
            self._log.pop()()

    def _run(self, action: Callable[[List[Undo]], None]) -> None:
        undo: List[Undo] = []
        try:
            action(undo)
        except Exception:
            for fn in reversed(undo):  # a failed statement leaves no partial effect
                fn()
            raise
        if self._log is not None:
            self._log.extend(undo)

    def insert(self, table_name: str, row: Dict[str, Any]) -> None:
        self._run(lambda undo: self.tables[table_name].insert(row, undo))

    def update(self, table_name: str, predicate: Callable[[Dict[str, Any]], bool], updates: Dict[str, Any]) -> None:
        self._run(lambda undo: self.tables[table_name].update(predicate, updates, undo))

    def delete(self, table_name: str, predicate: Callable[[Dict[str, Any]], bool]) -> None:
        self._run(lambda undo: self.tables[table_name].delete(predicate, undo))

    def select(self, table_name: str, predicate: Optional[Callable[[Dict[str, Any]], bool]] = None) -> List[Dict[str, Any]]:
        return self.tables[table_name].select(predicate)
