import type { Metadata } from "next";
import { notFound } from "next/navigation";
import type { GenAIHLDProject } from "@/content/types";
import { buildRegistry } from "@/content/registry";
import { loadMarkdownSections } from "@/content/markdown-sections";
import { loadCodeBundle } from "@/content/code-files";
import { loadPageDiagrams } from "@/content/diagrams";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";

interface Props {
  params: { project: string };
}

function findProject(params: Props["params"]) {
  const { genaiHLD } = buildRegistry();
  return genaiHLD.find((p) => p.id === `genai-hld-${params.project}`);
}

/** Description source: the first tab the page actually renders. */
function leadDocPath(project: GenAIHLDProject) {
  return project.docs.problem ?? project.docs.design ?? project.docs.approach;
}

export function generateStaticParams() {
  const { genaiHLD } = buildRegistry();
  return genaiHLD.map((p) => ({
    project: p.id.replace("genai-hld-", ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const project = findProject(params);
  if (!project) return {};

  return buildArticleMetadata({
    title: project.title,
    href: project.href,
    description: await articleDescriptionFromMarkdown(
      leadDocPath(project),
      project.href
    ),
  });
}

export default async function GenAIHLDPage({ params }: Props) {
  const project = findProject(params);
  if (!project) notFound();

  const pageDiagrams = loadPageDiagrams(project.fsPath, Object.values(project.docs));
  const renderOptions = { diagramPaths: pageDiagrams.paths };

  const tabs = await loadMarkdownSections(
    project.docs,
    [
      { key: "problem", label: "Problem" },
      { key: "design", label: "Design" },
      { key: "approach", label: "Approach" },
    ] as const,
    project.href,
    renderOptions
  );
  const depthTabs = await loadMarkdownSections(
    project.docs,
    [
      { key: "rubric", label: "📊 Scoring Rubric" },
      { key: "pitfalls", label: "⚠️ Common Pitfalls" },
      { key: "followUps", label: "🔄 Follow-Up Variants" },
      { key: "comparison", label: "🆚 Comparison with Similar Systems" },
      { key: "strongAnswer", label: "✅ Strong Answer Outline" },
      { key: "interviewGuide", label: "🎤 Interview Guide" },
      { key: "interviewQA", label: "❓ Interview Q&A" },
    ] as const,
    project.href,
    renderOptions
  );

  return (
    <ContentArticlePage
      title={project.title}
      difficulty={project.difficulty}
      contentId={project.id}
      sections={tabs}
      moreSections={depthTabs}
      diagrams={pageDiagrams.diagrams}
      codeFiles={loadCodeBundle(project.fsPath)}
      emptyText="Content coming soon."
    />
  );
}
