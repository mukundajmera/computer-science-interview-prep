import type { SiblingLink } from "@/components/content/SiblingNav";

export interface HubNav {
  prev: SiblingLink | null;
  next: SiblingLink | null;
  backHref: string;
  backLabel: string;
}

/**
 * Onboarding order: Home, Start Here, Learning Paths, Theory. Start Here and
 * Learning Paths are the two hub pages that sit in a fixed sequence, so each
 * gets a previous and a next link (CORE-01-F07, CORE-01-F16).
 */
export function onboardingNav(page: "start" | "learning-paths"): HubNav {
  if (page === "start") {
    return {
      prev: { href: "/", title: "Home" },
      next: { href: "/learning-paths", title: "Learning Paths" },
      backHref: "/",
      backLabel: "Back to home",
    };
  }
  return {
    prev: { href: "/start", title: "Start Here" },
    next: { href: "/theory", title: "Theory" },
    backHref: "/progress",
    backLabel: "Progress dashboard",
  };
}

/** The first lesson of an ordered hub list, or null for an empty list. */
export function firstLesson(items: readonly { href: string; title: string }[]): SiblingLink | null {
  const first = items[0];
  return first ? { href: first.href, title: first.title } : null;
}
