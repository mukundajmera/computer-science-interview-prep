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


tq = _load("text_to_sql_v1", "../v1-basic/text_to_sql.py")


SCHEMAS = [
    tq.TableSchema(name="orders",
                   description="customer orders with order total and status",
                   columns=("order_id", "tenant_id", "total", "status")),
    tq.TableSchema(name="customers",
                   description="customer accounts with name and region",
                   columns=("customer_id", "tenant_id", "name", "region")),
]


def make_service(generator=None, warehouse=None):
    return tq.TextToSqlService(
        retriever=tq.FakeSchemaRetriever(SCHEMAS),
        generator=generator if generator is not None else tq.FakeSqlGenerator(
            semantic_layer={"revenue": "total", "total": "total"}),
        executor=tq.SandboxExecutor(warehouse if warehouse is not None
                                    else tq.build_demo_warehouse()))


class TestTextToSqlV1(unittest.TestCase):
    def test_main_path_question_to_rows_with_rls(self):
        service = make_service()
        result = service.ask("show order revenue", tenant_id="acme")
        self.assertIsNone(result.error)
        self.assertEqual(0, result.corrections)
        self.assertFalse(result.cached)
        # Semantic layer mapped 'revenue' -> total, retrieval chose orders.
        self.assertIn("SELECT total FROM orders", result.sql)
        # RLS appended the tenant predicate.
        self.assertIn("tenant_id = 'acme'", result.sql)
        # Only acme's rows come back (row-level security works).
        self.assertEqual([(99.5,), (12.0,)], result.rows)

    def test_rls_isolates_tenants(self):
        warehouse = tq.build_demo_warehouse()
        acme = make_service(warehouse=warehouse).ask("order status", "acme")
        globex = make_service(warehouse=warehouse).ask("order status", "globex")
        self.assertEqual(2, len(acme.rows))
        self.assertEqual(1, len(globex.rows))

    def test_cache_serves_repeated_question(self):
        service = make_service()
        first = service.ask("order status", "acme")
        second = service.ask("order status", "acme")
        self.assertFalse(first.cached)
        self.assertTrue(second.cached)
        self.assertEqual(first.rows, second.rows)
        self.assertEqual(first.sql, second.sql)

    def test_self_correction_loop_recovers_from_execution_error(self):
        broken = tq.BrokenThenFixedGenerator(
            tq.FakeSqlGenerator(semantic_layer={"revenue": "total"}))
        service = make_service(generator=broken)
        result = service.ask("show order revenue", tenant_id="acme")
        self.assertIsNone(result.error)
        self.assertEqual(1, result.corrections)
        self.assertEqual(2, broken.attempts)
        self.assertEqual([(99.5,), (12.0,)], result.rows)
        # The failed attempt was logged before the success (accuracy log).
        outcomes = [ok for _, ok in service.execution_log]
        self.assertEqual([False, True], outcomes)

    def test_failure_path_destructive_sql_blocked(self):
        for sql in ("DROP TABLE orders",
                    "DELETE FROM orders WHERE 1=1",
                    "UPDATE orders SET total = 0",
                    "INSERT INTO orders VALUES (9, 'x', 1.0, 'y')"):
            with self.assertRaises(tq.SafetyError):
                tq.validate_read_only(sql)
        # A generator that emits destructive SQL gets a clean blocked result.
        class MaliciousGenerator(tq.SqlGenerator):
            def generate(self, question, schemas, error_feedback):
                return "DELETE FROM orders"
        service = make_service(generator=MaliciousGenerator())
        result = service.ask("delete everything", "acme")
        self.assertIsNotNone(result.error)
        self.assertIsNone(result.sql)
        # The warehouse is untouched.
        rows = tq.build_demo_warehouse().execute("SELECT COUNT(*) FROM orders").fetchall()
        self.assertEqual([(3,)], rows)

    def test_failure_path_permanently_broken_sql_surfaces_error(self):
        class AlwaysBrokenGenerator(tq.SqlGenerator):
            def generate(self, question, schemas, error_feedback):
                return "SELECT nope FROM orders"
        service = make_service(generator=AlwaysBrokenGenerator())
        result = service.ask("order status", "acme")
        self.assertIsNotNone(result.error)
        self.assertIn("execution failed", result.error)
        self.assertEqual(tq.MAX_CORRECTION_ATTEMPTS, result.corrections)

    def test_retrieval_picks_relevant_table(self):
        retriever = tq.FakeSchemaRetriever(SCHEMAS)
        top = retriever.retrieve("customer name and region", top_k=1)
        self.assertEqual("customers", top[0].name)

    def test_validation(self):
        service = make_service()
        with self.assertRaises(ValueError):
            service.ask("   ", "acme")
        with self.assertRaises(tq.SafetyError):
            service.ask("order status", "")
        with self.assertRaises(tq.SafetyError):
            tq.validate_read_only("")


class FixedSqlGenerator(tq.SqlGenerator):
    def __init__(self, sql):
        self._sql = sql

    def generate(self, question, schemas, error_feedback):
        return self._sql


