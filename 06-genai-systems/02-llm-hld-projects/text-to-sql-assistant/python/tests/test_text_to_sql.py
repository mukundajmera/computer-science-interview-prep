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


if __name__ == '__main__':
    unittest.main()
