import fs from "fs";
import path from "path";
import { slugToTitle } from "@/lib/utils";
import { CODING_SUPPORT_DIRS } from "@/content/coding-policy";
import { listDirs, listMarkdownFiles, fileExists, loadFile } from "./loader";
import { REPO_ROOT } from "./safe-content";
import {
  parseLearningFrontmatter,
  type LearningMetadata,
} from "./learning-metadata";
import { lessonLevel, projectLevel } from "./unit-levels";
import { orderByLevel, orderExplicit } from "./unit-order";
import {
  CASE_STUDY_ORDER,
  GENAI_CONCEPT_ORDER,
  HLD_CONCEPT_ORDER,
  PATTERN_ORDER,
  THEORY_PAGE_ORDER,
  CODING_TOPIC_ORDER,
  LLD_PROJECT_ORDER,
  HLD_PROJECT_ORDER,
  GENAI_HLD_ORDER,
} from "./prereq-order";
import { isDraftContent, type DraftFlag } from "./draft-detection";
import {
  filterAllowedPortalSourcePath,
  isBlockedBySourceProvenance,
} from "./source-provenance";
import type {
  ContentRegistry,
  TheoryArticle,
  DesignPattern,
  LLDProject,
  HLDConcept,
  HLDProject,
  GenAIConcept,
  GenAILLDProject,
  GenAIHLDProject,
  CodingTopic,
  CaseStudy,
  Difficulty,
} from "./types";

export interface CodingPackPage {
  id: string;
  topic: string;
  slug: string;
  title: string;
  href: string;
  markdownFile: string;
  difficulty: Difficulty;
}

const CODING_PACK_PAGE_FILE = /^\d{2}-[a-z0-9-]+\.md$/;

/** List the numbered sub-pages (`01-*.md` .. `08-*.md`) of a coding topic pack. */
export function listCodingPackPages(topic: CodingTopic): CodingPackPage[] {
  return listMarkdownFiles(topic.fsPath)
    .filter((file) => CODING_PACK_PAGE_FILE.test(file))
    .map((file) => {
      const slug = file.replace(/\.md$/, "");
      const markdownFile = `${topic.fsPath}/${file}`;
      return {
        id: `coding-${topic.topic}-${slug}`,
        topic: topic.topic,
        slug,
        title: slugToTitle(slug),
        href: `/coding/${topic.topic}/${slug}`,
        markdownFile,
        difficulty: topic.difficulty,
      };
    })
    .filter((page) => !isBlockedBySourceProvenance(page.markdownFile));
}

/** List all numbered sub-pages across every coding topic pack in registry order. */
export function listAllCodingPackPages(): CodingPackPage[] {
  const { codingTopics } = buildRegistry();
  return codingTopics.flatMap((topic) => listCodingPackPages(topic));
}

function checkDoc(base: string, name: string): string | null {
  const p = `${base}/${name}`;
  return fileExists(p) ? filterAllowedPortalSourcePath(p) : null;
}

function conceptSupplementalDocs(concept: string, base: string): string[] {
  const namesByConcept: Readonly<Record<string, readonly string[]>> = {
    mlops: ["feature-store-architecture.md", "model-inference-serving.md"],
    "network-protocol-evolution": ["COMPARISON.md", "PITFALLS.md", "FOLLOW-UPS.md"],
    observability: ["distributed-tracing-opentelemetry.md"],
    "nosql-databases": ["README.md"],
  };
  return (namesByConcept[concept] ?? [])
    .map((name) => checkDoc(base, name))
    .filter((doc): doc is string => doc !== null);
}

function isDeprecatedReadme(readmePath: string): boolean {
  const raw = loadFile(readmePath);
  if (!raw) return false;
  const firstLine =
    raw.split(/\r?\n/).find((line) => line.trim().length > 0) ?? "";
  return /^#\s+(?:⚠️\s*)?Deprecated\b/i.test(firstLine.trim());
}

/** Memoized registry — computed once per process (build or dev server) */
let _cachedRegistry: ContentRegistry | null = null;

/** Hrefs of draft (stub) pages, memoized alongside the registry */
let _cachedDraftHrefs: ReadonlySet<string> | null = null;

/** Mark an item as draft when its main document is a stub page */
type DraftableItem = { href: string } & DraftFlag;

function flagDraft(item: DraftableItem, mainDoc: string | null): void {
  if (!mainDoc) return;
  const raw = loadFile(mainDoc);
  if (raw !== null && isDraftContent(raw)) item.draft = true;
}

