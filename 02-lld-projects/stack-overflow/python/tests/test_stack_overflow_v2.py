"""
Tests for Stack Overflow v2 Extended: comments on posts and
score-ranked top questions, per the DESIGN.md service contract (AT-096).
"""
import unittest
import sys
import os
import importlib.util

# Evict any cached copy (the v3 suite imports the same module name first).
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', 'v2-extended'))
sys.modules.pop("stack_overflow", None)

from stack_overflow import StackOverflowService, VoteType


class TestStackOverflowV2(unittest.TestCase):
    def setUp(self):
        StackOverflowService.reset_instance()
        self.service = StackOverflowService()
        self.alice = self.service.register_user("U1", "Alice", "alice@example.com")
        self.bob = self.service.register_user("U2", "Bob", "bob@example.com")
        self.question = self.service.post_question(
            self.alice, "Q title", "Q body", ["python"])

    def test_comment_on_question(self):
        comment = self.service.add_comment(self.bob, self.question, "nice question")
        self.assertEqual(1, len(self.question.comments))
        self.assertIs(self.question.comments[0], comment)
        self.assertEqual("nice question", comment.text)
        self.assertEqual(self.bob, comment.author)
        self.assertIsNotNone(comment.created_at)

    def test_comment_on_answer(self):
        answer = self.service.post_answer(self.bob, self.question, "an answer")
        self.service.add_comment(self.alice, answer, "thanks")
        self.assertEqual(1, len(answer.comments))
        self.assertEqual("thanks", answer.comments[0].text)

    def test_comments_keep_order(self):
        self.service.add_comment(self.alice, self.question, "first")
        self.service.add_comment(self.bob, self.question, "second")
        self.assertEqual(["first", "second"],
                         [c.text for c in self.question.comments])

    def test_top_questions_ranked_by_score(self):
        charlie = self.service.register_user("U3", "Charlie", "charlie@example.com")
        q_low = self.question  # score stays 0 (authors cannot vote on their own posts)
        q_high = self.service.post_question(self.bob, "Q2", "body", ["java"])
        self.service.vote(charlie, q_high, VoteType.UPVOTE)       # score 1
        self.service.vote(charlie, q_low, VoteType.DOWNVOTE)      # score -1
        top = self.service.get_top_questions(2)
        self.assertEqual(q_high, top[0])
        self.assertEqual(q_low, top[1])
        self.assertEqual(2, len(top))

    def test_top_questions_respects_count(self):
        for i in range(4):
            self.service.post_question(self.bob, f"Q{i}", "body")
        self.assertEqual(3, len(self.service.get_top_questions(3)))

    def test_v1_behavior_intact(self):
        answer = self.service.post_answer(self.bob, self.question, "an answer")
        self.assertTrue(self.service.vote(self.alice, answer, VoteType.UPVOTE))
        self.assertEqual(1, answer.score)
        self.assertTrue(self.question.accept_answer(answer))
        self.assertTrue(answer.is_accepted)
        self.assertEqual([self.question], self.service.search_by_tag("python"))


class TestStackOverflowV2CompactModule(unittest.TestCase):
    """The compact stackoverflow.py in the same folder gains the same features."""

    def setUp(self):
        path = os.path.join(os.path.dirname(__file__), '..', 'v2-extended', 'stackoverflow.py')
        spec = importlib.util.spec_from_file_location("stackoverflow_v2_compact", path)
        self.mod = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(self.mod)
        self.service = self.mod.StackOverflowService()
        self.service.register_user(self.mod.User("U1", "alice"))
        self.service.register_user(self.mod.User("U2", "bob"))

    def test_comment_and_top_questions(self):
        q = self.service.post_question("U1", "Title", "Body", ["python"])
        self.assertIsNotNone(q)
        comment = self.service.add_comment("U2", q.id, "nice")
        self.assertIsNotNone(comment)
        self.assertEqual(1, len(q.comments))
        a = self.service.post_answer("U2", q.id, "answer")
        self.service.add_comment("U1", a.id, "thanks")
        self.assertEqual(1, len(a.comments))
        self.service.vote(q.id, self.mod.VoteType.UPVOTE)
        top = self.service.get_top_questions(5)
        self.assertEqual(q, top[0])


if __name__ == "__main__":
    unittest.main()
