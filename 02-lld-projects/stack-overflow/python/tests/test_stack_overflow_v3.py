"""
Tests for Stack Overflow v3 Optimized.

v3 adds badges with reputation thresholds, question status (open/closed),
keyword search, duplicate detection, tag metadata with question counts, and
ranked answers (accepted first, then by score) on top of the v1 feature set.

This file was renamed from test_stack_overflow.py: that name had no version
marker but the suite has always loaded v3-optimized (it imports QuestionStatus
and Badge, which exist only in v3), so the marker name states what it covers.
The unmarked test_stack_overflow.py now tests v1-basic.
"""

import importlib.util
import os
import sys
import unittest

from concurrent.futures import ThreadPoolExecutor


def _load_v3():
    """Load v3-optimized/stack_overflow.py under a unique module name."""
    path = os.path.join(
        os.path.dirname(__file__), '..', 'v3-optimized', 'stack_overflow.py')
    spec = importlib.util.spec_from_file_location('stack_overflow_v3_mod', path)
    module = importlib.util.module_from_spec(spec)
    sys.modules['stack_overflow_v3_mod'] = module
    spec.loader.exec_module(module)
    return module


_v3 = _load_v3()
StackOverflowService = _v3.StackOverflowService
VoteType = _v3.VoteType
QuestionStatus = _v3.QuestionStatus
Badge = _v3.Badge
Post = _v3.Post


