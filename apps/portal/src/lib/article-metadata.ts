import { socialImages, socialImageUrl } from "@/lib/social-image";
import type { Metadata } from "next";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
import { buildRegistry, getDraftHrefs } from "@/content/registry";
import { isBlockedBySourceProvenance } from "@/content/source-provenance";
import {
  buildMetaDescription,
  publicPageUrl,
  SITE_DESCRIPTION,
  resolveSiteUrl,
  SITE_TITLE,
} from "../../site-config.mjs";

interface ArticleMetadataInput {
  /** Registry item title; becomes the page title and the social headline. */
  title: string;
  /** Registry item href, e.g. `/lld/parking-lot`, the page this describes. */
  href: string;
  /** First sentence of the article; omit it to inherit the site default. */
  description?: string;
  robots?: Metadata["robots"];
}

/**
 * Metadata for one article route.
 *
 * It has to be returned from a route's `generateMetadata` rather than rendered
 * as tags inside `ContentArticlePage`: the metadata API resolves the layout
 * tree into a single tag set, so these values replace the root layout's
 * defaults, while hand-rendered head tags are hoisted alongside them and
 * duplicate `description`, `og:title` and `og:url`.
 */
export function buildArticleMetadata({
  title,
  href,
  description,
  robots,
}: ArticleMetadataInput): Metadata {
  const summary = description || SITE_DESCRIPTION;
  // Same URL the sitemap emits for this route: both are built from the registry
  // href through `publicPageUrl`, so canonical and sitemap can't drift.
  const canonical = publicPageUrl(href, resolveSiteUrl());
  const registry = buildRegistry();
  const item = [
    ...registry.theory,
    ...registry.patterns,
    ...registry.lldProjects,
    ...registry.hldConcepts,
    ...registry.hldProjects,
    ...registry.genaiConcepts,
    ...registry.genaiLLD,
    ...registry.genaiHLD,
    ...registry.codingTopics,
    ...registry.caseStudies,
  ].find((candidate) => candidate.href === href);
  const noindex =
    href.startsWith("/reveal/") ||
    getDraftHrefs().has(href) ||
    item?.status === "coming-soon";

  return {
    title,
    description: summary,
    alternates: { canonical },
    openGraph: {
      type: "article",
      title,
      url: canonical,
      description: summary,
      images: socialImages(),
    },
    twitter: {
      card: "summary_large_image",
      title: `${title} | ${SITE_TITLE}`,
      description: summary,
      images: [socialImageUrl()],
    },
    ...(robots || noindex
      ? { robots: robots ?? { index: false, follow: true } }
      : {}),
  };
}

/**
 * Meta description for an article: the first sentence of its Markdown, run
 * through the same renderer as the page so code blocks and markup are dropped
 * before the sentence is cut. Sources the provenance ledger blocks, and files
 * that are missing, yield an empty string instead of throwing.
 */
export async function articleDescriptionFromMarkdown(
  markdownFile: string | null | undefined,
  currentRoute: string
): Promise<string> {
  if (!markdownFile || isBlockedBySourceProvenance(markdownFile)) return "";

  const raw = loadFile(markdownFile);
  if (!raw) return "";

  const { html } = await renderPortalMarkdown(raw, markdownFile, currentRoute);
  return buildMetaDescription(html);
}
