import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { buildRegistry } from "@/content/registry";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { loadPageDiagrams } from "@/content/diagrams";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";

interface Props {
  params: { study: string };
}

function findStudy(params: Props["params"]) {
  const { caseStudies } = buildRegistry();
  return caseStudies.find((s) => s.id === `case-study-${params.study}`);
}

export function generateStaticParams() {
  const { caseStudies } = buildRegistry();
  return caseStudies.map((s) => ({
    study: s.id.replace("case-study-", ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const study = findStudy(params);
  if (!study) return {};

  return buildArticleMetadata({
    title: study.title,
    href: study.href,
    description: await articleDescriptionFromMarkdown(
      study.markdownFile,
      study.href
    ),
  });
}

export default async function CaseStudyPage({ params }: Props) {
  const study = findStudy(params);
  if (!study) notFound();

  const raw = loadFile(study.markdownFile);
  if (!raw) {
    return (
      <ContentArticlePage
        title={study.title}
        difficulty={study.difficulty}
        sections={[]}
        emptyText="Content coming soon."
      />
    );
  }

  const pageDiagrams = loadPageDiagrams(study.fsPath, [study.markdownFile]);
  const { html } = await renderPortalMarkdown(raw, study.markdownFile, study.href, {
    diagramPaths: pageDiagrams.paths,
  });

  return (
    <ContentArticlePage
      title={study.title}
      difficulty={study.difficulty}
      contentId={study.id}
      sections={[{ html }]}
      diagrams={pageDiagrams.diagrams}
    />
  );
}
