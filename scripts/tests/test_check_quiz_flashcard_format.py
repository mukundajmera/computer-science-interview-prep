"""Tests for scripts/check_quiz_flashcard_format.py."""

import io
import tempfile
import unittest
from contextlib import redirect_stdout, redirect_stderr
from pathlib import Path

from scripts import check_quiz_flashcard_format as cq


def write(root, rel, text):
    path = Path(root) / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run(root, *extra):
    out, err = io.StringIO(), io.StringIO()
    with redirect_stdout(out), redirect_stderr(err):
        try:
            code = cq.main(["--root", str(root)] + list(extra))
        except SystemExit as exit_info:
            code = exit_info.code
    return code, out.getvalue(), err.getvalue()


def quiz(count=2, claim=None, style="bold"):
    lines = ["# T Quiz", "", "%d questions on t." % (claim if claim is not None else count), ""]
    for n in range(1, count + 1):
        lines.append("### Question %d" % n)
        lines.append("Pick one?")
        if style == "bold":
            lines += ["**A)** one  ", "**B)** two  "]
        else:
            lines += ["- A) one", "- B) two"]
        lines += ["", "---", ""]
    return "\n".join(lines)


def deck(count=2, claim=None):
    lines = ["# T Flashcards", "", "> **%d flashcard questions**" % (claim if claim is not None else count), ""]
    for n in range(1, count + 1):
        lines += ["### Card %d" % n, "**Front:** What is %d?" % n, "", "---", ""]
    return "\n".join(lines)


class QuizFlashcardTests(unittest.TestCase):
    def good_repo(self, tmp):
        write(tmp, "quizzes/a-quiz.md", quiz())
        write(tmp, "quizzes/answers/a-answers.md", "# A\n\n| Question | Answer |\n|---|---|\n| 1 | A |\n| 2 | B |\n")
        write(tmp, "quizzes/b-quiz.md", quiz(style="bullet"))
        write(tmp, "quizzes/answers/b-answers.md", "# B\n\n1. A\n2. B\n")
        write(tmp, "flashcards/d.md", deck())
        write(tmp, "flashcards/README.md", "no cards here")

    def test_clean_repo(self):
        with tempfile.TemporaryDirectory() as tmp:
            self.good_repo(tmp)
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 0, out)
            self.assertIn("2 quizzes, 1 decks, 0 findings", out)

    def test_answer_entry_styles(self):
        text = "### Question 1\n\n2. **B) x**\n\n| 3 | C |\n4) D\n"
        self.assertEqual(cq.answer_entries(text), {1, 2, 3, 4})

    def test_quiz_problems(self):
        with tempfile.TemporaryDirectory() as tmp:
            body = quiz(3, claim=4).replace("### Question 2", "### Question 5")
            body = body.replace("**A)** one  \n**B)** two  \n\n---\n\n### Question 3", "\n\n---\n\n### Question 3")
            write(tmp, "quizzes/a-quiz.md", body)
            write(tmp, "quizzes/answers/a-answers.md", "1. A\n")
            write(tmp, "quizzes/c-quiz.md", quiz())
            code, out, _ = run(tmp, "--strict")
            self.assertEqual(code, 1)
            for kind in ("QUIZ-NUMBERING", "QUIZ-OPTIONS", "QUIZ-COUNT", "QUIZ-NO-ENTRY", "QUIZ-NO-ANSWERS"):
                self.assertIn(kind, out)
            self.assertIn("answers file has no entry for question(s) 3, 5", out)
            self.assertIn("quizzes/c-quiz.md:1: no answers file c-answers.md", out)

    def test_deck_problems(self):
        with tempfile.TemporaryDirectory() as tmp:
            text = deck(3, claim=5).replace("### Card 2", "### Card 7")
            text = text.replace("**Front:** What is 3?", "")
            write(tmp, "flashcards/d.md", text)
            _, out, _ = run(tmp)
            self.assertIn("CARD-NUMBERING", out)
            self.assertIn("CARD-EMPTY flashcards/d.md", out)
            self.assertIn("CARD-COUNT flashcards/d.md:1: intro says 5 cards, found 3", out)

    def test_allowlist_stale_and_unreadable(self):
        with tempfile.TemporaryDirectory() as tmp:
            write(tmp, "flashcards/d.md", deck(2, claim=3))
            allow = Path(tmp) / "allow.txt"
            allow.write_text("flashcards/d.md | known\nflashcards/x.md | old\n", encoding="utf-8")
            code, out, _ = run(tmp, "--strict", "--allowlist", str(allow))
            self.assertEqual(code, 0, out)
            self.assertIn("STALE-ALLOW flashcards/x.md", out)
            code, _, err = run(tmp, "--allowlist", str(Path(tmp) / "missing.txt"))
            self.assertEqual(code, 2)
            self.assertIn("cannot read allowlist", err)


if __name__ == "__main__":
    unittest.main()
