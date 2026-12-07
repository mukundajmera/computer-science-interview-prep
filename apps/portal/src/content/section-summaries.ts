import { listInterviewProblems } from "@/content/interviews";
import { listQuizEntries } from "@/content/quizzes";
import { buildRegistry } from "@/content/registry";
import { listResourceEntries } from "@/content/resources";
import type { ContentRegistry } from "@/content/types";
import { PORTAL_SECTIONS, type PortalSection } from "@/lib/sections";

export interface PortalSectionSummary extends PortalSection {
  summary?: string;
}

interface SectionSummaryInput {
  registry: ContentRegistry;
  quizCount: number;
  resourceCount: number;
  interviewCount: number;
  sections?: PortalSection[];
}

function formatCount(count: number, singular: string, plural = `${singular}s`) {
  return `${count} ${count === 1 ? singular : plural}`;
}

export function createSectionSummaries({
  registry,
  quizCount,
  resourceCount,
  interviewCount,
  sections = PORTAL_SECTIONS,
}: SectionSummaryInput): PortalSectionSummary[] {
  const genaiCount =
    registry.genaiConcepts.length +
    registry.genaiLLD.length +
    registry.genaiHLD.length;

  const summaries = new Map<
    string,
    Partial<Pick<PortalSectionSummary, "description" | "summary">>
  >([
    [
      "/theory",
      {
        summary: formatCount(registry.theory.length, "article"),
      },
    ],
    [
      "/patterns",
      {
        summary: formatCount(registry.patterns.length, "pattern"),
      },
    ],
    [
      "/coding",
      {
        summary: formatCount(registry.codingTopics.length, "topic"),
      },
    ],
    [
      "/lld",
      {
        summary: formatCount(registry.lldProjects.length, "project"),
      },
    ],
    [
      "/hld-concepts",
      {
        summary: formatCount(registry.hldConcepts.length, "concept"),
      },
    ],
    [
      "/hld",
      {
        summary: formatCount(registry.hldProjects.length, "project"),
      },
    ],
    [
      "/genai",
      {
        description: `${formatCount(registry.genaiConcepts.length, "concept")}, ${formatCount(
          registry.genaiLLD.length,
          "LLD project"
        )}, ${formatCount(registry.genaiHLD.length, "HLD project")}`,
        summary: formatCount(genaiCount, "module"),
      },
    ],
    [
      "/case-studies",
      {
        summary: formatCount(registry.caseStudies.length, "study", "studies"),
      },
    ],
    [
      "/interview",
      {
        description: "Guided practice sessions",
        summary: formatCount(interviewCount, "drill"),
      },
    ],
    [
      "/quizzes",
      {
        summary: formatCount(quizCount, "quiz", "quizzes"),
      },
    ],
    [
      "/resources",
      {
        summary: formatCount(resourceCount, "resource"),
      },
    ],
  ]);

  return sections.map((section) => ({
    ...section,
    ...(summaries.get(section.href) ?? {}),
  }));
}

export function buildSectionSummaries(): PortalSectionSummary[] {
  return createSectionSummaries({
    registry: buildRegistry(),
    quizCount: listQuizEntries().length,
    resourceCount: listResourceEntries().length,
    interviewCount: listInterviewProblems().length,
  });
}
