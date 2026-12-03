import type { Metadata } from "next";
import { notFound } from "next/navigation";
import type { GenAILLDProject } from "@/content/types";
import { buildRegistry } from "@/content/registry";
import { loadMarkdownSections } from "@/content/markdown-sections";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";

interface Props {
  params: { project: string };
}

function findProject(params: Props["params"]) {
  const { genaiLLD } = buildRegistry();
  return genaiLLD.find((p) => p.id === `genai-lld-${params.project}`);
}

/** Description source: the first tab the page actually renders. */
function leadDocPath(project: GenAILLDProject) {
  return project.docs.problem ?? project.docs.design ?? project.docs.approach;
}

export function generateStaticParams() {
  const { genaiLLD } = buildRegistry();
  return genaiLLD.map((p) => ({
    project: p.id.replace("genai-lld-", ""),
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

export default async function GenAILLDPage({ params }: Props) {
  const project = findProject(params);
  if (!project) notFound();

  const tabs = await loadMarkdownSections(
    project.docs,
    [
      { key: "problem", label: "Problem" },
      { key: "design", label: "Design" },
      { key: "approach", label: "Approach" },
    ] as const,
    project.href
  );

  return (
    <ContentArticlePage
      title={project.title}
      difficulty={project.difficulty}
      contentId={project.id}
      sections={tabs}
      emptyText="Content coming soon."
    />
  );
}
