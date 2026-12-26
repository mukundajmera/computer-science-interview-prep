import type { Metadata } from "next";
import { notFound } from "next/navigation";
import type { HLDConcept } from "@/content/types";
import type { MarkdownSection } from "@/content/markdown-sections";
import { buildRegistry } from "@/content/registry";
import { loadMarkdownSections } from "@/content/markdown-sections";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { loadCodeBundle } from "@/content/code-files";
import { loadPageDiagrams } from "@/content/diagrams";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";
import { trackTitle } from "@/lib/route-titles";

interface Props {
  params: { concept: string };
}

function findConcept(params: Props["params"]) {
  const { hldConcepts } = buildRegistry();
  return hldConcepts.find((c) => c.id === `hld-concept-${params.concept}`);
}

/** Description source: the first tab the page actually renders. */
function leadDocPath(concept: HLDConcept) {
  return concept.docs.theory ?? concept.docs.interviewQA;
}

export function generateStaticParams() {
  const { hldConcepts } = buildRegistry();
  return hldConcepts.map((c) => ({
    concept: c.id.replace("hld-concept-", ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const concept = findConcept(params);
  if (!concept) return {};

  return buildArticleMetadata({
    title: trackTitle(concept.title, "hldConcept"),
    href: concept.href,
    description: await articleDescriptionFromMarkdown(
      leadDocPath(concept),
      concept.href
    ),
  });
}

export default async function HLDConceptPage({ params }: Props) {
  const concept = findConcept(params);
  if (!concept) notFound();

  const pageDiagrams = loadPageDiagrams(
    concept.fsPath,
    Object.values(concept.docs).flatMap((doc) => (Array.isArray(doc) ? doc : [doc]))
  );
  const renderOptions = { diagramPaths: pageDiagrams.paths };

  const docEntries = [
    { key: "theory", label: "Theory" },
    { key: "interviewQA", label: "Interview Q&A" },
  ] as const;
  const tabs = await loadMarkdownSections(concept.docs, docEntries, concept.href, renderOptions);
  const supplemental: MarkdownSection[] = [];
  for (const markdownFile of concept.docs.supplemental) {
    const raw = loadFile(markdownFile);
    if (!raw) continue;
    const { html } = await renderPortalMarkdown(raw, markdownFile, concept.href, renderOptions);
    supplemental.push({
      label: markdownFile.split("/").pop()?.replace(/\.md$/i, "") ?? "Supplemental guide",
      html,
    });
  }

  return (
    <ContentArticlePage
      title={concept.title}
      difficulty={concept.difficulty}
      contentId={concept.id}
      sections={[...tabs, ...supplemental]}
      diagrams={pageDiagrams.diagrams}
      codeFiles={loadCodeBundle(concept.fsPath)}
    />
  );
}
