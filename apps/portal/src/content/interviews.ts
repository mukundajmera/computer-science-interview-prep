import {
  INTERVIEW_PROBLEMS as CURATED_INTERVIEW_PROBLEMS,
  type InterviewProblem,
} from "@/components/interview/interview-data";
import { listMarkdownFiles } from "@/content/loader";
import { GENAI_HLD_ORDER, HLD_PROJECT_ORDER, LLD_INTERVIEW_ORDER } from "@/content/prereq-order";
import { isBlockedBySourceProvenance } from "@/content/source-provenance";
import { lessonLevel, projectLevel } from "@/content/unit-levels";
import { slugToTitle } from "@/lib/slug-title";

const CODING_PACK_ORDER = [
  "two-pointers",
  "sliding-window",
  "binary-search",
  "bfs-dfs",
  "dynamic-programming",
  "greedy",
  "backtracking",
  "heap-priority-queue",
  "trie",
  "union-find",
];

const CODING_PACK_TITLES: Record<string, string> = {
  "bfs-dfs": "BFS/DFS",
  "heap-priority-queue": "Heap / Priority Queue",
  "union-find": "Union-Find",
};

const CODING_PACK_DIFFICULTY: Record<
  string,
  InterviewProblem["difficulty"]
> = {
  "dynamic-programming": "advanced",
};

let cachedInterviewProblems: InterviewProblem[] | null = null;

function titleFromSlug(slug: string): string {
  return (
    CODING_PACK_TITLES[slug] ??
    slugToTitle(slug)
  );
}

function codingPackSortKey(slug: string): number {
  const index = CODING_PACK_ORDER.indexOf(slug);
  return index === -1 ? Number.MAX_SAFE_INTEGER : index;
}

export function listCodingInterviewProblems(): InterviewProblem[] {
  return listMarkdownFiles("solutions")
    .filter((file) => /^coding-[a-z0-9-]+\.md$/.test(file))
    .filter((file) => !isBlockedBySourceProvenance(`solutions/${file}`))
    .map((file) => {
      const slug = file.replace(/^coding-/, "").replace(/\.md$/, "");
      return {
        slug: `${slug}-pack`,
        title: `${titleFromSlug(slug)} Pack`,
        type: "coding" as const,
        difficulty: CODING_PACK_DIFFICULTY[slug] ?? "intermediate",
        solutionPath: `solutions/${file}`,
      };
    })
    .sort(
      (left, right) =>
        codingPackSortKey(left.slug.replace(/-pack$/, "")) -
          codingPackSortKey(right.slug.replace(/-pack$/, "")) ||
        left.slug.localeCompare(right.slug)
    );
}


const LEVEL_RANK: Readonly<Record<InterviewProblem["difficulty"], number>> = {
  beginner: 0,
  intermediate: 1,
  advanced: 2,
};

function lldOrderRank(slug: string): number {
  const index = LLD_INTERVIEW_ORDER.indexOf(slug);
  return index === -1 ? Number.MAX_SAFE_INTEGER : index;
}

export function listLldInterviewProblems(): InterviewProblem[] {
  return listMarkdownFiles("solutions")
    .filter((file) => /^lld-[a-z0-9-]+\.md$/.test(file))
    .filter((file) => !isBlockedBySourceProvenance(`solutions/${file}`))
    .map((file) => {
      const slug = file.replace(/^lld-/, "").replace(/\.md$/, "");
      const curated = CURATED_INTERVIEW_PROBLEMS.find(
        (p) => p.type === "lld" && p.slug === slug
      );
      return {
        slug,
        title: curated ? curated.title : titleFromSlug(slug),
        type: "lld" as const,
        difficulty: projectLevel("lld", slug),
        solutionPath: `solutions/${file}`,
      };
    })
    .sort(
      (a, b) =>
        lldOrderRank(a.slug) - lldOrderRank(b.slug) ||
        LEVEL_RANK[a.difficulty] - LEVEL_RANK[b.difficulty] ||
        a.title.localeCompare(b.title)
    );
}

export function listInterviewProblems(): InterviewProblem[] {
  if (cachedInterviewProblems) return cachedInterviewProblems;

  const curatedProblems = CURATED_INTERVIEW_PROBLEMS.filter(
    (problem) =>
      problem.type !== "coding" &&
      !isBlockedBySourceProvenance(problem.solutionPath)
  );

  const nonLldCurated = curatedProblems
    .filter((problem) => problem.type !== "lld")
    .map((problem) => ({
      ...problem,
      difficulty:
        problem.type === "hld"
          ? projectLevel("hld", problem.slug)
          : problem.type === "genai-hld"
            ? lessonLevel("genai-hld", problem.slug)
            : problem.difficulty,
    }));
  
  // Prerequisite order inside each type, same lists the section pages use (stable: unlisted keep their place).
  for (const [type, order] of [["hld", HLD_PROJECT_ORDER], ["genai-hld", GENAI_HLD_ORDER]] as const) {
    const slots = nonLldCurated.map((problem, index) => (problem.type === type ? index : -1)).filter((index) => index >= 0);
    const sorted = slots
      .map((index) => nonLldCurated[index])
      .map((problem, position) => ({ problem, position }))
      .sort((a, b) => {
        const rank = (slug: string) => {
          const at = order.indexOf(slug);
          return at === -1 ? Number.MAX_SAFE_INTEGER : at;
        };
        const byLevel = LEVEL_RANK[a.problem.difficulty] - LEVEL_RANK[b.problem.difficulty];
        const byRank = rank(a.problem.slug) - rank(b.problem.slug);
        // HLD projects are level first (as in the /hld list); GenAI HLD is prerequisite first (as in /genai/hld).
        return (type === "hld" ? byLevel || byRank : byRank) || a.position - b.position;
      })
      .map((entry) => entry.problem);
    slots.forEach((index, i) => {
      nonLldCurated[index] = sorted[i];
    });
  }

  const firstLldProblemIndex = curatedProblems.findIndex(
    (problem) => problem.type === "lld"
  );
  
  const insertAt =
    firstLldProblemIndex === -1
      ? nonLldCurated.length
      : firstLldProblemIndex;

  // Beginner-friendly sets lead: LLD and coding come before the mostly advanced HLD sessions.
  const leading = nonLldCurated.slice(0, insertAt);
  const isSystemDesign = (problem: InterviewProblem) => problem.type === "hld" || problem.type === "genai-hld";
  cachedInterviewProblems = [
    ...leading.filter((problem) => !isSystemDesign(problem)),
    ...listLldInterviewProblems(),
    ...listCodingInterviewProblems(),
    ...leading.filter(isSystemDesign),
    ...nonLldCurated.slice(insertAt),
  ];

  return cachedInterviewProblems;
}
