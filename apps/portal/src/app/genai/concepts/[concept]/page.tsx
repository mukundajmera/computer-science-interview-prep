import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { buildRegistry } from "@/content/registry";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { loadCodeBundle } from "@/content/code-files";
import { loadMarkdownSections } from "@/content/markdown-sections";
import { loadPageDiagrams } from "@/content/diagrams";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";

interface Props {
  params: { concept: string };
}

function findConcept(params: Props["params"]) {
  const { genaiConcepts } = buildRegistry();
  return genaiConcepts.find((c) => c.id === `genai-concept-${params.concept}`);
}

export function generateStaticParams() {
  const { genaiConcepts } = buildRegistry();
  return genaiConcepts.map((c) => ({
    concept: c.id.replace("genai-concept-", ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const concept = findConcept(params);
  if (!concept) return {};

  return buildArticleMetadata({
    title: concept.title,
    href: concept.href,
    description: await articleDescriptionFromMarkdown(
      concept.markdownFile,
      concept.href
    ),
  });
}

export default async function GenAIConceptPage({ params }: Props) {
  const concept = findConcept(params);
  if (!concept) notFound();

  const raw = loadFile(concept.markdownFile);
  if (!raw) {
    return (
      <ContentArticlePage
        title={concept.title}
        difficulty={concept.difficulty}
        sections={[]}
        emptyText="Content coming soon."
      />
    );
  }

  const pageDiagrams = loadPageDiagrams(concept.fsPath, [concept.markdownFile, ...Object.values(concept.docs)]);
  const renderOptions = { diagramPaths: pageDiagrams.paths };
  const { html } = await renderPortalMarkdown(raw, concept.markdownFile, concept.href, renderOptions);

  const moreSections = await loadMarkdownSections(
    concept.docs,
    [
      { key: "advancedRag", label: "Advanced RAG" },
      { key: "ragEvaluation", label: "RAG Evaluation" },
      { key: "interviewQA", label: "Interview Q&A" },
    ] as const,
    concept.href,
    renderOptions
  );

  return (
    <ContentArticlePage
      title={concept.title}
      difficulty={concept.difficulty}
      contentId={concept.id}
      sections={[{ html }]}
      moreSections={moreSections}
      diagrams={pageDiagrams.diagrams}
      codeFiles={loadCodeBundle(concept.fsPath)}
    />
  );
}
