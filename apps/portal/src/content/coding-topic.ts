import type { CodingTopic } from "./types";
import type { CodingPackPage, ProblemBankProblem } from "./registry";
import { loadFile } from "./loader";
import { renderPortalMarkdown } from "./portal-markdown";
import { loadCodeBundle, type CodeLanguage } from "./code-files";
import { isBlockedBySourceProvenance } from "./source-provenance";
import type { MarkdownSection } from "./markdown-sections";

export interface CodingTopicContent {
  sections: MarkdownSection[];
  codeFiles: CodeLanguage[];
}

/**
 * Render one numbered sub-page (`01-*.md` .. `08-*.md`) of a coding topic pack.
 * Returns `null` when the file is missing or blocked by provenance.
 */
export async function loadCodingPackPageContent(
  page: CodingPackPage
): Promise<MarkdownSection | null> {
  if (isBlockedBySourceProvenance(page.markdownFile)) return null;

  const raw = loadFile(page.markdownFile);
  if (!raw) return null;

  const { html } = await renderPortalMarkdown(
    raw,
    page.markdownFile,
    page.href
  );
  return { html };
}

/**
 * Render one canonical problem-bank Markdown page and its Java/Python solution
 * bundle. Returns `null` when the file is missing or blocked by provenance.
 */
export async function loadProblemBankProblemContent(
  problem: ProblemBankProblem
): Promise<{ section: MarkdownSection; codeFiles: CodeLanguage[] } | null> {
  if (isBlockedBySourceProvenance(problem.markdownFile)) return null;

  const raw = loadFile(problem.markdownFile);
  if (!raw) return null;

  const { html } = await renderPortalMarkdown(
    raw,
    problem.markdownFile,
    problem.href
  );
  return {
    section: { html },
    codeFiles: problem.hasCodeBundle ? loadCodeBundle(problem.fsPath) : [],
  };
}

/**
 * Everything one `/coding/<topic>` page shows: the topic's README, its problem
 * list (`PROBLEMS.md`), and the Java and Python solution and test files from the
 * topic folder. PROBLEMS.md keeps its own title, so it needs no section label.
 */
export async function loadCodingTopicContent(
  topic: CodingTopic
): Promise<CodingTopicContent> {
  const sections: MarkdownSection[] = [];

  const readme = loadFile(topic.markdownFile);
  if (readme) {
    const { html } = await renderPortalMarkdown(
      readme,
      topic.markdownFile,
      topic.href
    );
    sections.push({ html });
  }

  const problemsFile = topic.problemsFile;
  if (problemsFile && !isBlockedBySourceProvenance(problemsFile)) {
    const problems = loadFile(problemsFile);
    if (problems) {
      const { html } = await renderPortalMarkdown(
        problems,
        problemsFile,
        topic.href
      );
      sections.push({ html });
    }
  }

  return { sections, codeFiles: loadCodeBundle(topic.fsPath) };
}
