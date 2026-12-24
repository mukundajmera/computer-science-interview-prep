/**
 * Page titles and descriptions for routes that have no article Markdown of their own
 * (hubs, interview sessions, reveals, quizzes, flashcards, resources). Pure so a test can
 * pin them; the route files pass the result to `pageMetadata`.
 */

const INTERVIEW_TYPE_LABELS: Record<string, string> = {
  lld: "LLD",
  hld: "HLD",
  coding: "Coding",
  behavioral: "Behavioral",
  genai: "GenAI",
  "genai-hld": "GenAI HLD",
  "genai-lld": "GenAI LLD",
  "salary-negotiation": "Salary Negotiation",
};

export function interviewTypeLabel(type: string): string {
  return (
    INTERVIEW_TYPE_LABELS[type] ??
    type
      .split("-")
      .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
      .join(" ")
  );
}

export interface RouteMeta {
  title: string;
  description: string;
}

export function interviewSessionMeta(problemTitle: string, type: string): RouteMeta {
  const label = interviewTypeLabel(type);
  return {
    title: `${problemTitle} (${label}) Interview Practice`,
    description: `Time-boxed guided ${label} interview walkthrough for ${problemTitle}, with prompts, tips and a timer.`,
  };
}

export function solutionRevealMeta(problemTitle: string, type: string): RouteMeta {
  const label = interviewTypeLabel(type);
  return {
    title: `${problemTitle} (${label}) Solution`,
    description: `Reference solution for the ${problemTitle} ${label} interview problem. Attempt the problem first.`,
  };
}

export function quizMeta(quizTitle: string): RouteMeta {
  return {
    title: quizTitle,
    description: `Multiple-choice questions to test what you know: ${quizTitle}. Answers are hidden until you submit.`,
  };
}

export function quizAnswersMeta(quizTitle: string): RouteMeta {
  return {
    title: `${quizTitle} Answers`,
    description: `Answers and explanations for the ${quizTitle}. Attempt the quiz first.`,
  };
}

export function flashcardDeckMeta(deckTitle: string): RouteMeta {
  return {
    title: `${deckTitle} Flashcards`,
    description: `Spaced-repetition flashcards: ${deckTitle}.`,
  };
}

export function resourceDetailMeta(entryTitle: string, categoryLabel: string): RouteMeta {
  return {
    title: entryTitle,
    description: `${entryTitle}: ${categoryLabel.toLowerCase()} for system design interview preparation.`,
  };
}

export function resourceCategoryMeta(label: string, description: string): RouteMeta {
  return { title: label, description };
}

export function theoryAreaMeta(areaTitle: string): RouteMeta {
  return {
    title: `${areaTitle} Theory`,
    description: `Core ${areaTitle} fundamentals for system design interviews.`,
  };
}

export function patternCategoryMeta(categoryTitle: string): RouteMeta {
  return {
    title: `${categoryTitle} Design Patterns`,
    description: `${categoryTitle} design patterns with Java and Python implementations.`,
  };
}

/** Hub pages. Keys are route paths. */
export const HUB_META: Record<string, RouteMeta> = {
  "/lld": { title: "LLD Projects", description: "Low-level design projects with Java and Python code, class diagrams and interview answers." },
  "/hld": { title: "HLD Projects", description: "High-level system designs with requirements, architecture, trade-offs and follow-ups." },
  "/hld-concepts": { title: "HLD Concepts", description: "System design building blocks: caching, queues, sharding, consistency and more." },
  "/coding": { title: "Coding Patterns", description: "Algorithm pattern packs used in coding rounds that often accompany system design interviews." },
  "/case-studies": { title: "Case Studies", description: "Real company architecture deep dives." },
  "/genai": { title: "GenAI Systems", description: "Generative AI and LLM system design: concepts, components and full designs." },
  "/genai/concepts": { title: "GenAI Concepts", description: "Core concepts for generative AI and LLM systems." },
  "/genai/lld": { title: "GenAI LLD Projects", description: "Low-level designs for generative AI components, with Python code." },
  "/genai/hld": { title: "GenAI HLD Projects", description: "High-level designs for generative AI and LLM systems." },
  "/interview": { title: "Interview Mode", description: "Practice system design and behavioral interviews with a step-by-step guided walkthrough and a timer." },
  "/quizzes": { title: "Quizzes", description: "Quizzes on design patterns, LLD projects, HLD concepts and GenAI. Attempt each quiz before opening the answers." },
  "/resources": { title: "Resources", description: "Study plans, cheatsheets, interview tips and templates for focused practice." },
  "/theory": { title: "Theory", description: "Core CS fundamentals for system design." },
  "/patterns": { title: "Design Patterns", description: "GoF design patterns in Java and Python." },
  "/progress": { title: "Your Progress", description: "Track which lessons, quizzes and projects you have completed." },
};

/** Tracks whose article titles can repeat across tracks ("Api Gateway" is an LLD project, an HLD concept and a theory article). */
export const TRACK_LABELS = {
  lld: "LLD",
  hld: "HLD",
  hldConcept: "HLD Concept",
  theory: "Theory",
  coding: "Coding",
} as const;

export function trackTitle(title: string, track: keyof typeof TRACK_LABELS): string {
  return `${title} (${TRACK_LABELS[track]})`;
}