/** Hrefs of draft pages: reachable by direct URL, hidden from search */
export function getDraftHrefs(): ReadonlySet<string> {
  if (!_cachedDraftHrefs) buildRegistry();
  return _cachedDraftHrefs ?? new Set();
}

/** Build the full content registry by scanning the repo tree (memoized) */
export function buildRegistry(): ContentRegistry {
  if (_cachedRegistry) return _cachedRegistry;

  // --- 00-theory ---
  const theory: TheoryArticle[] = [];
  for (const area of listDirs("00-theory")) {
    for (const file of listMarkdownFiles(`00-theory/${area}`)) {
      const slug = file.replace(/\.md$/, "");
      const markdownFile = `00-theory/${area}/${file}`;
      if (isBlockedBySourceProvenance(markdownFile)) continue;
      theory.push({
        id: `theory-${area}-${slug}`,
        title: slugToTitle(slug),
        category: "theory",
        difficulty: lessonLevel("theory", `${area}/${slug}`),
        href: `/theory/${area}/${slug}`,
        status: "complete",
        fsPath: `00-theory/${area}`,
        topicArea: area,
        markdownFile,
      });
    }
  }

  // --- 01-design-patterns ---
  const patterns: DesignPattern[] = [];
  for (const cat of listDirs("01-design-patterns") as Array<
    "creational" | "structural" | "behavioral"
  >) {
    if (!["creational", "structural", "behavioral"].includes(cat)) continue;
    for (const pat of listDirs(`01-design-patterns/${cat}`)) {
      const base = `01-design-patterns/${cat}/${pat}`;
      patterns.push({
        id: `pattern-${cat}-${pat}`,
        title: slugToTitle(pat),
        category: "pattern",
        patternCategory: cat as "creational" | "structural" | "behavioral",
        difficulty: lessonLevel("pattern", `${cat}/${pat}`),
        href: `/patterns/${cat}/${pat}`,
        status: "complete",
        fsPath: base,
        docs: {
          readme: checkDoc(base, "README.md"),
          theory: checkDoc(base, "THEORY.md"),
        },
      });
    }
  }

  // --- 02-lld-projects ---
  const lldProjects: LLDProject[] = [];
  for (const proj of listDirs("02-lld-projects")) {
    const base = `02-lld-projects/${proj}`;
    if (!checkDoc(base, "PROBLEM.md")) continue;
    lldProjects.push({
      id: `lld-${proj}`,
      title: slugToTitle(proj),
      category: "lld-project",
      difficulty: projectLevel("lld", proj),
      href: `/lld/${proj}`,
      status: "complete",
      fsPath: base,
      docs: {
        problem: checkDoc(base, "PROBLEM.md"),
        design: checkDoc(base, "DESIGN.md"),
        approach: checkDoc(base, "APPROACH.md"),
        walkthrough: checkDoc(base, "CODE-WALKTHROUGH.md"),
        rubric: checkDoc(base, "RUBRIC.md"),
        pitfalls: checkDoc(base, "PITFALLS.md"),
        followUps: checkDoc(base, "FOLLOW-UPS.md"),
        strongAnswer: checkDoc(base, "STRONG-ANSWER.md"),
      },
    });
  }

  // --- 03-hld-concepts ---
  const hldConcepts: HLDConcept[] = [];
  for (const concept of listDirs("03-hld-concepts")) {
    const base = `03-hld-concepts/${concept}`;
    const theory = checkDoc(base, "THEORY.md");
    const interviewQA = checkDoc(base, "INTERVIEW-QA.md");
    hldConcepts.push({
      id: `hld-concept-${concept}`,
      title: slugToTitle(concept),
      category: "hld-concept",
      difficulty: lessonLevel("hld-concept", concept),
      href: `/hld-concepts/${concept}`,
      status: theory && interviewQA ? "complete" : "coming-soon",
      fsPath: base,
      docs: {
        theory,
        interviewQA,
        supplemental: conceptSupplementalDocs(concept, base),
      },
    });
  }

  // --- 04-hld-projects ---
  const hldProjects: HLDProject[] = [];
  for (const proj of listDirs("04-hld-projects")) {
    const base = `04-hld-projects/${proj}`;
    const problem = checkDoc(base, "PROBLEM.md");
    const design = checkDoc(base, "DESIGN.md");
    // A folder with no problem and no design is tooling (04-hld-projects/tools), not a lesson.
    if (!problem && !design) continue;
    const approach = checkDoc(base, "APPROACH.md");
    const walkthrough = checkDoc(base, "CODE-WALKTHROUGH.md");
    const capacity = checkDoc(base, "CAPACITY.md");
    const rubric = checkDoc(base, "RUBRIC.md");
    const pitfalls = checkDoc(base, "PITFALLS.md");
    const followUps = checkDoc(base, "FOLLOW-UPS.md");
    const comparison = checkDoc(base, "COMPARISON.md");
    const strongAnswer = checkDoc(base, "STRONG-ANSWER.md");
    hldProjects.push({
      id: `hld-${proj}`,
      title: slugToTitle(proj),
      category: "hld-project",
      difficulty: projectLevel("hld", proj),
      href: `/hld/${proj}`,
      status: problem && design ? "complete" : "coming-soon",
      fsPath: base,
      docs: {
        problem,
        design,
        approach,
        walkthrough,
        capacity,
        rubric,
        pitfalls,
        followUps,
        comparison,
        strongAnswer,
      },
    });
  }

  // --- 06-genai-systems/00-concepts ---
  const genaiConcepts: GenAIConcept[] = [];
  for (const concept of listDirs("06-genai-systems/00-concepts")) {
    const base = `06-genai-systems/00-concepts/${concept}`;
    const readme = `${base}/README.md`;
    if (isBlockedBySourceProvenance(readme)) continue;
    genaiConcepts.push({
      id: `genai-concept-${concept}`,
      title: slugToTitle(concept),
      category: "genai-concept",
      difficulty: lessonLevel("genai-concept", concept),
      href: `/genai/concepts/${concept}`,
      status: fileExists(readme) ? "complete" : "coming-soon",
      fsPath: base,
      markdownFile: readme,
      docs: {
        interviewQA: checkDoc(base, "INTERVIEW-QA.md"),
        advancedRag: checkDoc(base, "ADVANCED-RAG.md"),
        ragEvaluation: checkDoc(base, "RAG-EVALUATION.md"),
      },
    });
  }

  // --- 06-genai-systems/01-llm-lld-projects ---
  const genaiLLD: GenAILLDProject[] = [];
  for (const proj of listDirs("06-genai-systems/01-llm-lld-projects")) {
    const base = `06-genai-systems/01-llm-lld-projects/${proj}`;
    genaiLLD.push({
      id: `genai-lld-${proj}`,
      title: slugToTitle(proj),
      category: "genai-lld",
      difficulty: lessonLevel("genai-lld", proj),
      href: `/genai/lld/${proj}`,
      status: checkDoc(base, "PROBLEM.md") ? "complete" : "coming-soon",
      fsPath: base,
      docs: {
        problem: checkDoc(base, "PROBLEM.md"),
        design: checkDoc(base, "DESIGN.md"),
        approach: checkDoc(base, "APPROACH.md"),
        walkthrough: checkDoc(base, "CODE-WALKTHROUGH.md"),
        rubric: checkDoc(base, "RUBRIC.md"),
        pitfalls: checkDoc(base, "PITFALLS.md"),
        followUps: checkDoc(base, "FOLLOW-UPS.md"),
      },
    });
  }

  // --- 06-genai-systems/02-llm-hld-projects ---
  const genaiHLD: GenAIHLDProject[] = [];
  for (const proj of listDirs("06-genai-systems/02-llm-hld-projects")) {
    const base = `06-genai-systems/02-llm-hld-projects/${proj}`;
    if (isDeprecatedReadme(`${base}/README.md`)) continue;
    genaiHLD.push({
      id: `genai-hld-${proj}`,
      title: slugToTitle(proj),
      category: "genai-hld",
      difficulty: lessonLevel("genai-hld", proj),
      href: `/genai/hld/${proj}`,
      status: checkDoc(base, "PROBLEM.md") ? "complete" : "coming-soon",
      fsPath: base,
      docs: {
        problem: checkDoc(base, "PROBLEM.md"),
        design: checkDoc(base, "DESIGN.md"),
        approach: checkDoc(base, "APPROACH.md"),
        rubric: checkDoc(base, "RUBRIC.md"),
        pitfalls: checkDoc(base, "PITFALLS.md"),
        followUps: checkDoc(base, "FOLLOW-UPS.md"),
        comparison: checkDoc(base, "COMPARISON.md"),
        strongAnswer: checkDoc(base, "STRONG-ANSWER.md"),
        interviewGuide: checkDoc(base, "INTERVIEW-GUIDE.md"),
        interviewQA: checkDoc(base, "INTERVIEW-QA.md"),
      },
    });
  }

  // --- 05-coding-problems ---
  const codingTopics: CodingTopic[] = [];
  for (const topic of listDirs("05-coding-problems")) {
    if (CODING_SUPPORT_DIRS.has(topic)) continue;
    const base = `05-coding-problems/${topic}`;
    const readme = checkDoc(base, "README.md");
    if (isBlockedBySourceProvenance(`${base}/README.md`)) continue;
    codingTopics.push({
      id: `coding-${topic}`,
      title: slugToTitle(topic),
      category: "coding-topic",
      difficulty: lessonLevel("coding", topic),
      href: `/coding/${topic}`,
      status: readme ? "complete" : "coming-soon",
      fsPath: base,
      topic,
      markdownFile: readme ?? `${base}/README.md`,
      problemsFile: checkDoc(base, "PROBLEMS.md"),
    });
  }

  // --- case-studies ---
  const caseStudies: CaseStudy[] = [];
  for (const study of listDirs("case-studies")) {
    const base = `case-studies/${study}`;
    const readme = `${base}/README.md`;
    // A folder without a README is an asset folder (case-studies/diagrams), not a case study.
    if (!fileExists(readme)) continue;
    if (isBlockedBySourceProvenance(readme)) continue;
    caseStudies.push({
      id: `case-study-${study}`,
      title: slugToTitle(study),
      category: "case-study",
      difficulty: lessonLevel("case-study", study),
      href: `/case-studies/${study}`,
      status: fileExists(readme) ? "complete" : "coming-soon",
      fsPath: base,
      markdownFile: readme,
    });
  }

  const draftHrefs = new Set<string>();
  const flagAll = <T extends { href: string }>(
    items: T[],
    mainDoc: (item: T) => string | null
  ) => {
    for (const item of items) {
      flagDraft(item as DraftableItem, mainDoc(item));
      if ((item as DraftableItem).draft) draftHrefs.add(item.href);
    }
  };
  flagAll(theory, (t: TheoryArticle) => t.markdownFile as string | null);
  flagAll(patterns, (p: DesignPattern) => p.docs.readme ?? p.docs.theory);
  flagAll(lldProjects, (l: LLDProject) => l.docs.problem);
  flagAll(hldConcepts, (c: HLDConcept) => c.docs.theory);
  flagAll(hldProjects, (h: HLDProject) => h.docs.problem);
  flagAll(genaiConcepts, (g: GenAIConcept) => g.markdownFile);
  flagAll(genaiLLD, (g: GenAILLDProject) => g.docs.problem);
  flagAll(genaiHLD, (g: GenAIHLDProject) => g.docs.problem);
  flagAll(codingTopics, (c: CodingTopic) => (fileExists(c.markdownFile) ? c.markdownFile : null));
  flagAll(caseStudies, (c: CaseStudy) => (fileExists(c.markdownFile) ? c.markdownFile : null));
  _cachedDraftHrefs = draftHrefs;
  console.log(`[registry] draft pages (kept out of search): ${draftHrefs.size}`);

  const patternRank = (fsPath: string) => {
    const key = fsPath.split("/").slice(-2).join("/");
    const rank = PATTERN_ORDER.indexOf(key);
    if (rank < 0) throw new Error(`prereq-order: pattern "${key}" is not in PATTERN_ORDER`);
    return rank;
  };
  const folderOf = (item: { fsPath: string }) => item.fsPath.split("/").pop() as string;
  const hldConceptRank = (concept: string) => {
    const rank = HLD_CONCEPT_ORDER.indexOf(concept);
    if (rank < 0) throw new Error(`prereq-order: HLD concept "${concept}" is not in HLD_CONCEPT_ORDER`);
    return rank;
  };

  const theoryRank = (key: string) => {
    const rank = THEORY_PAGE_ORDER.indexOf(key);
    if (rank < 0) throw new Error(`prereq-order: theory page "${key}" is not in THEORY_PAGE_ORDER`);
    return rank;
  };

  const codingRank = (topic: string) => {
    const rank = CODING_TOPIC_ORDER.indexOf(topic);
    if (rank < 0) throw new Error(`prereq-order: coding topic "${topic}" is not in CODING_TOPIC_ORDER`);
    return rank;
  };

  const lldRank = (project: string) => {
    const rank = LLD_PROJECT_ORDER.indexOf(project);
    if (rank < 0) throw new Error(`prereq-order: LLD project "${project}" is not in LLD_PROJECT_ORDER`);
    return rank;
  };

  const hldProjectRank = (project: string) => {
    const rank = HLD_PROJECT_ORDER.indexOf(project);
    if (rank < 0) throw new Error(`prereq-order: HLD project "${project}" is not in HLD_PROJECT_ORDER`);
    return rank;
  };

  const genaiHldRank = (project: string) => {
    const rank = GENAI_HLD_ORDER.indexOf(project);
    if (rank < 0) throw new Error(`prereq-order: GenAI HLD project "${project}" is not in GENAI_HLD_ORDER`);
    return rank;
  };

  // Every list, sidebar and previous/next chain reads this order: easiest first.
  _cachedRegistry = {
    theory: orderByLevel(
      theory,
      (item) => item.topicArea,
      (item) => theoryRank(item.href.replace("/theory/", "")),
      true
    ),
    patterns: orderByLevel(
      patterns,
      (item) => item.patternCategory,
      (item) => patternRank(item.fsPath)
    ),
    lldProjects: orderByLevel(
      lldProjects,
      () => "",
      (item) => lldRank(folderOf(item))
    ),
    hldConcepts: orderByLevel(
      hldConcepts,
      () => "",
      (item) => hldConceptRank(folderOf(item)),
      true
    ),
    hldProjects: orderByLevel(
      hldProjects,
      () => "",
      (item) => hldProjectRank(folderOf(item))
    ),
    // Audit-supplied prerequisite order overrides the level order here (prereq-order.ts).
    genaiConcepts: orderExplicit(genaiConcepts, folderOf, GENAI_CONCEPT_ORDER),
    genaiLLD: orderByLevel(genaiLLD),
    genaiHLD: orderByLevel(genaiHLD, () => "", (item) => genaiHldRank(folderOf(item)), true),
    codingTopics: orderByLevel(
      codingTopics,
      () => "",
      (item) => codingRank(item.topic)
    ),
    caseStudies: orderExplicit(caseStudies, folderOf, CASE_STUDY_ORDER),
  };

  return _cachedRegistry;
}

