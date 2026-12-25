import type { CodingTopic, ContentItem, ContentRegistry } from "./types";
import type { InterviewProblem } from "@/components/interview/interview-data";
import {
  listCodingPackPages,
  listProblemBankProblems,
  listProblemBankTopics,
} from "@/content/registry";
import { isPublicResourceCategorySlug } from "@/content/resource-policy";
import { PORTAL_SECTIONS, type PortalSection } from "@/lib/sections";
import { slugToTitle } from "@/lib/slug-title";

export type RouteSource =
  | "home"
  | "section"
  | "content"
  | "resource"
  | "quiz"
  | "interview"
  | "reveal";

export interface RouteManifestEntry {
  href: string;
  title: string;
  section: string;
  source: RouteSource;
  id?: string;
  description?: string;
  difficulty?: string;
  status?: string;
}

export interface RouteManifest {
  routes: RouteManifestEntry[];
  counts: {
    total: number;
    bySection: Record<string, number>;
  };
}

export interface RouteManifestInput {
  registry: ContentRegistry;
  quizSlugs: string[];
  quizAnswerSlugs?: string[];
  interviewProblems: InterviewProblem[];
  resourceEntries?: Array<{
    id: string;
    title: string;
    href: string;
    category: string;
  }>;
  flashcardDecks?: Array<{ id: string; title: string; category: string }>;
  sections?: PortalSection[];
}

const CONTENT_GROUPS: Array<{
  section: string;
  select: (registry: ContentRegistry) => ContentItem[];
}> = [
  { section: "Theory", select: (registry) => registry.theory },
  { section: "Design Patterns", select: (registry) => registry.patterns },
  { section: "Coding Patterns", select: (registry) => registry.codingTopics },
  { section: "LLD Projects", select: (registry) => registry.lldProjects },
  { section: "HLD Concepts", select: (registry) => registry.hldConcepts },
  { section: "HLD Projects", select: (registry) => registry.hldProjects },
  {
    section: "GenAI Systems",
    select: (registry) => [
      ...registry.genaiConcepts,
      ...registry.genaiLLD,
      ...registry.genaiHLD,
    ],
  },
  { section: "Case Studies", select: (registry) => registry.caseStudies },
];
const ROUTE_SEGMENT_PATTERN = /^[A-Za-z0-9][A-Za-z0-9-]*$/;
const PUBLIC_ROUTE_ROOTS = new Set([
  "case-studies",
  "coding",
  "concepts",
  "flashcards",
  "genai",
  "guides",
  "hld",
  "hld-concepts",
  "interview",
  "learning-paths",
  "lld",
  "patterns",
  "progress",
  "quizzes",
  "resources",
  "reveal",
  "start",
  "theory",
]);

export type GuideSectionHub = "/lld" | "/hld-concepts" | "/hld" | "/genai";

export interface PortalGuide {
  slug: string;
  href: string;
  title: string;
  description: string;
  markdownFile: string;
  section: string;
  sectionHref: GuideSectionHub;
}

export const PORTAL_GUIDES: PortalGuide[] = [
  {
    slug: "how-to-approach",
    href: "/guides/how-to-approach",
    title: "How to Approach LLD Problems",
    description:
      "A structured 7-step framework for tackling Low-Level Design interview problems.",
    markdownFile: "02-lld-projects/HOW-TO-APPROACH.md",
    section: "LLD Projects",
    sectionHref: "/lld",
  },
  {
    slug: "interview-qa",
    href: "/guides/interview-qa",
    title: "LLD Interview Q&A",
    description:
      "Focused follow-up bank with 40+ graded low-level design interview questions.",
    markdownFile: "02-lld-projects/INTERVIEW-QA.md",
    section: "LLD Projects",
    sectionHref: "/lld",
  },
  {
    slug: "technology-selection",
    href: "/guides/technology-selection",
    title: "Technology Selection Guide",
    description:
      "How to pick a storage engine, queue, or cache by workload and justify trade-offs aloud.",
    markdownFile: "03-hld-concepts/TECHNOLOGY-SELECTION.md",
    section: "HLD Concepts",
    sectionHref: "/hld-concepts",
  },
  {
    slug: "design-template",
    href: "/guides/design-template",
    title: "HLD Design Template",
    description:
      "Reusable step-by-step template for practicing high-level system design interviews.",
    markdownFile: "04-hld-projects/DESIGN-TEMPLATE.md",
    section: "HLD Projects",
    sectionHref: "/hld",
  },
  {
    slug: "genai-sd-framework",
    href: "/guides/genai-sd-framework",
    title: "GenAI System Design Framework",
    description:
      "A reusable 6-step structure for answering any GenAI/LLM system design question.",
    markdownFile: "06-genai-systems/GENAI-SD-FRAMEWORK.md",
    section: "GenAI Systems",
    sectionHref: "/genai",
  },
  {
    slug: "classic-vs-genai",
    href: "/guides/classic-vs-genai",
    title: "Classic vs GenAI System Design",
    description:
      "What stays the same, what changes with LLMs, and how to bridge the two in interviews.",
    markdownFile: "06-genai-systems/CLASSIC-VS-GENAI.md",
    section: "GenAI Systems",
    sectionHref: "/genai",
  },
  {
    slug: "pitfalls",
    href: "/guides/pitfalls",
    title: "GenAI System Design Pitfalls",
    description:
      "The 10 most common GenAI system design interview mistakes and how to fix each.",
    markdownFile: "06-genai-systems/PITFALLS.md",
    section: "GenAI Systems",
    sectionHref: "/genai",
  },
];

