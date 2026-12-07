import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { buildRegistry } from "@/content/registry";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";
import { trackTitle } from "@/lib/route-titles";

interface Props {
  params: { topicArea: string; article: string };
}

function findArticle(params: Props["params"]) {
  const { theory } = buildRegistry();
  return theory.find(
    (a) =>
      a.topicArea === params.topicArea &&
      a.markdownFile.endsWith(`${params.article}.md`)
  );
}

export function generateStaticParams() {
  const { theory } = buildRegistry();
  return theory.map((a) => ({
    topicArea: a.topicArea,
    article: a.markdownFile.replace(/^.*\//, "").replace(/\.md$/, ""),
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const article = findArticle(params);
  if (!article) return {};

  return buildArticleMetadata({
    title: trackTitle(article.title, "theory"),
    href: article.href,
    description: await articleDescriptionFromMarkdown(
      article.markdownFile,
      article.href
    ),
  });
}

export default async function TheoryArticlePage({ params }: Props) {
  const article = findArticle(params);
  if (!article) notFound();

  const raw = loadFile(article.markdownFile);
  if (!raw) notFound();

  const { html } = await renderPortalMarkdown(raw, article.markdownFile, article.href);

  return (
    <ContentArticlePage
      title={article.title}
      difficulty={article.difficulty}
      contentId={article.id}
      sections={[{ html }]}
    />
  );
}
