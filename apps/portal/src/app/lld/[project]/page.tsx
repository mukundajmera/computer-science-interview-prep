import type { Metadata } from "next";
import { notFound } from "next/navigation";
import type { LLDProject } from "@/content/types";
import { buildRegistry } from "@/content/registry";
import { loadMarkdownSections } from "@/content/markdown-sections";
import { loadCodeBundle } from "@/content/code-files";
import { loadPageDiagrams } from "@/content/diagrams";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";
import { trackTitle } from "@/lib/route-titles";

interface Props {
  params: { project: string };
}

function findProject(params: Props["params"]) {
  const { lldProjects } = buildRegistry();
  return lldProjects.find((p) => p.id === `lld-${params.project}`);
}

/** Description source: the first tab the page actually renders. */
function leadDocPath(project: LLDProject) {
  return project.docs.problem ?? project.docs.design ?? project.docs.approach;
}

export function generateStaticParams() {
  const { lldProjects } = buildRegistry();
  return lldProjects.map((p) => ({
    project: p.id.replace("lld-", ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const project = findProject(params);
  if (!project) return {};

  return buildArticleMetadata({
    title: trackTitle(project.title, "lld"),
    href: project.href,
    description: await articleDescriptionFromMarkdown(
      leadDocPath(project),
      project.href
    ),
  });
}

export default async function LLDProjectPage({ params }: Props) {
  const project = findProject(params);
  if (!project) notFound();

  const pageDiagrams = loadPageDiagrams(project.fsPath, Object.values(project.docs));
  const renderOptions = { diagramPaths: pageDiagrams.paths };

  const docEntries = [
    { key: "problem", label: "Problem" },
    { key: "design", label: "Design" },
    { key: "approach", label: "Approach" },
    { key: "walkthrough", label: "Code Walkthrough" },
  ] as const;
  const tabs = await loadMarkdownSections(project.docs, docEntries, project.href, renderOptions);

  const depthEntries = [
    { key: "rubric", label: "📊 Scoring Rubric" },
    { key: "pitfalls", label: "⚠️ Common Pitfalls" },
    { key: "followUps", label: "🔄 Follow-Up Variants" },
    { key: "strongAnswer", label: "⭐ Strong Answer" },
  ] as const;
  const depthTabs = await loadMarkdownSections(
    project.docs,
    depthEntries,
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
    />
  );
}
