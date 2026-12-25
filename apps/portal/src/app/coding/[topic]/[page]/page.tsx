import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import {
  buildRegistry,
  listAllCodingPackPages,
  listCodingPackPages,
} from "@/content/registry";
import { loadCodingPackPageContent } from "@/content/coding-topic";
import { ContentArticlePage } from "@/components/content/ContentArticlePage";
import {
  articleDescriptionFromMarkdown,
  buildArticleMetadata,
} from "@/lib/article-metadata";
import { trackTitle } from "@/lib/route-titles";

interface Props {
  params: { topic: string; page: string };
}

function findPackPage(params: Props["params"]) {
  const { codingTopics } = buildRegistry();
  const topic = codingTopics.find((item) => item.topic === params.topic);
  if (!topic) return null;

  const pages = listCodingPackPages(topic);
  const index = pages.findIndex((item) => item.slug === params.page);
  if (index === -1) return null;

  return {
    topic,
    page: pages[index],
    prev: index > 0 ? pages[index - 1] : null,
    next: index < pages.length - 1 ? pages[index + 1] : null,
  };
}

export function generateStaticParams() {
  return listAllCodingPackPages().map((page) => ({
    topic: page.topic,
    page: page.slug,
  }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const found = findPackPage(params);
  if (!found) return {};

  return buildArticleMetadata({
    title: trackTitle(`${found.topic.title}: ${found.page.title}`, "coding"),
    href: found.page.href,
    description: await articleDescriptionFromMarkdown(
      found.page.markdownFile,
      found.page.href
    ),
  });
}

export default async function CodingPackPageRoute({ params }: Props) {
  const found = findPackPage(params);
  if (!found) notFound();

  const section = await loadCodingPackPageContent(found.page);
  if (!section) notFound();

  const { topic, page, prev, next } = found;

  return (
    <div>
      <div className="mb-4">
        <Link
          href={topic.href}
          className="text-sm text-muted hover:text-foreground"
        >
          ← {topic.title}
        </Link>
      </div>

      <ContentArticlePage
        title={page.title}
        subtitle={topic.title}
        difficulty={page.difficulty}
        contentId={page.id}
        sections={[section]}
        emptyText="Content coming soon."
      />

      {prev || next ? (
        <nav
          aria-label="Pack page navigation"
          className="mt-12 flex flex-wrap items-stretch justify-between gap-3 border-t border-border pt-6"
        >
          {prev ? (
            <div className="min-w-0 flex-1 text-left">
              <Link
                href={prev.href}
                className="block rounded-md border border-border px-3 py-2 hover:border-accent"
                aria-label={`Previous page: ${prev.title}`}
              >
                <span className="block text-xs uppercase tracking-wide text-muted">
                  Previous
                </span>
                <span className="mt-1 block text-sm font-medium text-foreground">
                  {prev.title}
                </span>
              </Link>
            </div>
          ) : (
            <span className="min-w-0 flex-1" aria-hidden="true" />
          )}
          {next ? (
            <div className="min-w-0 flex-1 sm:text-right">
              <Link
                href={next.href}
                className="block rounded-md border border-border px-3 py-2 hover:border-accent"
                aria-label={`Next page: ${next.title}`}
              >
                <span className="block text-xs uppercase tracking-wide text-muted">
                  Next
                </span>
                <span className="mt-1 block text-sm font-medium text-foreground">
                  {next.title}
                </span>
              </Link>
            </div>
          ) : null}
        </nav>
      ) : null}
    </div>
  );
}
