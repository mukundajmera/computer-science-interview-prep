"""State pattern v3 tests: document review workflow."""
import importlib.util
from pathlib import Path
import unittest


PATTERN_DIR = Path(__file__).resolve().parents[2]


def load_module(name: str, relative_path: str):
    spec = importlib.util.spec_from_file_location(name, PATTERN_DIR / relative_path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module

workflow_v3 = load_module("document_workflow_v3", "python/v3-advanced/document_workflow.py")


class TestDocumentWorkflowV3(unittest.TestCase):
    def test_document_requires_approval_before_publish(self):
        document = workflow_v3.DocumentWorkflow("design-doc")
        document.submit_for_review("alice")
        with self.assertRaisesRegex(ValueError, "approval"):
            document.publish("alice")
        self.assertEqual("IN_REVIEW", document.status)
        document.approve("lead")
        document.publish("alice")
        self.assertIsInstance(document.state, workflow_v3.PublishedState)
        self.assertEqual(["lead"], document.approvals)
        self.assertEqual("alice", document.published_by)

    def test_published_document_can_be_archived_but_not_edited(self):
        document = workflow_v3.DocumentWorkflow("api-contract")
        document.edit("initial content")
        document.submit_for_review("alice")
        document.approve("lead")
        document.publish("alice")
        with self.assertRaisesRegex(ValueError, "published"):
            document.edit("breaking rewrite")
        self.assertEqual("initial content", document.content)
        document.archive("superseded")
        self.assertIsInstance(document.state, workflow_v3.ArchivedState)
        self.assertEqual("superseded", document.archive_reason)

    def test_editing_in_review_clears_approvals(self):
        document = workflow_v3.DocumentWorkflow("d")
        document.submit_for_review("alice")
        document.approve("lead")
        document.approve("lead")
        self.assertEqual(["lead"], document.approvals)
        document.edit("new text")
        self.assertEqual([], document.approvals)
        with self.assertRaisesRegex(ValueError, "approval"):
            document.publish("alice")

    def test_audit_log_and_guards_on_draft_and_archived(self):
        document = workflow_v3.DocumentWorkflow("e")
        with self.assertRaisesRegex(ValueError, "Cannot publish"):
            document.publish("alice")
        with self.assertRaisesRegex(ValueError, "Cannot approve"):
            document.approve("lead")
        document.submit_for_review("alice")
        document.approve("lead")
        document.publish("alice")
        document.archive("old")
        with self.assertRaisesRegex(ValueError, "Cannot archive"):
            document.archive("again")
        self.assertEqual(
            ["DRAFT", "IN_REVIEW", "PUBLISHED", "ARCHIVED"], document.audit_log
        )


if __name__ == "__main__":
    unittest.main()
