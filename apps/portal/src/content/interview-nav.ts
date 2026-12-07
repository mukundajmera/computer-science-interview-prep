import { neighborsOf } from "./neighbors";

export interface InterviewNavProblem {
  type: string;
  slug: string;
  title: string;
}

export interface InterviewNavLink {
  href: string;
  title: string;
}

/**
 * Previous and next session in the same track (same `type`), in the order the
 * problem list gives. A track that is split into several runs in the flat list
 * (HLD is) is still one chain here. The first and last session of a track have
 * no previous or no next, so a link never crosses into another track.
 */
export function interviewNav(
  problems: readonly InterviewNavProblem[],
  type: string,
  slug: string
): { prev: InterviewNavLink | null; next: InterviewNavLink | null } {
  const track = problems.filter((p) => p.type === type);
  const { prev, next } = neighborsOf(track, (p) => p.slug === slug);
  const link = (p: InterviewNavProblem): InterviewNavLink => ({
    href: `/interview/${p.type}/${p.slug}`,
    title: p.title,
  });
  return { prev: prev && link(prev), next: next && link(next) };
}
