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
            "SELECT total FROM orders WHERE abs(total - (limit_x + 1)) > 0", "acme")
        self.assertEqual("SELECT total FROM orders WHERE (abs(total - (limit_x + 1)) > 0) "
                         "AND tenant_id = ?", nested)
        double, _ = tq.enforce_row_level_security(
            'SELECT total FROM orders WHERE status = "a limit b" ORDER BY total', "acme")
        self.assertEqual('SELECT total FROM orders WHERE (status = "a limit b") AND tenant_id = ? '
                         "ORDER BY total", double)

    def test_case_and_trailing_semicolon(self):
        sql, _ = tq.enforce_row_level_security("select total from orders where total > 1;", "acme")
        self.assertEqual("select total from orders WHERE (total > 1) AND tenant_id = ?", sql)
        sql, _ = tq.enforce_row_level_security("select total from orders order by total", "acme")
        self.assertEqual("select total from orders WHERE tenant_id = ? order by total", sql)

    def test_identifiers_that_contain_keywords_are_not_clauses(self):
        sql, _ = tq.enforce_row_level_security("SELECT order_limit, where_x FROM orders", "acme")
        self.assertEqual("SELECT order_limit, where_x FROM orders WHERE tenant_id = ?", sql)
    def test_every_tail_keyword_ends_the_where_condition(self):
        for tail in ("GROUP BY status", "HAVING total > 1", "ORDER BY total", "LIMIT 3"):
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

    def test_unbalanced_parentheses_are_refused(self):
        for sql in ("SELECT * FROM orders WHERE status='paid') OR (1=1",
                    "SELECT * FROM orders WHERE 1=1) OR tenant_id IN ('globex'",
                    "SELECT * FROM orders WHERE a=1))",
                    "SELECT * FROM orders WHERE (a=1",
                    "SELECT * FROM orders WHERE ((a=1) OR b=2",
                    "SELECT * FROM orders WHERE a=1 ORDER BY (b",
                    "SELECT * FROM orders WHERE a=1 ORDER BY b)"):
            with self.subTest(sql=sql):
                with self.assertRaises(tq.SafetyError) as ctx:
                    tq.enforce_row_level_security(sql, "acme")
                self.assertEqual("unbalanced parentheses", str(ctx.exception))
                result = service_for(sql).ask("order total", "acme")
                self.assertEqual(([], None, "unbalanced parentheses"), (result.rows, result.sql, result.error))

    def test_balanced_and_quoted_parentheses_still_pass(self):
        self.assertEqual(
            ("SELECT * FROM orders WHERE ((a=1) OR (b=2)) AND tenant_id = ?", ("acme",)),
            tq.enforce_row_level_security("SELECT * FROM orders WHERE (a=1) OR (b=2)", "acme"))
        self.assertEqual(
            ("SELECT * FROM orders WHERE (s = ')(') AND tenant_id = ?", ("acme",)),
            tq.enforce_row_level_security("SELECT * FROM orders WHERE s = ')('", "acme"))

    def test_compound_selects_subqueries_and_ctes_are_refused(self):
        for sql in ("SELECT total FROM orders UNION SELECT total FROM orders",
                    "SELECT total FROM orders INTERSECT SELECT total FROM orders",
                    "SELECT total FROM orders EXCEPT SELECT total FROM orders",
                    "SELECT total FROM orders UNION ALL SELECT total FROM orders WHERE total > 1",
                    "SELECT (SELECT sum(total) FROM orders) AS s FROM orders",
                    "SELECT total FROM orders WHERE order_id IN (SELECT order_id FROM orders)",
                    "SELECT total FROM orders WHERE EXISTS (SELECT 1 FROM customers)",
                    "WITH t AS (SELECT 'acme' AS tenant_id, total FROM orders) SELECT total FROM t",
                    "select total from orders union select total from orders"):
            with self.assertRaises(tq.SafetyError) as ctx:
                tq.enforce_row_level_security(sql, "acme")
            self.assertEqual("only a single SELECT is allowed", str(ctx.exception))
            result = service_for(sql).ask("order total", "acme")
            self.assertEqual(([], None), (result.rows, result.sql))
            self.assertEqual("only a single SELECT is allowed", result.error)

    def test_backtick_and_bracket_quoting_and_unbalanced_quotes_are_refused(self):
        repros = ("SELECT order_id, tenant_id AS `x'` , ? AS y FROM orders -- '",
                  "SELECT order_id, tenant_id AS [x'] , ? AS y FROM orders -- '",
                  "SELECT total AS `a'b`, ? FROM orders -- '",
                  "SELECT `total` FROM orders", "SELECT [total] FROM orders",
                  "SELECT total] FROM orders")
        for sql in repros:
            with self.assertRaises(tq.SafetyError) as ctx:
                tq.enforce_row_level_security(sql, "acme")
            self.assertEqual("backtick and bracket quoting are not allowed", str(ctx.exception), sql)
            result = service_for(sql).ask("order total", "acme")
            self.assertEqual(([], None), (result.rows, result.sql), sql)
            self.assertEqual("backtick and bracket quoting are not allowed", result.error)
        for sql in ("SELECT total FROM orders WHERE status = 'open", 'SELECT total FROM orders WHERE status = "open'):
            with self.assertRaises(tq.SafetyError) as ctx:
                tq.enforce_row_level_security(sql, "acme")
            self.assertEqual("unbalanced quote", str(ctx.exception))

    def test_named_placeholders_with_at_and_dollar_are_refused(self):
        for sql in ("SELECT @x FROM orders", "SELECT $x FROM orders", "SELECT @1 FROM orders",
                    "SELECT total FROM orders WHERE status = @s", "SELECT $_a FROM orders",
                    "SELECT $9 FROM orders", "SELECT @_ FROM orders", "SELECT @0 FROM orders"):
            with self.assertRaises(tq.SafetyError) as ctx:
                tq.enforce_row_level_security(sql, "acme")
            self.assertEqual("query parameters are not allowed", str(ctx.exception), sql)

    def test_legitimate_queries_still_pass(self):
        cases = [
            ("SELECT total FROM orders WHERE status = 'x'", "SELECT total FROM orders WHERE (status = 'x') AND tenant_id = ?"),
            ("SELECT total FROM orders WHERE status = 'it''s'", "SELECT total FROM orders WHERE (status = 'it''s') AND tenant_id = ?"),
            ("SELECT total FROM orders WHERE status = '--' OR status = '?'", "SELECT total FROM orders WHERE (status = '--' OR status = '?') AND tenant_id = ?"),
            ("SELECT total FROM orders WHERE status = '$1:a @b select [x] `y`'", "SELECT total FROM orders WHERE (status = '$1:a @b select [x] `y`') AND tenant_id = ?"),
            ("SELECT total FROM orders ORDER\nBY total;", "SELECT total FROM orders WHERE tenant_id = ? ORDER\nBY total"),
            ("SELECT total FROM orders WHERE a = 1 OR b = 2;", "SELECT total FROM orders WHERE (a = 1 OR b = 2) AND tenant_id = ?"),
            ('SELECT "total" FROM orders', 'SELECT "total" FROM orders WHERE tenant_id = ?'),
        ]
        for sql, expected in cases:
            self.assertEqual((expected, ("acme",)), tq.enforce_row_level_security(sql, "acme"), sql)

    def test_the_rewritten_sql_is_checked_for_one_parameter_and_no_comment(self):
        self.assertEqual("SELECT 1 WHERE tenant_id = ?", tq._checked("SELECT 1 WHERE tenant_id = ?"))
        self.assertEqual("SELECT '?' WHERE tenant_id = ?", tq._checked("SELECT '?' WHERE tenant_id = ?"))
        for bad in ("SELECT 1", "SELECT ? WHERE tenant_id = ?", "SELECT 1 WHERE tenant_id = ? --",
                    "SELECT 1 /* x */ WHERE tenant_id = ?"):
            with self.assertRaises(tq.SafetyError) as ctx:
                tq._checked(bad)
            self.assertEqual("rewritten SQL is not scoped to exactly one tenant parameter", str(ctx.exception), bad)

    def test_a_statement_with_no_select_is_refused(self):
        with self.assertRaises(tq.SafetyError) as ctx:
            tq.enforce_row_level_security("DELETE FROM orders", "acme")
        self.assertEqual("only a single SELECT is allowed", str(ctx.exception))

    def test_the_word_select_inside_quotes_or_identifiers_is_fine(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT status FROM orders WHERE status = 'select me' OR status = \"select\"", "acme")
        self.assertEqual("SELECT status FROM orders WHERE (status = 'select me' OR status = \"select\") "
                         "AND tenant_id = ?", sql)
        sql, _ = tq.enforce_row_level_security("SELECT preselect, selected FROM orders", "acme")
        self.assertEqual("SELECT preselect, selected FROM orders WHERE tenant_id = ?", sql)

    def test_comments_are_refused_so_the_predicate_cannot_be_commented_out(self):
        repro = "SELECT ? AS x, order_id, tenant_id FROM orders -- note"
        for sql in (repro, "SELECT total FROM orders -- note", "SELECT total FROM orders --",
                    "SELECT total /* x */ FROM orders", "SELECT total FROM orders /*",
                    "SELECT total FROM orders WHERE total > 1 -- x\n"):
            with self.assertRaises(tq.SafetyError) as ctx:
                tq.enforce_row_level_security(sql, "acme")
            self.assertIn(str(ctx.exception), ("SQL comments are not allowed",
                                               "query parameters are not allowed"))
        with self.assertRaises(tq.SafetyError) as ctx:
            tq.enforce_row_level_security("SELECT total FROM orders -- note", "acme")
        self.assertEqual("SQL comments are not allowed", str(ctx.exception))
        with self.assertRaises(tq.SafetyError) as ctx:
            tq.enforce_row_level_security("SELECT total /* x */ FROM orders", "acme")
        self.assertEqual("SQL comments are not allowed", str(ctx.exception))
        result = service_for(repro).ask("order total", "acme")
        self.assertEqual(([], None), (result.rows, result.sql))
        self.assertIsNotNone(result.error)

    def test_query_placeholders_are_refused(self):
        for sql in ("SELECT ? AS x FROM orders", "SELECT :name FROM orders",
                    "SELECT $1 FROM orders", "SELECT $0 FROM orders", "SELECT total FROM orders WHERE total > ?",
                    "SELECT total FROM orders WHERE status = :s", "SELECT :_x FROM orders"):
            with self.assertRaises(tq.SafetyError) as ctx:
                tq.enforce_row_level_security(sql, "acme")
            self.assertEqual("query parameters are not allowed", str(ctx.exception))

    def test_punctuation_inside_quotes_is_not_a_comment_or_placeholder(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT status FROM orders WHERE status = 'a -- b /* c ? :d $1'", "acme")
        self.assertEqual("SELECT status FROM orders WHERE (status = 'a -- b /* c ? :d $1') "
                         "AND tenant_id = ?", sql)
        sql, _ = tq.enforce_row_level_security("SELECT status FROM orders WHERE total > 1 - -1", "acme")
        self.assertEqual("SELECT status FROM orders WHERE (total > 1 - -1) AND tenant_id = ?", sql)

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

    def test_a_tail_keyword_inside_a_window_clause_is_not_the_tail(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT sum(total) OVER (PARTITION BY (status) ORDER BY total) FROM orders", "acme")
        self.assertEqual("SELECT sum(total) OVER (PARTITION BY (status) ORDER BY total) FROM orders "
                         "WHERE tenant_id = ?", sql)
        sql, _ = tq.enforce_row_level_security(
            "SELECT sum(total) OVER (PARTITION BY ((status)) ORDER BY total) FROM orders ORDER BY 1", "acme")
        self.assertEqual("SELECT sum(total) OVER (PARTITION BY ((status)) ORDER BY total) FROM orders "
                         "WHERE tenant_id = ? ORDER BY 1", sql)

    def test_depth_two_parentheses_and_a_tail_keyword_after_them(self):
        sql, _ = tq.enforce_row_level_security(
            "SELECT a FROM t WHERE (b=1 OR (c=2)) OR d=3 ORDER BY a", "acme")
        self.assertEqual("SELECT a FROM t WHERE ((b=1 OR (c=2)) OR d=3) AND tenant_id = ? ORDER BY a", sql)
        sql, _ = tq.enforce_row_level_security(
            "SELECT a FROM t WHERE abs(b - (c + (d))) > 1 ORDER BY a", "acme")
        self.assertEqual("SELECT a FROM t WHERE (abs(b - (c + (d))) > 1) AND tenant_id = ? ORDER BY a", sql)
        sql, _ = tq.enforce_row_level_security("SELECT max(a, (b)) FROM t ORDER BY a", "acme")
        self.assertEqual("SELECT max(a, (b)) FROM t WHERE tenant_id = ? ORDER BY a", sql)
        result = service_for(
            "SELECT total FROM orders WHERE order_id IN (1, 2, 3) ORDER BY total").ask("order total", "acme")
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
