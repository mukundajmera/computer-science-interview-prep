import type { Metadata } from "next";
import { buildArticleMetadata } from "@/lib/article-metadata";
import { HUB_META, type RouteMeta } from "@/lib/route-titles";

/** Metadata for a route without article Markdown: its own title, description and canonical URL. */
export function pageMetadata(
  href: string,
  meta: RouteMeta,
  robots?: Metadata["robots"]
): Metadata {
  return buildArticleMetadata({
    title: meta.title,
    href,
    description: meta.description,
    ...(robots ? { robots } : {}),
  });
}

export function hubMetadata(href: string): Metadata {
  const meta = HUB_META[href];
  if (!meta) throw new Error(`No hub metadata for ${href}`);
  return pageMetadata(href, meta);
}
