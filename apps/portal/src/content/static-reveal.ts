import { loadFile } from "@/content/loader";
import { listInterviewProblems } from "@/content/interviews";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { listQuizAnswerSlugs } from "@/content/quizzes";
import { loadPageDiagrams } from "@/content/diagrams";
import { renderRevealMarkdown } from "@/content/reveal-markdown";
import type { RevealMarkdownRequest } from "@/content/safe-content";

export interface StaticRevealMarkdownResult {
  html: string;
  sourcePath: string;
  diagrams: ReturnType<typeof loadPageDiagrams>["diagrams"];
}

export async function renderStaticRevealMarkdown(
  request: RevealMarkdownRequest,
  currentRoute: string
): Promise<StaticRevealMarkdownResult | null> {
  const interviewProblems = listInterviewProblems();

  const rendered = await renderRevealMarkdown(request, {
    includeSourcePath: true,
    solutionEntries: interviewProblems,
    quizSlugs: listQuizAnswerSlugs(),
    loadFile,
    renderMarkdown: async (markdown, markdownFile) => {
      const pageDiagrams = loadPageDiagrams(
        markdownFile.split("/").slice(0, -1).join("/"),
        [markdownFile]
      );
      return renderPortalMarkdown(markdown, markdownFile, currentRoute, {
        solutionEntries: interviewProblems,
        diagramPaths: pageDiagrams.paths,
      });
    },
  });
  if (!rendered || typeof rendered === "string") return null;
  const pageDiagrams = loadPageDiagrams(
    rendered.sourcePath.split("/").slice(0, -1).join("/"),
    [rendered.sourcePath]
  );
  return { ...rendered, diagrams: pageDiagrams.diagrams };
}