export function getPortalGuide(slug: string): PortalGuide | undefined {
  return PORTAL_GUIDES.find((guide) => guide.slug === slug);
}

export function listGuidesForSection(sectionHref: GuideSectionHub): PortalGuide[] {
  return PORTAL_GUIDES.filter((guide) => guide.sectionHref === sectionHref);
}

function assertSafeRoute(href: string) {
  if (
    !href.startsWith("/") ||
    href.includes("//") ||
    (href.length > 1 && href.endsWith("/")) ||
    href.includes("?") ||
    href.includes("#") ||
    href.includes("\\") ||
    /^[a-z][a-z0-9+.-]*:/i.test(href)
  ) {
    throw new Error(`Unsafe portal route: ${href}`);
  }

  if (href === "/") return;

  const segments = href.split("/").filter(Boolean);
  const [root] = segments;
  if (!root || !PUBLIC_ROUTE_ROOTS.has(root)) {
    throw new Error(`Unsafe portal route: ${href}`);
  }
  if (
    root === "resources" &&
    segments.length > 1 &&
    !isPublicResourceCategorySlug(segments[1])
  ) {
    throw new Error(`Unsafe portal route: ${href}`);
  }

  for (const segment of segments) {
    let decodedSegment: string;
    try {
      decodedSegment = decodeURIComponent(segment);
    } catch {
      throw new Error(`Unsafe portal route: ${href}`);
    }

    if (
      decodedSegment !== segment ||
      decodedSegment === "." ||
      decodedSegment === ".." ||
      !ROUTE_SEGMENT_PATTERN.test(decodedSegment)
    ) {
      throw new Error(`Unsafe portal route: ${href}`);
    }
  }
}

function addRoute(
  routes: RouteManifestEntry[],
  seen: Set<string>,
  route: RouteManifestEntry
) {
  assertSafeRoute(route.href);

  if (seen.has(route.href)) {
    throw new Error(`Duplicate portal route: ${route.href}`);
  }
  seen.add(route.href);
  routes.push(route);
}

function slugToLabel(slug: string): string {
  return slugToTitle(slug);
}

function uniqueSorted(values: string[]): string[] {
  return Array.from(new Set(values)).sort((a, b) => a.localeCompare(b));
}

function addGroupingRoutes(
  routes: RouteManifestEntry[],
  seen: Set<string>,
  input: RouteManifestInput
) {
  for (const group of ["concepts", "lld", "hld"] as const) {
    addRoute(routes, seen, {
      href: `/genai/${group}`,
      title: `GenAI ${slugToLabel(group)}`,
      section: "GenAI Systems",
      source: "section",
      description: `GenAI ${slugToLabel(group)} index`,
    });
  }

  for (const topicArea of uniqueSorted(
    input.registry.theory.map((article) => article.topicArea)
  )) {
    addRoute(routes, seen, {
      href: `/theory/${topicArea}`,
      title: slugToLabel(topicArea),
      section: "Theory",
      source: "section",
      description: "Theory topic area",
    });
  }

  for (const category of uniqueSorted(
    input.registry.patterns.map((pattern) => pattern.patternCategory)
  )) {
    addRoute(routes, seen, {
      href: `/patterns/${category}`,
      title: `${slugToLabel(category)} Patterns`,
      section: "Design Patterns",
      source: "section",
      description: "Design pattern category",
    });
  }
}