class TestStackOverflowV3(unittest.TestCase):

    def setUp(self):
        StackOverflowService.reset_instance()
        self.service = StackOverflowService()

        self.alice = self.service.register_user("U1", "Alice", "alice@test.com")
        self.bob = self.service.register_user("U2", "Bob", "bob@test.com")
        self.charlie = self.service.register_user("U3", "Charlie", "charlie@test.com")

        for _ in range(20):
            self.bob.update_reputation(10)
            self.charlie.update_reputation(10)

    def test_user_registration(self):
        self.assertIsNotNone(self.alice)
        self.assertEqual("Alice", self.alice.name)
        self.assertEqual(1, self.alice.reputation)

    def test_post_question(self):
        question = self.service.post_question(
            self.alice,
            "What is Python?",
            "Please explain Python basics",
            ["python", "programming"]
        )

        self.assertIsNotNone(question)
        self.assertEqual("What is Python?", question.title)
        self.assertEqual(2, len(question.tags))
        self.assertTrue(question.has_tag("python"))

    def test_post_answer(self):
        question = self.service.post_question(
            self.alice, "Test question", "Content", ["test"]
        )

        answer = self.service.post_answer(self.bob, question, "This is my answer")

        self.assertIsNotNone(answer)
        self.assertEqual(1, len(question.answers))
        self.assertEqual(self.bob, answer.author)

    def test_voting_updates_score_and_reputation(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        initial_rep = self.alice.reputation

        voted = self.service.vote(self.bob, question, VoteType.UPVOTE)

        self.assertTrue(voted)
        self.assertEqual(1, question.score)
        self.assertEqual(initial_rep + 10, self.alice.reputation)

    def test_changing_a_vote_reverses_the_old_reputation(self):
        # Give Alice headroom so the clamp at reputation 1 does not interfere.
        for _ in range(5):
            self.alice.update_reputation(10)
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        self.service.vote(self.bob, question, VoteType.UPVOTE)
        rep_after_upvote = self.alice.reputation
        self.assertEqual(1, question.score)

        changed = self.service.vote(self.bob, question, VoteType.DOWNVOTE)

        self.assertTrue(changed)
        self.assertEqual(-1, question.score)
        # The upvote's +10 is reversed and the downvote's -2 applied.
        self.assertEqual(rep_after_upvote - 10 - 2, self.alice.reputation)
        self.assertEqual(51 + 10 - 10 - 2, self.alice.reputation)

    def test_repeat_vote_of_same_type_is_rejected(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        self.service.vote(self.bob, question, VoteType.UPVOTE)
        again = self.service.vote(self.bob, question, VoteType.UPVOTE)

        self.assertFalse(again)
        self.assertEqual(1, question.score)

    def test_cannot_vote_on_own_post(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        for _ in range(20):
            self.alice.update_reputation(10)

        voted = self.service.vote(self.alice, question, VoteType.UPVOTE)

        self.assertFalse(voted)
        self.assertEqual(0, question.score)

    def test_accept_answer_gives_reputation(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )
        answer = self.service.post_answer(self.bob, question, "Answer")

        rep_before = self.bob.reputation
        accepted = question.accept_answer(answer)

        self.assertTrue(accepted)
        self.assertTrue(answer.is_accepted)
        self.assertEqual(rep_before + 15, self.bob.reputation)

    def test_search_by_tag(self):
        self.service.post_question(self.alice, "Java Q", "Content", ["java"])
        self.service.post_question(self.bob, "Python Q", "Content", ["python"])

        results = self.service.search_by_tag("java")

        self.assertEqual(1, len(results))
        self.assertEqual("Java Q", results[0].title)

    def test_search_by_keyword(self):
        self.service.post_question(self.alice, "Java Memory", "About heap", ["java"])
        self.service.post_question(self.bob, "Python Lists", "About lists", ["python"])

        results = self.service.search_by_keyword("memory")

        self.assertEqual(1, len(results))
        self.assertIn("Memory", results[0].title)

    def test_search_by_keyword_is_case_insensitive(self):
        self.service.post_question(self.alice, "Java Memory", "About heap", ["java"])

        upper = self.service.search_by_keyword("JAVA")
        lower = self.service.search_by_keyword("java")

        self.assertEqual(1, len(upper))
        self.assertEqual(1, len(lower))
        self.assertEqual(upper[0].post_id, lower[0].post_id)

    def test_search_by_keyword_matches_content_not_only_title(self):
        question = self.service.post_question(
            self.alice, "Generic title", "Something about heap dumps", ["misc"])

        results = self.service.search_by_keyword("heap")

        self.assertEqual([question.post_id], [q.post_id for q in results])

    def test_search_by_keyword_without_match_returns_empty(self):
        self.service.post_question(self.alice, "Java Q", "Content", ["java"])

        self.assertEqual([], self.service.search_by_keyword("cobol"))

    def test_answer_ranking_puts_accepted_first(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        answer1 = self.service.post_answer(self.bob, question, "First answer")
        answer2 = self.service.post_answer(self.charlie, question, "Second answer")

        voter = self.service.register_user("V1", "Voter", "v@test.com")
        for _ in range(20):
            voter.update_reputation(10)
        self.service.vote(voter, answer1, VoteType.UPVOTE)

        question.accept_answer(answer2)

        ranked = question.get_ranked_answers()

        self.assertEqual(answer2, ranked[0])  # Accepted answer first
        self.assertEqual(answer1, ranked[1])

    def test_ranked_answers_order_by_score_after_acceptance(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )
        low = self.service.post_answer(self.bob, question, "Low score")
        high = self.service.post_answer(self.charlie, question, "High score")

        for idx in range(3):
            voter = self.service.register_user(
                "R%d" % idx, "RankVoter%d" % idx, "r%d@test.com" % idx)
            self.service.vote(voter, high, VoteType.UPVOTE)
        self.service.vote(
            self.service.register_user("R9", "RankVoter9", "r9@test.com"),
            low, VoteType.UPVOTE)

        ranked = question.get_ranked_answers()

        self.assertEqual(high.post_id, ranked[0].post_id)
        self.assertEqual(low.post_id, ranked[1].post_id)

    def test_concurrent_voting_is_thread_safe(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        def voter_task(idx):
            voter = self.service.register_user(
                "V%d" % idx, "Voter%d" % idx, "v%d@test.com" % idx)
            for _ in range(20):
                voter.update_reputation(10)
            return self.service.vote(voter, question, VoteType.UPVOTE)

        with ThreadPoolExecutor(max_workers=10) as executor:
            results = list(executor.map(voter_task, range(10)))

        self.assertEqual(10, question.score)
        self.assertTrue(all(results))

    def test_duplicate_detection(self):
        self.service.post_question(
            self.alice, "How to sort array in Java", "Content", ["java"]
        )

        duplicates = self.service.find_potential_duplicates("sorting array in Java")

        self.assertGreater(len(duplicates), 0)

    def test_duplicate_detection_ignores_stop_words(self):
        question = self.service.post_question(
            self.alice, "How to reverse a linked list", "Content", ["python"]
        )

        # Only stop words overlap ("how", "to", "a"): no significant word shared.
        duplicates = self.service.find_potential_duplicates("How to open a file")

        self.assertNotIn(question.post_id, [q.post_id for q in duplicates])

    def test_duplicate_detection_without_overlap_returns_empty(self):
        self.service.post_question(self.alice, "Sorting arrays", "Content", ["java"])

        self.assertEqual(
            [], self.service.find_potential_duplicates("baking bread"))

    def test_badges_awarded_correctly(self):
        user = self.service.register_user("TEST", "Test", "test@test.com")

        self.assertEqual(0, len(user.badges))

        for _ in range(10):
            user.update_reputation(10)
        self.assertIn(Badge.BRONZE, user.badges)

        for _ in range(40):
            user.update_reputation(10)
        self.assertIn(Badge.SILVER, user.badges)

    def test_badge_threshold_boundary(self):
        user = self.service.register_user("EDGE", "Edge", "edge@test.com")

        # Reputation starts at 1, so 99 added reaches exactly 100: BRONZE.
        user.update_reputation(98)
        self.assertEqual(99, user.reputation)
        self.assertEqual(set(), user.badges)

        user.update_reputation(1)
        self.assertEqual(100, user.reputation)
        self.assertEqual({Badge.BRONZE}, user.badges)

    def test_gold_badge_at_one_thousand_reputation(self):
        user = self.service.register_user("GOLD", "Gold", "gold@test.com")

        user.update_reputation(999)  # 1 + 999 = 1000 exactly

        self.assertEqual(1000, user.reputation)
        self.assertEqual({Badge.BRONZE, Badge.SILVER, Badge.GOLD}, user.badges)

    def test_question_status_change(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"]
        )

        self.assertEqual(QuestionStatus.OPEN, question.status)

        question.close_question()
        self.assertEqual(QuestionStatus.CLOSED, question.status)

        # Cannot add answer to closed question
        with self.assertRaises(ValueError):
            self.service.post_answer(self.bob, question, "Answer")

    def test_closed_question_still_lists_existing_answers(self):
        question = self.service.post_question(
            self.alice, "Test", "Content", ["test"])
        answer = self.service.post_answer(self.bob, question, "Answer")

        question.close_question()

        self.assertEqual([answer.post_id],
                         [a.post_id for a in question.get_ranked_answers()])

    def test_tag_counts(self):
        self.service.post_question(self.alice, "Q1", "Content", ["java"])
        self.service.post_question(self.bob, "Q2", "Content", ["java", "spring"])

        java_tag = self.service.get_tag("java")

        self.assertIsNotNone(java_tag)
        self.assertEqual(2, java_tag.question_count)

    def test_unknown_tag_lookup_returns_none(self):
        self.service.post_question(self.alice, "Q1", "Content", ["java"])

        self.assertIsNone(self.service.get_tag("cobol"))
        self.assertEqual([], self.service.search_by_tag("cobol"))

    def test_max_five_tags_per_question(self):
        question = self.service.post_question(
            self.alice, "Test", "Content",
            ["tag1", "tag2", "tag3", "tag4", "tag5", "tag6"]
        )

        self.assertEqual(5, len(question.tags))

    def test_sixth_tag_stays_out_of_tag_metadata(self):
        question = self.service.post_question(
            self.alice, "Test", "Content",
            ["tag1", "tag2", "tag3", "tag4", "tag5", "tag6"]
        )

        self.assertFalse(question.has_tag("tag6"))
        # v3 only indexes a tag when it was actually added to the question.
        self.assertIsNone(self.service.get_tag("tag6"))
        self.assertEqual([], self.service.search_by_tag("tag6"))

    def test_reset_instance_restarts_post_id_counter(self):
        first = self.service.post_question(self.alice, "Before", "Content", [])
        self.assertTrue(first.post_id.startswith("POST-"))

        StackOverflowService.reset_instance()
        fresh = StackOverflowService()
        user = fresh.register_user("N1", "New", "new@test.com")
        after = fresh.post_question(user, "After", "Content", [])

        # v3 resets the counter, so the id sequence starts over at POST-1.
        self.assertEqual("POST-1", after.post_id)


if __name__ == "__main__":
    unittest.main()
