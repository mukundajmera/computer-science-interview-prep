"""
Tests for Stack Overflow v1 Basic: users, questions, answers, voting, tags.

The module is loaded from v1-basic under a unique name so this suite always
exercises v1, never a cached copy of another version. v2 adds comments and
top-question ranking; v3 adds badges, question status, keyword search and
duplicate detection. Those live in test_stack_overflow_v2.py and
test_stack_overflow_v3.py.
"""

import importlib.util
import os
import sys
import unittest


def _load_v1():
    """Load v1-basic/stack_overflow.py under a unique module name."""
    path = os.path.join(
        os.path.dirname(__file__), '..', 'v1-basic', 'stack_overflow.py')
    spec = importlib.util.spec_from_file_location('stack_overflow_v1_mod', path)
    module = importlib.util.module_from_spec(spec)
    sys.modules['stack_overflow_v1_mod'] = module
    spec.loader.exec_module(module)
    return module


_v1 = _load_v1()
StackOverflowService = _v1.StackOverflowService
VoteType = _v1.VoteType


class TestStackOverflow(unittest.TestCase):

    def setUp(self):
        StackOverflowService.reset_instance()
        self.service = StackOverflowService()
        self.alice = self.service.register_user("U1", "Alice", "alice@test.com")
        self.bob = self.service.register_user("U2", "Bob", "bob@test.com")

    def test_user_registration_starts_at_one_reputation(self):
        self.assertEqual("Alice", self.alice.name)
        self.assertEqual("alice@test.com", self.alice.email)
        self.assertEqual(1, self.alice.reputation)

    def test_register_same_id_twice_returns_the_existing_user(self):
        again = self.service.register_user("U1", "Alice Clone", "other@test.com")

        self.assertIs(self.alice, again)
        self.assertEqual("Alice", again.name)

    def test_post_question_records_tags_and_author(self):
        question = self.service.post_question(
            self.alice, "What is Python?", "Explain basics", ["Python", "Intro"])

        self.assertEqual("What is Python?", question.title)
        self.assertTrue(question.has_tag("python"))  # tags are lower-cased
        self.assertTrue(question.has_tag("intro"))
        self.assertIn(question, self.alice.questions)
        self.assertIs(self.service.get_question(question.post_id), question)

    def test_post_answer_links_question_and_author(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])
        answer = self.service.post_answer(self.bob, question, "An answer")

        self.assertIn(answer, question.answers)
        self.assertIn(answer, self.bob.answers)
        self.assertIs(answer.question, question)

    def test_upvote_raises_score_and_author_reputation(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])

        voted = self.service.vote(self.bob, question, VoteType.UPVOTE)

        self.assertTrue(voted)
        self.assertEqual(1, question.score)
        self.assertEqual(11, self.alice.reputation)  # 1 + 10

    def test_vote_change_reverses_the_old_vote(self):
        for _ in range(5):
            self.alice.update_reputation(10)  # 51 reputation headroom
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])

        self.service.vote(self.bob, question, VoteType.UPVOTE)
        changed = self.service.vote(self.bob, question, VoteType.DOWNVOTE)

        self.assertTrue(changed)
        self.assertEqual(-1, question.score)
        self.assertEqual(51 + 10 - 10 - 2, self.alice.reputation)

    def test_same_vote_twice_is_rejected(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])

        self.service.vote(self.bob, question, VoteType.UPVOTE)
        again = self.service.vote(self.bob, question, VoteType.UPVOTE)

        self.assertFalse(again)
        self.assertEqual(1, question.score)

    def test_voting_on_own_post_is_rejected(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])

        voted = self.service.vote(self.alice, question, VoteType.UPVOTE)

        self.assertFalse(voted)
        self.assertEqual(0, question.score)

    def test_reputation_never_drops_below_one(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])

        # Alice is at the starting reputation of 1; a downvote cannot take
        # her below 1 because update_reputation clamps with max(1, ...).
        voted = self.service.vote(self.bob, question, VoteType.DOWNVOTE)

        self.assertTrue(voted)
        self.assertEqual(-1, question.score)
        self.assertEqual(1, self.alice.reputation)

    def test_accept_answer_marks_it_and_rewards_the_author(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])
        answer = self.service.post_answer(self.bob, question, "An answer")

        accepted = question.accept_answer(answer)

        self.assertTrue(accepted)
        self.assertTrue(answer.is_accepted)
        self.assertIs(question.accepted_answer, answer)
        self.assertEqual(16, self.bob.reputation)  # 1 + 15

    def test_accepting_another_answer_unmarks_the_first(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])
        first = self.service.post_answer(self.bob, question, "First")
        second_author = self.service.register_user("U3", "Carol", "carol@test.com")
        second = self.service.post_answer(second_author, question, "Second")

        question.accept_answer(first)
        question.accept_answer(second)

        self.assertFalse(first.is_accepted)
        self.assertTrue(second.is_accepted)
        self.assertIs(question.accepted_answer, second)

    def test_accept_answer_rejects_an_answer_from_another_question(self):
        question = self.service.post_question(self.alice, "Q", "Body", ["q"])
        other = self.service.post_question(self.bob, "Other", "Body", ["o"])
        foreign = self.service.post_answer(self.bob, other, "Foreign")

        self.assertFalse(question.accept_answer(foreign))
        self.assertIsNone(question.accepted_answer)

    def test_search_by_tag_finds_matching_questions_only(self):
        self.service.post_question(self.alice, "Java Q", "Body", ["java"])
        self.service.post_question(self.bob, "Python Q", "Body", ["python"])

        results = self.service.search_by_tag("JAVA")  # case-insensitive

        self.assertEqual(1, len(results))
        self.assertEqual("Java Q", results[0].title)
        self.assertEqual([], self.service.search_by_tag("cobol"))

    def test_sixth_tag_is_dropped_from_the_question(self):
        question = self.service.post_question(
            self.alice, "Q", "Body",
            ["t1", "t2", "t3", "t4", "t5", "t6"])

        self.assertEqual(5, len(question.tags))
        self.assertFalse(question.has_tag("t6"))

    def test_sixth_tag_still_appears_in_tag_search(self):
        # Current v1 behaviour: the service indexes every posted tag name even
        # when the question itself refused the sixth tag, so tag search and
        # the question's own tag list disagree. Pinned as-is; see follow-ups.
        question = self.service.post_question(
            self.alice, "Q", "Body",
            ["t1", "t2", "t3", "t4", "t5", "t6"])

        results = self.service.search_by_tag("t6")

        self.assertIn(question, results)
        self.assertFalse(question.has_tag("t6"))

    def test_unknown_lookups_return_none(self):
        self.assertIsNone(self.service.get_user("NOPE"))
        self.assertIsNone(self.service.get_question("POST-999"))


if __name__ == "__main__":
    unittest.main()
