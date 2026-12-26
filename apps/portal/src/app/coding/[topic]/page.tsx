import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { buildRegistry } from "@/content/registry";
import { loadCodingTopicContent } from "@/content/coding-topic";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";
import { trackTitle } from "@/lib/route-titles";
import { listInterviewProblems } from "@/content/interviews";
import Link from "next/link";

const COMPANION_WALKTHROUGHS: Readonly<Record<string, string>> = {
  "01-two-pointers": "two-pointers",
  "02-sliding-window": "sliding-window",
  "06-binary-search": "binary-search",
  "07-heap": "heap-priority-queue",
};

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

  const { sections, codeFiles } = await loadCodingTopicContent(
    topic,
    listInterviewProblems()
  );
  const companionSlug = COMPANION_WALKTHROUGHS[topic.topic];

  return (
    <>
      {companionSlug ? (
        <div className="mx-auto mb-4 max-w-[70ch]">
          <Link
            href={`/coding/${companionSlug}`}
            className="text-sm text-accent underline underline-offset-4"
          >
            Read the companion pattern walkthrough
          </Link>
        </div>
      ) : null}
      <ContentArticlePage
        title={topic.title}
        difficulty={topic.difficulty}
        contentId={topic.id}
        sections={sections}
        emptyText="Content coming soon."
        codeFiles={codeFiles}
      />
    </>
  );
}
