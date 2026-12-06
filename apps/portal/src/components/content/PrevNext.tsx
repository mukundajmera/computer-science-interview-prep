import Link from "next/link";
import { buildRegistry } from "@/content/registry";
import type {
  ContentItem,
  DesignPattern,
  TheoryArticle,
} from "@/content/types";

interface SectionList {
  items: readonly ContentItem[];
  /** Registry items sharing a group key are treated as one reading section. */
  groupOf: (item: ContentItem) => string;
}

interface SectionNeighbors {
  prev: ContentItem | null;
  next: ContentItem | null;
}

const sameSection = () => "";

/**
 * Reading order for every registry section. Theory is grouped by topic area and
 * patterns by pattern category because those routes nest one folder per group;
 * every other section is a single flat list. Order is exactly the order the
 * registry emits: beginner pages first, then intermediate, then advanced, and
 * folder-name order inside one level (see content/unit-order.ts).
 */
function sectionLists(): SectionList[] {
  const registry = buildRegistry();
  return [
    {
      items: registry.theory,
      groupOf: (item) => (item as TheoryArticle).topicArea,
    },
    {
      items: registry.patterns,
      groupOf: (item) => (item as DesignPattern).patternCategory,
    },
    { items: registry.lldProjects, groupOf: sameSection },
    { items: registry.hldConcepts, groupOf: sameSection },
    { items: registry.hldProjects, groupOf: sameSection },
    { items: registry.genaiConcepts, groupOf: sameSection },
    { items: registry.genaiLLD, groupOf: sameSection },
    { items: registry.genaiHLD, groupOf: sameSection },
    { items: registry.codingTopics, groupOf: sameSection },
    { items: registry.caseStudies, groupOf: sameSection },
  ];
}

function findNeighbors(contentId: string): SectionNeighbors {
  const lists = sectionLists();
  for (const list of lists) {
    const current = list.items.find((item) => item.id === contentId);
    if (!current) continue;
    const group = list.groupOf(current);
    const siblings = list.items.filter((item) => list.groupOf(item) === group);
    const position = siblings.findIndex((item) => item.id === contentId);
    return {
      prev: position > 0 ? siblings[position - 1] : null,
      next:
        position >= 0 && position < siblings.length - 1
          ? siblings[position + 1]
          : null,
    };
  }
  return { prev: null, next: null };
}

function NeighborCard({
  item,
  direction,
}: {
  item: ContentItem;
  direction: "previous" | "next";
}) {
  const isPrevious = direction === "previous";
  return (
    <div className={`min-w-0 flex-1 ${isPrevious ? "text-left" : "sm:text-right"}`}>
      <Link
        href={item.href}
        className="block rounded-md border border-border px-3 py-2 hover:border-accent"
        aria-label={
          isPrevious ? `Previous article: ${item.title}` : `Next article: ${item.title}`
        }
      >
        <span className="block text-xs uppercase tracking-wide text-muted">
          {isPrevious ? "Previous" : "Next"}
        </span>
        <span className="mt-1 block text-sm font-medium text-foreground">
          {item.title}
        </span>
      </Link>
    </div>
  );
}

/**
 * Previous and next links inside the current section, taken from the registry
 * order. Server component: the registry only exists at build time.
 */
export function PrevNext({ contentId }: { contentId?: string }) {
  if (!contentId) return null;
  const { prev, next } = findNeighbors(contentId);
  if (!prev && !next) return null;

  return (
    <nav
      aria-label="Article navigation within this section"
      className="mt-12 flex flex-wrap items-stretch justify-between gap-3 border-t border-border pt-6"
    >
      {prev ? (
        <NeighborCard item={prev} direction="previous" />
      ) : (
        <span className="min-w-0 flex-1" aria-hidden="true" />
      )}
      {next ? <NeighborCard item={next} direction="next" /> : null}
    </nav>
  );
}
