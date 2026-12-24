import type { Metadata } from "next";
import Link from "next/link";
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

interface DeprecatedProject {
  kind: "deprecated";
  title: string;
  href: string;
  successorHref: string;
  successorTitle: string;
}

const DEPRECATED_PROJECTS: Record<string, DeprecatedProject> = {
  "llm-evaluation-safety-platform": {
    kind: "deprecated",
    title: "LLM Evaluation Safety Platform",
    href: "/genai/hld/llm-evaluation-safety-platform",
    successorHref: "/genai/hld/llm-eval-benchmark-platform",
    successorTitle: "LLM Evaluation & Benchmark Platform",
  },
  "llm-safety-eval-platform": {
    kind: "deprecated",
    title: "LLM Safety Eval Platform",
    href: "/genai/hld/llm-safety-eval-platform",
    successorHref: "/genai/hld/llm-eval-benchmark-platform",
    successorTitle: "LLM Evaluation & Benchmark Platform",
  },
};

type ProjectMatch =
  | (GenAIHLDProject & { kind?: "active" })
  | DeprecatedProject;

function findProject(params: Props["params"]): ProjectMatch | undefined {
  const { genaiHLD } = buildRegistry();
  const active = genaiHLD.find((p) => p.id === `genai-hld-${params.project}`);
  if (active) return active;
  return DEPRECATED_PROJECTS[params.project];
}

/** Description source: the first tab the page actually renders. */
function leadDocPath(project: GenAIHLDProject) {
  return project.docs.problem ?? project.docs.design ?? project.docs.approach;
}

export function generateStaticParams() {
  const { genaiHLD } = buildRegistry();
  return [
    ...genaiHLD.map((p) => ({
      project: p.id.replace("genai-hld-", ""),
    })),
    ...Object.keys(DEPRECATED_PROJECTS).map((project) => ({ project })),
  ];
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const project = findProject(params);
  if (!project) return {};

  if (project.kind === "deprecated") {
    return buildArticleMetadata({
      title: `${project.title} (Deprecated)`,
      href: project.href,
      description: `Deprecated: consolidated into ${project.successorTitle}.`,
      robots: { index: false, follow: true },
    });
  }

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

  if (project.kind === "deprecated") {
    return (
      <article className="mx-auto max-w-2xl py-12">
        <h1 className="text-3xl font-bold">{project.title}</h1>
        <p className="mt-4 text-muted">
          This legacy project is deprecated and has been consolidated into{" "}
          <Link
            href={project.successorHref}
            className="font-medium text-accent hover:underline"
          >
            {project.successorTitle}
          </Link>
          .
        </p>
        <p className="mt-6">
          <Link
            href={project.successorHref}
            className="inline-block rounded-lg border px-4 py-2 font-medium text-accent hover:bg-surface"
          >
            Go to {project.successorTitle} →
          </Link>
        </p>
      </article>
    );
  }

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