/** Memoized learning metadata keyed by repo-relative markdown path */
let _cachedLearningMetadata: Record<string, LearningMetadata> | null = null;

/**
 * Learning metadata for every content page that carries the optional
 * frontmatter (resources/LEARNING-METADATA.md). Pages without frontmatter
 * are absent from the map, so today's behavior is the default.
 */
export function getLearningMetadataByPath(): Record<string, LearningMetadata> {
  if (_cachedLearningMetadata) return _cachedLearningMetadata;

  const registry = buildRegistry();
  const collected: Record<string, LearningMetadata> = {};
  const collect = (path: string | null) => {
    if (!path || collected[path] !== undefined) return;
    const raw = loadFile(path);
    if (raw === null) return;
    const meta = parseLearningFrontmatter(raw);
    if (meta) collected[path] = meta;
  };

  for (const t of registry.theory) collect(t.markdownFile);
  for (const p of registry.patterns) {
    collect(p.docs.readme);
    collect(p.docs.theory);
  }
  for (const l of registry.lldProjects) {
    collect(l.docs.problem);
    collect(l.docs.design);
  }
  for (const c of registry.hldConcepts) {
    collect(c.docs.theory);
    collect(c.docs.interviewQA);
  }
  for (const h of registry.hldProjects) {
    collect(h.docs.problem);
    collect(h.docs.design);
  }
  for (const g of registry.genaiConcepts) collect(g.markdownFile);
  for (const g of registry.genaiLLD) {
    collect(g.docs.problem);
    collect(g.docs.design);
  }
  for (const g of registry.genaiHLD) {
    collect(g.docs.problem);
    collect(g.docs.design);
  }
  for (const c of registry.codingTopics) {
    collect(c.markdownFile);
    for (const p of listCodingPackPages(c)) collect(p.markdownFile);
  }
  for (const s of registry.caseStudies) collect(s.markdownFile);

  _cachedLearningMetadata = collected;
  return collected;
}

