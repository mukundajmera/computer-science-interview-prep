import type { StructuredQuiz } from "./quiz-parser";

/**
 * Question text and explanations are Markdown in the quiz source (fenced code, bold lead-ins).
 * Render each through the portal's sanitizing Markdown pipeline so the quiz page does not show
 * raw "```java" or "**Parking Lot System:**" text. `render` must return sanitized HTML.
 */
export async function renderQuizMarkdown(
  quiz: StructuredQuiz,
  render: (markdown: string) => Promise<string>
): Promise<StructuredQuiz> {
  const questions = await Promise.all(
    quiz.questions.map(async (q) => ({ ...q, textHtml: q.text ? await render(q.text) : "" }))
  );
  const answers: StructuredQuiz["answers"] = {};
  for (const [id, a] of Object.entries(quiz.answers)) {
    answers[Number(id)] = { ...a, explanationHtml: a.explanation ? await render(a.explanation) : "" };
  }
  return { ...quiz, questions, answers };
}