class TestRowLevelSecurityPlacementV1(unittest.TestCase):
    def ask(self, sql, tenant):
        service = make_service(generator=FixedSqlGenerator(sql))
        return service.ask("order status", tenant)

    def test_predicate_goes_before_group_order_and_limit_with_exact_text(self):
        f = tq.enforce_row_level_security
        self.assertEqual("SELECT a FROM t WHERE tenant_id = 'acme'", f("SELECT a FROM t;", "acme"))
        self.assertEqual("SELECT a FROM t WHERE (x=1 OR y=2) AND tenant_id = 'acme' ORDER BY a LIMIT 5",
                         f("SELECT a FROM t WHERE x=1 OR y=2 ORDER BY a LIMIT 5", "acme"))
        self.assertEqual("SELECT a, COUNT(*) FROM t WHERE tenant_id = 'acme' GROUP BY a HAVING COUNT(*) > 1",
                         f("SELECT a, COUNT(*) FROM t GROUP BY a HAVING COUNT(*) > 1", "acme"))
        self.assertEqual("SELECT a FROM t WHERE (n = 'order by') AND tenant_id = 'acme'",
                         f("SELECT a FROM t WHERE n = 'order by'", "acme"))

    def test_tail_keywords_inside_parentheses_are_not_the_split_point(self):
        f = tq.enforce_row_level_security
        self.assertEqual("SELECT SUM(total) OVER (ORDER BY total) FROM orders WHERE tenant_id = 'acme'",
                         f("SELECT SUM(total) OVER (ORDER BY total) FROM orders", "acme"))
        self.assertEqual("SELECT COUNT(*) FROM orders WHERE tenant_id = 'acme' HAVING COUNT(*) > 1",
                         f("SELECT COUNT(*) FROM orders HAVING COUNT(*) > 1", "acme"))

    def test_group_by_query_runs_and_is_scoped(self):
        sql = "SELECT status, COUNT(*) FROM orders GROUP BY status"
        acme = self.ask(sql, "acme")
        self.assertIsNone(acme.error)
        self.assertEqual([("pending", 1), ("shipped", 1)], sorted(acme.rows))
        self.assertEqual([("shipped", 1)], self.ask(sql, "globex").rows)

    def test_order_by_query_runs_and_is_scoped(self):
        result = self.ask("SELECT total FROM orders ORDER BY total", "acme")
        self.assertIsNone(result.error)
        self.assertEqual([(12.0,), (99.5,)], result.rows)

    def test_or_in_the_generated_where_cannot_escape_the_tenant(self):
        sql = "SELECT total FROM orders WHERE status = 'shipped' OR status = 'pending'"
        self.assertEqual([(250.0,)], self.ask(sql, "globex").rows)

    def test_quote_in_tenant_id_is_escaped_not_interpolated(self):
        result = self.ask("SELECT total FROM orders", "x' OR '1'='1")
        self.assertEqual("SELECT total FROM orders WHERE tenant_id = 'x'' OR ''1''=''1'", result.sql)
        self.assertEqual([], result.rows)

    def test_comments_and_subselects_are_rejected(self):
        with self.assertRaises(tq.SafetyError):
            tq.enforce_row_level_security("SELECT a FROM t -- x", "acme")
        with self.assertRaises(tq.SafetyError):
            tq.enforce_row_level_security("SELECT a FROM (SELECT a FROM t)", "acme")
        self.assertIsNotNone(self.ask("SELECT total FROM orders /* c */", "acme").error)

    def test_unbalanced_parentheses_cannot_escape_the_wrapped_where(self):
        for sql in ("SELECT * FROM orders WHERE status='paid') OR (1=1",
                    "SELECT * FROM orders WHERE 1=1) OR tenant_id IN ('globex'",
                    "SELECT * FROM orders WHERE a=1))",
                    "SELECT * FROM orders WHERE (a=1",
                    "SELECT * FROM orders WHERE ((a=1) OR b=2",
                    "SELECT * FROM orders WHERE a=1 ORDER BY (b",
                    "SELECT * FROM orders WHERE a=1 ORDER BY b)"):
            with self.subTest(sql=sql):
                with self.assertRaises(tq.SafetyError):
                    tq.enforce_row_level_security(sql, "acme")
                self.assertIsNotNone(self.ask(sql, "acme").error)

    def test_balanced_parentheses_and_quoted_parens_still_pass(self):
        f = tq.enforce_row_level_security
        self.assertEqual(
            "SELECT * FROM orders WHERE ((a=1) OR (b=2)) AND tenant_id = 'acme'",
            f("SELECT * FROM orders WHERE (a=1) OR (b=2)", "acme"))
        self.assertEqual(
            "SELECT * FROM orders WHERE (s = ')(') AND tenant_id = 'acme'",
            f("SELECT * FROM orders WHERE s = ')('", "acme"))



if __name__ == '__main__':
    unittest.main()
