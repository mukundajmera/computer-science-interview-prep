import type { CodingTopic } from "./types";
import type { CodingPackPage, ProblemBankProblem } from "./registry";
import { listMarkdownFiles, loadFile } from "./loader";
import { renderPortalMarkdown } from "./portal-markdown";
import { loadCodeBundle, type CodeLanguage } from "./code-files";
import { isBlockedBySourceProvenance } from "./source-provenance";
import type { MarkdownSection } from "./markdown-sections";
import { slugToTitle } from "@/lib/slug-title";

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
  topic: CodingTopic,
  solutionEntries: Array<{ type: string; slug: string; solutionPath: string }> = []
): Promise<CodingTopicContent> {
  const sections: MarkdownSection[] = [];

  const readme = loadFile(topic.markdownFile);
  if (readme) {
    const { html } = await renderPortalMarkdown(
      readme,
      topic.markdownFile,
      topic.href,
      { solutionEntries }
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
        topic.href,
        { solutionEntries }
      );
      sections.push({ html });
    }
  }

  // Keep the complete numbered walkthrough track on the topic page as well as
  // on its individual routes, so learners can read the pack without GitHub.
  const walkthroughFiles = listMarkdownFiles(topic.fsPath).filter((name) =>
    /^\d{2}-[a-z0-9-]+\.md$/.test(name)
  );
  for (const file of walkthroughFiles) {
    const markdownFile = `${topic.fsPath}/${file}`;
    if (isBlockedBySourceProvenance(markdownFile)) continue;
    const raw = loadFile(markdownFile);
    if (!raw) continue;
    const { html } = await renderPortalMarkdown(raw, markdownFile, topic.href, {
      solutionEntries,
    });
    sections.push({ label: slugToTitle(file.replace(/\.md$/, "")), html });
  }

  return { sections, codeFiles: loadCodeBundle(topic.fsPath) };
}
