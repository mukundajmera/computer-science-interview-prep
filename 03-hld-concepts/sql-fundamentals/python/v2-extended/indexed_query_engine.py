from typing import Any, Callable, Dict, List, Optional, Set


class Column:
    def __init__(self, name: str, col_type: type, primary_key: bool = False, unique: bool = False):
        self.name = name
        self.col_type = col_type
        self.primary_key = primary_key
        self.unique = unique


class Table:
    """Rows keyed by an increasing row id, plus optional secondary indexes.

    An index maps column value -> set of row ids. Results are always returned in row id
    (insertion) order, so an index lookup returns exactly what a full scan would.
    Unique and primary key columns get an index automatically, so constraint checks are
    O(1) instead of a scan of every row.
    """

    def __init__(self, name: str, columns: List[Column]):
        self.name = name
        self.columns = {col.name: col for col in columns}
        self.rows: Dict[int, Dict[str, Any]] = {}
        self.next_id = 0
        self.rows_scanned = 0
        self.primary_keys = [c.name for c in columns if c.primary_key]
        self.unique_columns = [c.name for c in columns if c.unique or c.primary_key]
        self.indexes: Dict[str, Dict[Any, Set[int]]] = {}
        for name_ in self.unique_columns:
            self.indexes[name_] = {}

    def create_index(self, col_name: str) -> None:
        if col_name not in self.columns:
            raise ValueError(f"Unknown column '{col_name}'")
        if col_name in self.indexes:
            return
        index: Dict[Any, Set[int]] = {}
        for rid, row in self.rows.items():
            index.setdefault(row[col_name], set()).add(rid)
        self.indexes[col_name] = index

    def drop_index(self, col_name: str) -> None:
        if col_name in self.unique_columns:
            raise ValueError(f"Cannot drop index on unique column '{col_name}'")
        self.indexes.pop(col_name, None)

    def _index_add(self, rid: int, row: Dict[str, Any]) -> None:
        for col_name, index in self.indexes.items():
            index.setdefault(row[col_name], set()).add(rid)

    def _index_remove(self, rid: int, row: Dict[str, Any]) -> None:
        for col_name, index in self.indexes.items():
            bucket = index[row[col_name]]
            bucket.discard(rid)
            if not bucket:
                del index[row[col_name]]

    def _validate_row(self, row: Dict[str, Any], is_update: bool = False, own_id: Optional[int] = None) -> None:
        for col_name, value in row.items():
            if col_name in self.columns:
                col = self.columns[col_name]
                if value is not None and not isinstance(value, col.col_type):
                    raise ValueError(f"Column '{col_name}' expects {col.col_type.__name__}, got {type(value).__name__}")
        # Primary keys can never be null, on insert or when an update sets one to None
        for pk in self.primary_keys:
            if row.get(pk) is None:
                raise ValueError(f"Primary key '{pk}' cannot be null")
        for col_name in self.unique_columns:
            value = row.get(col_name)
            if value is None:
                continue
            owners = self.indexes[col_name].get(value, set())
            if owners - {own_id}:
                raise ValueError(f"Unique constraint failed for column '{col_name}'")

    def insert(self, row: Dict[str, Any]) -> None:
        full_row = {col_name: row.get(col_name) for col_name in self.columns}
        self._validate_row(full_row)
        rid = self.next_id
        self.next_id += 1
        self.rows[rid] = full_row
        self._index_add(rid, full_row)

    def update(self, predicate: Callable[[Dict[str, Any]], bool], updates: Dict[str, Any]) -> None:
        for rid in list(self.rows):
            row = self.rows[rid]
            if predicate(row):
                new_row = dict(row)
                new_row.update(updates)
                self._validate_row(new_row, is_update=True, own_id=rid)
                self._index_remove(rid, row)
                row.update(updates)
                self._index_add(rid, row)

    def delete(self, predicate: Callable[[Dict[str, Any]], bool]) -> None:
        for rid in [r for r, row in self.rows.items() if predicate(row)]:
            self._index_remove(rid, self.rows[rid])
            del self.rows[rid]

    def select(self, predicate: Optional[Callable[[Dict[str, Any]], bool]] = None) -> List[Dict[str, Any]]:
        self.rows_scanned += len(self.rows)
        return [dict(r) for r in self.rows.values() if predicate is None or predicate(r)]

    def select_eq(self, col_name: str, value: Any) -> List[Dict[str, Any]]:
        """Equality lookup. Uses the index when there is one, otherwise scans."""
        if col_name not in self.columns:
            raise ValueError(f"Unknown column '{col_name}'")
        if col_name in self.indexes:
            rids = sorted(self.indexes[col_name].get(value, ()))
            self.rows_scanned += len(rids)
            return [dict(self.rows[rid]) for rid in rids]
        return self.select(lambda r: r[col_name] == value)


class Database:
    def __init__(self):
        self.tables: Dict[str, Table] = {}

    def create_table(self, table: Table) -> None:
        self.tables[table.name] = table

    def create_index(self, table_name: str, col_name: str) -> None:
        self.tables[table_name].create_index(col_name)

    def insert(self, table_name: str, row: Dict[str, Any]) -> None:
        self.tables[table_name].insert(row)

    def update(self, table_name: str, predicate: Callable[[Dict[str, Any]], bool], updates: Dict[str, Any]) -> None:
        self.tables[table_name].update(predicate, updates)

    def delete(self, table_name: str, predicate: Callable[[Dict[str, Any]], bool]) -> None:
        self.tables[table_name].delete(predicate)

    def select(self, table_name: str, predicate: Optional[Callable[[Dict[str, Any]], bool]] = None) -> List[Dict[str, Any]]:
        return self.tables[table_name].select(predicate)

    def select_eq(self, table_name: str, col_name: str, value: Any) -> List[Dict[str, Any]]:
        return self.tables[table_name].select_eq(col_name, value)

    def index_join(self, left: str, right: str, left_col: str, right_col: str) -> List[Dict[str, Any]]:
        """Equi-join: scan the left table, probe an index on the right column (built if missing).

        Rows whose left key is NULL (None) are skipped: NULL is not equal to anything.
        """
        t1 = self.tables[left]
        t2 = self.tables[right]
        t2.create_index(right_col)
        result = []
        for row1 in t1.select():
            if row1[left_col] is None:
                continue  # SQL: NULL never equals NULL, so a null key matches nothing
            for row2 in t2.select_eq(right_col, row1[left_col]):
                merged = {f"{left}.{k}": v for k, v in row1.items()}
                merged.update({f"{right}.{k}": v for k, v in row2.items()})
                result.append(merged)
        return result