export function createRouteManifest(input: RouteManifestInput): RouteManifest {
  const sections = input.sections ?? PORTAL_SECTIONS;
  const routes: RouteManifestEntry[] = [];
  const seen = new Set<string>();

  addRoute(routes, seen, {
    href: "/",
    title: "System Design Interview Prep",
    section: "Home",
    source: "home",
    description: "All curriculum sections",
  });

  for (const section of sections) {
    addRoute(routes, seen, {
      href: section.href,
      title: section.label,
      section: section.label,
      source: "section",
      description: section.description,
    });
  }

  addGroupingRoutes(routes, seen, input);

  addRoute(routes, seen, {
    href: "/concepts",
    title: "Concepts Quick Reference",
    section: "Resources",
    source: "section",
    description: "Quick reference cheatsheet for all major concepts",
  });

  addRoute(routes, seen, {
    href: "/guides",
    title: "Guides",
    section: "Guides",
    source: "section",
    description: "Frameworks, templates, and reference guides for LLD, HLD, and GenAI interviews",
  });

  for (const guide of PORTAL_GUIDES) {
    addRoute(routes, seen, {
      href: guide.href,
      title: guide.title,
      section: "Guides",
      source: "resource",
      id: `guide-${guide.slug}`,
      description: guide.description,
    });
  }

  for (const group of CONTENT_GROUPS) {
    for (const item of group.select(input.registry)) {
      addRoute(routes, seen, {
        href: item.href,
        title: item.title,
        section: group.section,
        source: "content",
        id: item.id,
        difficulty: item.difficulty,
        status: item.status,
      });
      if (item.category === "coding-topic") {
        for (const packPage of listCodingPackPages(item as CodingTopic)) {
          addRoute(routes, seen, {
            href: packPage.href,
            title: packPage.title,
            section: group.section,
            source: "content",
            id: packPage.id,
            difficulty: packPage.difficulty,
            status: item.status,
          });
        }
      }
    }
  }

  for (const resource of input.resourceEntries ?? []) {
    addRoute(routes, seen, {
      href: resource.href,
      title: resource.title,
      section: "Resources",
      source: "resource",
      id: resource.id,
      description: resource.category,
    });
  }

  const problemBankTopics = listProblemBankTopics();
  const problemBankProblems = listProblemBankProblems();
  if (problemBankTopics.length > 0 || problemBankProblems.length > 0) {
    addRoute(routes, seen, {
      href: "/coding/practice",
      title: "Coding Problem Bank",
      section: "Coding Patterns",
      source: "section",
      description: "Canonical coding practice problems organized by topic",
    });

    for (const topic of problemBankTopics) {
      addRoute(routes, seen, {
        href: topic.href,
        title: `${topic.title} Practice`,
        section: "Coding Patterns",
        source: "section",
        description: `${topic.count} practice ${topic.count === 1 ? "problem" : "problems"}`,
      });
    }

    for (const problem of problemBankProblems) {
      addRoute(routes, seen, {
        href: problem.href,
        title: problem.title,
        section: "Coding Patterns",
        source: "content",
        id: problem.id,
        difficulty: problem.difficulty,
        status: "complete",
      });
    }
  }

  for (const deck of input.flashcardDecks ?? []) {
    addRoute(routes, seen, {
      href: `/flashcards/${deck.id}`,
      title: `${deck.title} Flashcards`,
      section: "Flashcards",
      source: "content",
      id: `flashcards-${deck.id}`,
      description: deck.category,
    });
  }

  for (const slug of input.quizSlugs) {
    addRoute(routes, seen, {
      href: `/quizzes/${slug}`,
      title: `${slugToTitle(slug)} Quiz`,
      section: "Quizzes",
      source: "quiz",
      id: `quiz-${slug}`,
    });
  }

  for (const problem of input.interviewProblems) {
    addRoute(routes, seen, {
      href: `/interview/${problem.type}/${problem.slug}`,
      title: problem.title,
      section: "Interview Mode",
      source: "interview",
      id: `interview-${problem.type}-${problem.slug}`,
      difficulty: problem.difficulty,
    });
    addRoute(routes, seen, {
      href: `/reveal/solution/${problem.type}/${problem.slug}`,
      title: `${problem.title} Coach Answer`,
      section: "Reveal",
      source: "reveal",
      id: `reveal-solution-${problem.type}-${problem.slug}`,
      description: "Static reveal route for interview coach answer",
    });
  }

  for (const slug of input.quizAnswerSlugs ?? []) {
    addRoute(routes, seen, {
      href: `/reveal/quiz-answer/${slug}`,
      title: `${slugToLabel(slug)} Answer Key`,
      section: "Reveal",
      source: "reveal",
      id: `reveal-quiz-answer-${slug}`,
      description: "Static reveal route for quiz answer key",
    });
  }

  return {
    routes,
    counts: {
      total: routes.length,
      bySection: routes.reduce<Record<string, number>>((acc, route) => {
        if (
          route.source === "home" ||
          route.source === "section" ||
          route.source === "reveal"
        ) {
          return acc;
        }
        acc[route.section] = (acc[route.section] ?? 0) + 1;
        return acc;
      }, {}),
    },
  };
}