/** Learning metadata for one page, or null when it has none */
export function getLearningMetadataForPath(
  markdownFile: string
): LearningMetadata | null {
  return getLearningMetadataByPath()[markdownFile] ?? null;
}

export interface ProblemBankTopic {
  slug: string;
  title: string;
  href: string;
  count: number;
}

export interface ProblemBankProblem {
  id: string;
  topic: string;
  topicTitle: string;
  slug: string;
  title: string;
  href: string;
  markdownFile: string;
  fsPath: string;
  difficulty: Difficulty;
  hasCodeBundle: boolean;
}

const PROBLEM_BANK_ROOT = "05-coding-problems/problem-bank";

function slugifyProblemBankTopic(raw: string): string {
  const slug = raw
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-|-$/g, "");
  return slug || "general";
}

function mapProblemDifficulty(raw: unknown): Difficulty {
  if (raw === "easy") return "beginner";
  if (raw === "hard") return "advanced";
  return "intermediate";
}

let _cachedProblemBankProblems: ProblemBankProblem[] | null = null;

/** List all canonical problem-bank Markdown pages, each assigned to one topic. */
export function listProblemBankProblems(): ProblemBankProblem[] {
  if (_cachedProblemBankProblems) return _cachedProblemBankProblems;

  const problems: ProblemBankProblem[] = [];

  const planFile = `${PROBLEM_BANK_ROOT}/IMPLEMENTATION-PLAN.md`;
  if (fileExists(planFile) && !isBlockedBySourceProvenance(planFile)) {
    problems.push({
      id: "coding-practice-overview-implementation-plan",
      topic: "overview",
      topicTitle: "Overview",
      slug: "implementation-plan",
      title: "Coding Problem Bank Implementation Plan",
      href: "/coding/practice/overview/implementation-plan",
      markdownFile: planFile,
      fsPath: PROBLEM_BANK_ROOT,
      difficulty: "beginner",
      hasCodeBundle: false,
    });
  }

  for (const dir of listDirs(PROBLEM_BANK_ROOT)) {
    const base = `${PROBLEM_BANK_ROOT}/${dir}`;
    const markdownFile = `${base}/README.md`;
    if (!fileExists(markdownFile) || isBlockedBySourceProvenance(markdownFile)) {
      continue;
    }

    let title = slugToTitle(dir);
    let difficulty: Difficulty = "intermediate";
    let topic = "general";

    const metaPath = path.join(REPO_ROOT, base, "problem.json");
    if (fs.existsSync(metaPath)) {
      try {
        const meta = JSON.parse(fs.readFileSync(metaPath, "utf-8")) as {
          title?: unknown;
          difficulty?: unknown;
          patterns?: unknown;
        };
        if (typeof meta.title === "string" && meta.title.trim()) {
          title = meta.title.trim();
        }
        difficulty = mapProblemDifficulty(meta.difficulty);
        if (Array.isArray(meta.patterns) && typeof meta.patterns[0] === "string") {
          topic = slugifyProblemBankTopic(meta.patterns[0]);
        }
      } catch {
        // Fall back to slug-derived metadata if problem.json cannot be parsed.
      }
    }

    problems.push({
      id: `coding-practice-${dir}`,
      topic,
      topicTitle: slugToTitle(topic),
      slug: dir,
      title,
      href: `/coding/practice/${topic}/${dir}`,
      markdownFile,
      fsPath: base,
      difficulty,
      hasCodeBundle: true,
    });
  }

  problems.sort((a, b) => a.topic.localeCompare(b.topic) || a.slug.localeCompare(b.slug));
  _cachedProblemBankProblems = problems;
  return problems;
}

/** List all problem-bank topics with their problem counts. */
export function listProblemBankTopics(): ProblemBankTopic[] {
  const counts = new Map<string, { title: string; count: number }>();
  for (const problem of listProblemBankProblems()) {
    const existing = counts.get(problem.topic);
    if (existing) {
      existing.count += 1;
    } else {
      counts.set(problem.topic, { title: problem.topicTitle, count: 1 });
    }
  }

  return Array.from(counts.entries())
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([slug, info]) => ({
      slug,
      title: info.title,
      href: `/coding/practice/${slug}`,
      count: info.count,
    }));
}

/** List all problem-bank pages belonging to one topic in canonical order. */
export function listProblemBankProblemsByTopic(
  topicSlug: string
): ProblemBankProblem[] {
  return listProblemBankProblems().filter((problem) => problem.topic === topicSlug);
}
