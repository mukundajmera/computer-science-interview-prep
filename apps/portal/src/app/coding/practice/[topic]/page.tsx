import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  listProblemBankProblemsByTopic,
  listProblemBankTopics,
} from "@/content/registry";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { pageMetadata } from "@/lib/page-metadata";

interface Props {
  params: { topic: string };
}

function findTopic(topicSlug: string) {
  return listProblemBankTopics().find((topic) => topic.slug === topicSlug) ?? null;
}

export function generateStaticParams() {
  return listProblemBankTopics().map((topic) => ({
    topic: topic.slug,
  }));
}

export function generateMetadata({ params }: Props): Metadata {
  const topic = findTopic(params.topic);
  if (!topic) return {};

  return pageMetadata(topic.href, {
    title: `${topic.title} Practice Problems`,
    description: `${topic.count} canonical coding practice ${
      topic.count === 1 ? "problem" : "problems"
    } for ${topic.title}.`,
  });
}

export default function CodingPracticeTopicPage({ params }: Props) {
  const topic = findTopic(params.topic);
  if (!topic) notFound();

  const problems = listProblemBankProblemsByTopic(topic.slug);

  return (
    <div data-pagefind-body="">
      <div className="mb-4">
        <Link
          href="/coding/practice"
          className="text-sm text-muted hover:text-foreground"
        >
          ← Coding Problem Bank
        </Link>
      </div>

      <PageHeader
        title={topic.title}
        description={`${problems.length} ${
          problems.length === 1 ? "problem" : "problems"
        } in ${topic.title}.`}
      />

      <ContentSection>
        <ContentList
          items={problems.map((problem) => ({
            id: problem.id,
            href: problem.href,
            title: problem.title,
            difficulty: problem.difficulty,
          }))}
          emptyText="No problems available yet."
        />
      </ContentSection>
    </div>
  );
}
