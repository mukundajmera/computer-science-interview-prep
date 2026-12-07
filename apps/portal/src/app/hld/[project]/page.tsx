import type { Metadata } from "next";
import { notFound } from "next/navigation";
import type { HLDProject } from "@/content/types";
import { buildRegistry } from "@/content/registry";
import { loadMarkdownSections } from "@/content/markdown-sections";
import { loadCodeBundle } from "@/content/code-files";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";

interface Props {
  params: { project: string };
}

function findProject(params: Props["params"]) {
  const { hldProjects } = buildRegistry();
  return hldProjects.find((p) => p.id === `hld-${params.project}`);
}

/** Description source: the first tab the page actually renders. */
function leadDocPath(project: HLDProject) {
  return project.docs.problem ?? project.docs.design ?? project.docs.approach;
}

export function generateStaticParams() {
  const { hldProjects } = buildRegistry();
  return hldProjects.map((p) => ({
    project: p.id.replace("hld-", ""),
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

export default async function HLDProjectPage({ params }: Props) {
  const project = findProject(params);
  if (!project) notFound();

  const docEntries = [
    { key: "problem", label: "Problem" },
    { key: "design", label: "Design" },
    { key: "approach", label: "Approach" },
  ] as const;
  const tabs = await loadMarkdownSections(project.docs, docEntries, project.href);

  const depthEntries = [
    { key: "rubric", label: "📊 Scoring Rubric" },
    { key: "pitfalls", label: "⚠️ Common Pitfalls" },
    { key: "followUps", label: "🔄 Follow-Up Variants" },
    { key: "comparison", label: "🆚 Comparison with Similar Systems" },
    { key: "strongAnswer", label: "✅ Strong Answer Outline" },
  ] as const;
  const depthTabs = await loadMarkdownSections(
    project.docs,
    depthEntries,
    project.href
  );

  return (
    <ContentArticlePage
      title={project.title}
      difficulty={project.difficulty}
      contentId={project.id}
      sections={tabs}
      codeFiles={loadCodeBundle(project.fsPath)}
      moreSections={depthTabs}
    />
  );
}
