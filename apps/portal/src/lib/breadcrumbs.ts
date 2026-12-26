import { slugToTitle } from "@/lib/utils";

export interface Crumb {
  label: string;
  href: string;
  isCurrent: boolean;
  isRoute: boolean;
}

/**
 * Breadcrumb trail for a path. A crumb is a link when it is not the current
 * page and its href is a known route. Reveal pages have no landing routes of
 * their own (/reveal, /reveal/solution, /reveal/solution/<type>), so their
 * trail points at the pages the answer belongs to:
 *   /reveal/quiz-answer/<quiz>      -> Quizzes / <Quiz> / Answers
 *   /reveal/solution/<type>/<slug>  -> Interview Mode / <Slug> / Solution
 * The quiz and session crumbs link only when that route is known.
 */
export function buildCrumbs(pathname: string, routeHrefs: readonly string[]): Crumb[] {
  const known = new Set(["/", ...routeHrefs]);
  const segments = pathname.split("/").filter(Boolean);

  if (segments[0] === "reveal") {
    if (segments[1] === "quiz-answer" && segments.length === 3) {
      const quizHref = `/quizzes/${segments[2]}`;
      return [
        { label: "Quizzes", href: "/quizzes", isCurrent: false, isRoute: true },
        { label: slugToTitle(segments[2]), href: quizHref, isCurrent: false, isRoute: known.has(quizHref) },
        { label: "Answers", href: pathname, isCurrent: true, isRoute: false },
      ];
    }
    if (segments[1] === "solution" && segments.length === 4) {
      const sessionHref = `/interview/${segments[2]}/${segments[3]}`;
      return [
        { label: "Interview Mode", href: "/interview", isCurrent: false, isRoute: true },
        { label: slugToTitle(segments[3]), href: sessionHref, isCurrent: false, isRoute: known.has(sessionHref) },
        { label: "Solution", href: pathname, isCurrent: true, isRoute: false },
      ];
    }
  }

  if (segments[0] === "genai" && segments[1] === "concepts") {
    const conceptsHref = "/genai/concepts";
    const crumbs: Crumb[] = [
      { label: "GenAI", href: "/genai", isCurrent: false, isRoute: known.has("/genai") },
      { label: "Concepts", href: conceptsHref, isCurrent: segments.length === 2, isRoute: segments.length === 2 ? false : known.has(conceptsHref) },
    ];
    if (segments.length === 3) {
      crumbs.push({ label: slugToTitle(segments[2]), href: pathname, isCurrent: true, isRoute: known.has(pathname) });
    }
    return crumbs;
  }

  return segments.map((seg, i) => {
    const own = "/" + segments.slice(0, i + 1).join("/");
    const isCurrent = i === segments.length - 1;
    const href = own;
    return {
      label: slugToTitle(seg),
      href,
      isCurrent,
      isRoute: known.has(href),
    };
  });
}
