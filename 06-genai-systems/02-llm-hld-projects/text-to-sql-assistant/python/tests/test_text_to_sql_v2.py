import importlib.util
import os
import sys
import unittest


def _load(name, relpath):
    if name in sys.modules:
        return sys.modules[name]
    path = os.path.abspath(os.path.join(os.path.dirname(__file__), relpath))
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[name] = module
    spec.loader.exec_module(module)
    return module


tq = _load("text_to_sql_v2_rls", "../v2-extended/text_to_sql.py")

SCHEMAS = [
    tq.TableSchema(name="orders",
                   description="customer orders with order total and status",
                   columns=("order_id", "tenant_id", "total", "status")),
    tq.TableSchema(name="customers",
                   description="customer accounts with name and region",
                   columns=("customer_id", "tenant_id", "name", "region")),
]


class FixedSqlGenerator(tq.SqlGenerator):
    def __init__(self, sql):
        self.sql = sql

    def generate(self, question, schemas, error_feedback):
        return self.sql


def service_for(sql, warehouse=None):
    return tq.TextToSqlService(
        retriever=tq.FakeSchemaRetriever(SCHEMAS), generator=FixedSqlGenerator(sql),
        executor=tq.SandboxExecutor(warehouse if warehouse is not None else tq.build_demo_warehouse()))


