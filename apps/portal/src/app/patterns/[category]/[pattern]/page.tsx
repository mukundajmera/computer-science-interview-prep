import type { Metadata } from "next";
import { notFound } from "next/navigation";
import type { DesignPattern } from "@/content/types";
import { buildRegistry } from "@/content/registry";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { loadCodeBundle } from "@/content/code-files";
import { loadPageDiagrams } from "@/content/diagrams";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";

interface Props {
  params: { category: string; pattern: string };
}

function findPattern(params: Props["params"]) {
  const { patterns } = buildRegistry();
  return patterns.find(
    (p) =>
      p.patternCategory === params.category &&
      p.id === `pattern-${params.category}-${params.pattern}`
  );
}

/** Prefer THEORY.md, fall back to README.md */
function patternDocPath(pattern: DesignPattern) {
  return pattern.docs.theory ?? pattern.docs.readme;
}

export function generateStaticParams() {
  const { patterns } = buildRegistry();
  return patterns.map((p) => ({
    category: p.patternCategory,
    pattern: p.id.replace(`pattern-${p.patternCategory}-`, ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const pattern = findPattern(params);
  if (!pattern) return {};

  return buildArticleMetadata({
    title: pattern.title,
    href: pattern.href,
    description: await articleDescriptionFromMarkdown(
      patternDocPath(pattern),
      pattern.href
    ),
  });
}

export default async function PatternPage({ params }: Props) {
  const pattern = findPattern(params);
  if (!pattern) notFound();

  const mdPaths = Array.from(new Set([pattern.docs.theory, pattern.docs.readme].filter((file): file is string => Boolean(file))));
  const pageDiagrams = loadPageDiagrams(pattern.fsPath, mdPaths, {
    files: [`diagrams/patterns/${pattern.fsPath.split("/").slice(-2).join("/")}.mmd`],
  });
  const sections = await Promise.all(mdPaths.map(async (docPath) => {
    const raw = loadFile(docPath);
    return raw ? { html: (await renderPortalMarkdown(raw, docPath, pattern.href, { diagramPaths: pageDiagrams.paths })).html } : null;
  }));

  return (
    <ContentArticlePage
      title={pattern.title}
      subtitle={`Category: ${pattern.patternCategory}`}
      difficulty={pattern.difficulty}
      contentId={pattern.id}
      sections={sections.filter((section): section is { html: string } => section !== null)}
      diagrams={pageDiagrams.diagrams}
      codeFiles={loadCodeBundle(pattern.fsPath)}
      emptyText="No documentation available for this pattern yet."
    />
  );
}
