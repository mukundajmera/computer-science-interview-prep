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
  params: { topic: string };
}

function findTopic(params: Props["params"]) {
  const { codingTopics } = buildRegistry();
  return codingTopics.find((item) => item.topic === params.topic);
}

export function generateStaticParams() {
  const { codingTopics } = buildRegistry();
  return codingTopics.map((topic) => ({
    topic: topic.topic,
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const topic = findTopic(params);
  if (!topic) return {};

  return buildArticleMetadata({
    title: trackTitle(topic.title, "coding"),
    href: topic.href,
    description: await articleDescriptionFromMarkdown(
      topic.markdownFile,
      topic.href
    ),
  });
}

export default async function CodingTopicPage({ params }: Props) {
  const topic = findTopic(params);
  if (!topic) notFound();

  const raw = loadFile(topic.markdownFile);
  if (!raw) {
    return (
      <ContentArticlePage
        title={topic.title}
        difficulty={topic.difficulty}
        sections={[]}
        emptyText="Content coming soon."
      />
    );
  }

  const { html } = await renderPortalMarkdown(raw, topic.markdownFile, topic.href);

  return (
    <ContentArticlePage
      title={topic.title}
      difficulty={topic.difficulty}
      contentId={topic.id}
      sections={[{ html }]}
    />
  );
}
