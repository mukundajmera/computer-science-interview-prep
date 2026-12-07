import { neighborsOf } from "./neighbors";

export interface ResourceNavEntry {
  title: string;
  href: string;
  categorySlug: string;
}

export interface ResourceNavCategory {
  slug: string;
  label: string;
}

export interface ResourceNavLink {
  href: string;
  title: string;
}

type Nav = { prev: ResourceNavLink | null; next: ResourceNavLink | null };

/**
 * Previous and next resource inside the same category, in the order the
 * category page lists them. The first and last resource of a category have no
 * previous or no next; a link never crosses into another category. The
 * resource is found by its href.
 */
export function resourceNav(entries: readonly ResourceNavEntry[], href: string): Nav {
  const current = entries.find((e) => e.href === href);
  if (!current) return { prev: null, next: null };
  const category = entries.filter((e) => e.categorySlug === current.categorySlug);
  const { prev, next } = neighborsOf(category, (e) => e.href === href);
  const link = (e: ResourceNavEntry): ResourceNavLink => ({ href: e.href, title: e.title });
  return { prev: prev && link(prev), next: next && link(next) };
}

/** Previous and next resource category, in the category order (the order of the resources page). */
export function categoryNav(categories: readonly ResourceNavCategory[], slug: string): Nav {
  const { prev, next } = neighborsOf(categories, (c) => c.slug === slug);
  const link = (c: ResourceNavCategory): ResourceNavLink => ({ href: `/resources/${c.slug}`, title: c.label });
  return { prev: prev && link(prev), next: next && link(next) };
}
