import type { CodingTopic } from "./types";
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
