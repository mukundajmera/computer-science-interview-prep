import os
import sys
import unittest

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v1-basic')))

from social_post_search_service import InMemorySocialPostSearchService  # noqa: E402


class SocialPostSearchTest(unittest.TestCase):
    """Tests the REAL v1 core in python/v1-basic (no local fakes)."""

    def new_service(self):
        clock = iter(range(1_000_000, 2_000_000))
        return InMemorySocialPostSearchService(clock_ms=lambda: next(clock))

    def test_publish_and_and_query(self):
        svc = self.new_service()
        svc.publish_post("u1", "hello world from python")
        svc.publish_post("u2", "hello java world")
        svc.publish_post("u3", "unrelated post entirely")
        self.assertEqual(len(svc.search("hello world", 10)), 2)
        self.assertEqual(svc.search("hello missing", 10), [])
        self.assertEqual(svc.search("   ", 10), [])

    def test_case_and_punctuation_insensitive_tokenize(self):
        svc = self.new_service()
        svc.publish_post("u1", "Hello, WORLD!")
        self.assertEqual(len(svc.search("hello world", 10)), 1)
        self.assertEqual(len(svc.search("HeLLo", 10)), 1)

    def test_tf_idf_ranking_prefers_higher_tf(self):
        svc = self.new_service()
        svc.publish_post("u1", "python python python is mentioned a lot")
        svc.publish_post("u2", "python is mentioned once here ok")
        hits = svc.search("python", 10)
        self.assertEqual(len(hits), 2)
        self.assertGreater(hits[0].score, hits[1].score)
        self.assertTrue(hits[0].post.text.startswith("python python python"))

    def test_edit_refreshes_index(self):
        svc = self.new_service()
        post = svc.publish_post("u1", "original content about cats")
        svc.edit_post(post.post_id, "rewritten content about dogs")
        self.assertEqual(svc.search("cats", 10), [])
        self.assertEqual(len(svc.search("dogs", 10)), 1)
        self.assertEqual(len(svc.search("content", 10)), 1)

    def test_delete_removes_postings(self):
        svc = self.new_service()
        p1 = svc.publish_post("u1", "delete me later")
        svc.publish_post("u2", "delete nothing here")
        self.assertTrue(svc.delete_post(p1.post_id))
        self.assertFalse(svc.delete_post(p1.post_id))
        hits = svc.search("delete", 10)
        self.assertEqual(len(hits), 1)
        self.assertEqual(hits[0].post.text, "delete nothing here")

    def test_boundary_create_get_mutate(self):
        svc = self.new_service()
        post_id = svc.create("u1", "first version about apples")
        self.assertIsNotNone(svc.get_by_id(post_id))
        svc.mutate(post_id, "second version about oranges", "m1")
        self.assertEqual(svc.search("apples", 10), [])
        self.assertEqual(len(svc.search("oranges", 10)), 1)
        svc.mutate(post_id, "third version about pears", "m1")  # replay: no-op
        self.assertEqual(len(svc.search("oranges", 10)), 1)
        self.assertEqual(svc.search("pears", 10), [])

    def test_recency_breaks_score_ties(self):
        svc = self.new_service()
        svc.publish_post("u1", "tied score post")
        newer = svc.publish_post("u2", "tied score post")
        hits = svc.search("tied score", 10)
        self.assertEqual(len(hits), 2)
        self.assertEqual(hits[0].post.post_id, newer.post_id)


if __name__ == "__main__":
    unittest.main()
