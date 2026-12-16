import json
import os
import random
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import lane_runner as lr  # noqa: E402


class ClassifyTest(unittest.TestCase):
    def test_causes(self):
        self.assertEqual(lr.classify("You've hit your usage limit")[0], "quota")
        self.assertEqual(lr.classify("", http_status=429)[0], "rate_limit")
        self.assertEqual(lr.classify("exceeded your current quota", http_status=429)[0], "quota")
        self.assertEqual(lr.classify("", http_status=401), ("auth", False))
        self.assertEqual(lr.classify("", http_status=404), ("model_not_found", False))
        self.assertEqual(lr.classify("", http_status=503), ("server_error", True))
        self.assertEqual(lr.classify("", timed_out=True), ("timeout", True))
        self.assertEqual(lr.classify("boom"), ("error", True))


class ResetTest(unittest.TestCase):
    def test_codex_reset_line(self):
        secs = lr.parse_reset_seconds("usage limit. try again at Jan 1st, 2027 2:34 AM.")
        self.assertIsNotNone(secs)
        self.assertGreater(secs, 3600)

    def test_no_time_found(self):
        self.assertIsNone(lr.parse_reset_seconds("some other error"))


class BackoffTest(unittest.TestCase):
    def test_grows_and_caps(self):
        rng = random.Random(1)
        waits = [lr.backoff_seconds(n, base=5, cap=60, rng=rng) for n in range(8)]
        self.assertTrue(2.5 <= waits[0] <= 5)
        self.assertTrue(all(w <= 60 for w in waits))
        self.assertTrue(waits[4] > waits[0])


class ParseTest(unittest.TestCase):
    def test_file_blocks_strip_fences(self):
        text = "chatter\n=== FILE: a/B.java ===\n```java\nclass B {}\n```\n=== END ===\n"
        self.assertEqual(lr.parse_file_blocks(text), {"a/B.java": "class B {}\n"})

    def test_header_without_closing_marks_and_no_end(self):
        text = "=== FILE: a/B.java\nclass B {}\n=== FILE: c.txt ===\nhi\n=== END ===\n"
        self.assertEqual(lr.parse_file_blocks(text), {"a/B.java": "class B {}\n", "c.txt": "hi\n"})

    def test_no_blocks(self):
        self.assertEqual(lr.parse_file_blocks("just prose"), {})


class ScopeTest(unittest.TestCase):
    def test_apply_refuses_paths_outside_allow_list(self):
        task = {"allowed_files": ["ok/A.txt"]}
        with tempfile.TemporaryDirectory() as wt:
            lr.apply_chat_files({"ok/A.txt": "x\n", "../evil": "y", "other.txt": "z"}, task, wt)
            self.assertTrue(os.path.isfile(os.path.join(wt, "ok", "A.txt")))
            self.assertFalse(os.path.exists(os.path.join(wt, "other.txt")))
            self.assertFalse(os.path.exists(os.path.join(os.path.dirname(wt), "evil")))


class StateTest(unittest.TestCase):
    def test_cooldown_persists_across_restart(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "state.json")
            s = lr.State(p)
            s.cool("laneA", 100, "quota")
            s.task("t1")["status"] = "running"
            s.save()
            again = lr.State(p)
            self.assertGreater(again.cooling("laneA"), 90)
            lr.reset_stale(again)
            self.assertEqual(again.task("t1")["status"], "pending")
            again.heal("laneA")
            self.assertEqual(again.cooling("laneA"), 0)

    def test_corrupt_state_is_preserved_not_fatal(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "state.json")
            with open(p, "w") as fh:
                fh.write("{not json")
            s = lr.State(p)
            self.assertEqual(s.data["tasks"], {})
            self.assertTrue(any(n.startswith("state.json.corrupt") for n in os.listdir(d)))


class ConfigTest(unittest.TestCase):
    def test_shipped_config_is_valid(self):
        cfg = lr.load_config(os.path.join(os.path.dirname(lr.__file__), "lanes.json"))
        names = [l["name"] for l in cfg["lanes"]]
        self.assertEqual(len(names), len(set(names)))
        for l in cfg["lanes"]:
            self.assertIn(l["kind"], ("agent", "gemini", "openai"))


class EndToEndTest(unittest.TestCase):
    """Real git worktrees, fake agent lanes that are just shell one-liners."""

    def setUp(self):
        import subprocess
        self.tmp = tempfile.mkdtemp()
        self.repo = os.path.join(self.tmp, "repo")
        os.makedirs(self.repo)
        for cmd in (["git", "init", "-q", "-b", "main"], ["git", "-c", "user.name=t", "-c", "user.email=t@t", "commit",
                    "-q", "--allow-empty", "-m", "init"]):
            subprocess.check_call(cmd, cwd=self.repo)
        self.state_dir = os.path.join(self.tmp, "state")
        os.makedirs(self.state_dir)

    def tearDown(self):
        import shutil
        shutil.rmtree(self.tmp, ignore_errors=True)

    def lane(self, name, script):
        return {"name": name, "kind": "agent", "argv": ["bash", "-c", script, "x", "{PROMPT}"], "retries": 0}

    def task(self, tid):
        return {"id": tid, "repo": self.repo, "base": "HEAD", "brief": "do it", "allowed_files": ["ok.txt"],
                "checks": [["bash", "-c", "grep -q fine ok.txt"]]}

    def test_falls_back_past_out_of_scope_and_wrong_content(self):
        cfg = {"lanes": [self.lane("scope", "echo x > other.txt"), self.lane("wrong", "echo bad > ok.txt"),
                         self.lane("good", "echo fine > ok.txt")], "retries": 0}
        state = lr.State(os.path.join(self.state_dir, "s.json"))
        self.assertTrue(lr.run_task(self.task("t1"), cfg, state, self.state_dir, sleeper=lambda s: None))
        ts = state.task("t1")
        self.assertEqual((ts["status"], ts["lane"]), ("done", "good"))
        self.assertEqual(ts["failed_lanes"], ["scope", "wrong"])
        self.assertEqual(state.cooling("scope"), 0)  # a bad answer does not cool a healthy lane

    def test_task_fails_when_every_lane_fails(self):
        cfg = {"lanes": [self.lane("a", "true"), self.lane("b", "echo bad > ok.txt")], "retries": 0}
        state = lr.State(os.path.join(self.state_dir, "s.json"))
        self.assertFalse(lr.run_task(self.task("t2"), cfg, state, self.state_dir, sleeper=lambda s: None))
        self.assertEqual(state.task("t2")["status"], "failed")


if __name__ == "__main__":
    unittest.main()
