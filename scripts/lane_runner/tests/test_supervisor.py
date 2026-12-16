import os
import subprocess
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import lane_runner  # noqa: E402
import supervisor  # noqa: E402

GOOD = "class FooTest {\n" + "@Test void a() { assertEquals(1, new Foo().x()); }\n" * 3 + "}\n"
PATH = "02-lld-projects/foo/java/tests/FooTest.java"


class ValidateTest(unittest.TestCase):
    def test_good_file_passes(self):
        self.assertEqual("", supervisor.validate(PATH, GOOD))

    def test_refuses_other_paths_and_dangerous_code(self):
        self.assertTrue(supervisor.validate("scripts/x.py", GOOD))
        self.assertTrue(supervisor.validate(PATH, GOOD + 'System.getenv("HOME");'))
        self.assertTrue(supervisor.validate(PATH, GOOD + "new ProcessBuilder();"))

    def test_refuses_hollow_tests(self):
        self.assertTrue(supervisor.validate(PATH, "class FooTest { @Test void a() { Foo f; } }"))


class CheckStateTest(unittest.TestCase):
    def test_states(self):
        self.assertEqual("pending", supervisor.check_state([]))
        self.assertEqual("pending", supervisor.check_state([{"conclusion": "", "status": "IN_PROGRESS"}]))
        self.assertEqual("green", supervisor.check_state([{"name": "Stable validation", "conclusion": "SUCCESS"}, {"conclusion": "SKIPPED"}]))
        self.assertEqual("pending", supervisor.check_state([{"name": "other", "conclusion": "SUCCESS"}]))
        self.assertEqual("red", supervisor.check_state([{"conclusion": "SUCCESS"}, {"conclusion": "FAILURE"}]))


@unittest.skipUnless(subprocess.call(["sh", "-c", "bwrap --unshare-net --ro-bind / / true 2>/dev/null"]) == 0,
                     "bwrap unavailable")
class SandboxTest(unittest.TestCase):
    def test_check_has_no_secrets_no_home_no_write(self):
        os.environ["FAKE_API_KEY"] = "not-a-real-value"
        with tempfile.TemporaryDirectory() as wt:
            script = 'test -z "$FAKE_API_KEY" && test -z "$(ls -A %s 2>/dev/null)" && ! touch x' % lane_runner.HOME
            ok, results = lane_runner.run_checks({"checks": [["bash", "-c", script]]}, wt, {}, sandbox=True)
            self.assertTrue(ok or wt.startswith(lane_runner.HOME), results)


if __name__ == "__main__":
    unittest.main()