class TestBoundRlsV2(unittest.TestCase):
    def test_the_tenant_is_a_bound_parameter_not_part_of_the_sql(self):
        sql, params = tq.enforce_row_level_security("SELECT total FROM orders", "acme")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = ?", sql)
        self.assertEqual(("acme",), params)
        self.assertNotIn("acme", sql)

    def test_a_quote_in_the_tenant_id_cannot_widen_the_query(self):
        hostile = "acme' OR '1'='1"
        result = service_for("SELECT total FROM orders").ask("order total", hostile)
        self.assertIsNone(result.error)
        self.assertEqual([], result.rows)  # no tenant has that name; nothing leaks
        self.assertNotIn("OR '1'", result.sql)

    def test_an_existing_where_with_or_is_wrapped_so_other_tenants_stay_out(self):
        sql = "SELECT total FROM orders WHERE status = 'shipped' OR status = 'pending'"
        wrapped, params = tq.enforce_row_level_security(sql, "acme")
        self.assertEqual("SELECT total FROM orders WHERE (status = 'shipped' OR "
                         "status = 'pending') AND tenant_id = ?", wrapped)
        result = service_for(sql).ask("order total", "acme")
        self.assertEqual([(99.5,), (12.0,)], result.rows)  # globex's shipped order is excluded

    def test_the_predicate_goes_before_order_by_and_limit(self):
        sql, params = tq.enforce_row_level_security(
            "SELECT total FROM orders ORDER BY total DESC LIMIT 1", "acme")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = ? ORDER BY total DESC LIMIT 1", sql)
        result = service_for("SELECT total FROM orders ORDER BY total DESC LIMIT 1").ask("order total", "acme")
        self.assertEqual([(99.5,)], result.rows)
        grouped, _ = tq.enforce_row_level_security(
            "SELECT status FROM orders WHERE total > 1 GROUP BY status ORDER BY status", "acme")
        self.assertEqual("SELECT status FROM orders WHERE (total > 1) AND tenant_id = ? "
                         "GROUP BY status ORDER BY status", grouped)

    def test_keywords_inside_quotes_and_parentheses_are_not_clause_boundaries(self):
        quoted, _ = tq.enforce_row_level_security(
            "SELECT total FROM orders WHERE status = 'order by' ORDER BY total", "acme")
        self.assertEqual("SELECT total FROM orders WHERE (status = 'order by') AND tenant_id = ? "
                         "ORDER BY total", quoted)
        nested, _ = tq.enforce_row_level_security(
            "SELECT total FROM orders WHERE order_id IN (SELECT order_id FROM orders LIMIT 5)", "acme")
        self.assertEqual("SELECT total FROM orders WHERE (order_id IN (SELECT order_id FROM orders "
                         "LIMIT 5)) AND tenant_id = ?", nested)

    def test_case_and_trailing_semicolon(self):
        sql, _ = tq.enforce_row_level_security("select total from orders where total > 1;", "acme")
        self.assertEqual("select total from orders WHERE (total > 1) AND tenant_id = ?", sql)
        sql, _ = tq.enforce_row_level_security("select total from orders order by total", "acme")
        self.assertEqual("select total from orders WHERE tenant_id = ? order by total", sql)

    def test_identifiers_that_contain_keywords_are_not_clauses(self):
        sql, _ = tq.enforce_row_level_security("SELECT order_limit, where_x FROM orders", "acme")
        self.assertEqual("SELECT order_limit, where_x FROM orders WHERE tenant_id = ?", sql)
    def test_every_tail_keyword_ends_the_where_condition(self):
        for tail in ("GROUP BY status", "HAVING total > 1", "ORDER BY total", "LIMIT 3",
                     "UNION SELECT total FROM orders", "INTERSECT SELECT total FROM orders",
                     "EXCEPT SELECT total FROM orders"):
            with_where, _ = tq.enforce_row_level_security(
                "SELECT total FROM orders WHERE total > 1 " + tail, "acme")
            self.assertEqual("SELECT total FROM orders WHERE (total > 1) AND tenant_id = ? " + tail,
                             with_where)
            without_where, _ = tq.enforce_row_level_security("SELECT total FROM orders " + tail, "acme")
            self.assertEqual("SELECT total FROM orders WHERE tenant_id = ? " + tail, without_where)

    def test_tail_keywords_match_in_any_case_and_with_extra_spaces(self):
        sql, _ = tq.enforce_row_level_security("SELECT total FROM orders group   by status", "acme")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = ? group   by status", sql)
        sql, _ = tq.enforce_row_level_security("SELECT total FROM orders Order\nBy total", "acme")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = ? Order\nBy total", sql)

    def test_a_where_after_a_union_is_left_alone(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT total FROM orders UNION SELECT total FROM orders WHERE total > 1", "acme")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = ? UNION "
                         "SELECT total FROM orders WHERE total > 1", sql)  # known limit: branch 2 unscoped

    def test_a_keyword_glued_to_other_letters_is_part_of_an_identifier(self):
        sql, _ = tq.enforce_row_level_security("SELECT rlimit, awhere, xorder by_x FROM orders", "acme")
        self.assertEqual("SELECT rlimit, awhere, xorder by_x FROM orders WHERE tenant_id = ?", sql)

    def test_a_condition_may_follow_where_without_a_space(self):
        sql, _ = tq.enforce_row_level_security("SELECT total FROM orders WHERE(total > 1)", "acme")
        self.assertEqual("SELECT total FROM orders WHERE ((total > 1)) AND tenant_id = ?", sql)
        sql, _ = tq.enforce_row_level_security("SELECT total FROM orders WHERE\ttotal > 1", "acme")
        self.assertEqual("SELECT total FROM orders WHERE (total > 1) AND tenant_id = ?", sql)

    def test_a_keyword_deep_inside_quoted_text_is_ignored(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT total FROM orders WHERE status = 'a order by b limit 1' ORDER BY total", "acme")
        self.assertEqual("SELECT total FROM orders WHERE (status = 'a order by b limit 1') "
                         "AND tenant_id = ? ORDER BY total", sql)

    def test_a_tail_keyword_after_a_closed_parenthesis_is_found(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT total FROM orders WHERE order_id IN (SELECT order_id FROM orders) ORDER BY total", "acme")
        self.assertEqual("SELECT total FROM orders WHERE (order_id IN (SELECT order_id FROM orders)) "
                         "AND tenant_id = ? ORDER BY total", sql)
        result = service_for(
            "SELECT total FROM orders WHERE order_id IN (SELECT order_id FROM orders) ORDER BY total"
        ).ask("order total", "acme")
        self.assertEqual([(12.0,), (99.5,)], result.rows)


    def test_failure_paths_keep_the_v1_guards(self):
        with self.assertRaises(tq.SafetyError):
            tq.enforce_row_level_security("SELECT 1", "")
        result = service_for("DROP TABLE orders").ask("order total", "acme")
        self.assertEqual("only SELECT statements are allowed", result.error)
        with self.assertRaises(tq.SafetyError):
            service_for("SELECT total FROM orders").ask("order total", "")

    def test_the_main_path_and_self_correction_still_work(self):
        service = tq.TextToSqlService(
            retriever=tq.FakeSchemaRetriever(SCHEMAS),
            generator=tq.BrokenThenFixedGenerator(tq.FakeSqlGenerator({"revenue": "total"})),
            executor=tq.SandboxExecutor(tq.build_demo_warehouse()))
        result = service.ask("show order revenue", "acme")
        self.assertEqual((result.error, result.corrections), (None, 1))
        self.assertEqual([(99.5,), (12.0,)], result.rows)
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = ?", result.sql)


if __name__ == "__main__":
    unittest.main()
