import type { Metadata } from "next";
import { loadFile } from "@/content/loader";
import { renderPortalMarkdown } from "@/content/portal-markdown";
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
}: ArticleMetadataInput): Metadata {
  const summary = description || SITE_DESCRIPTION;
  // Same URL the sitemap emits for this route: both are built from the registry
  // href through `publicPageUrl`, so canonical and sitemap can't drift.
  const canonical = publicPageUrl(href, resolveSiteUrl());

  return {
    title,
    description: summary,
    alternates: { canonical },
    openGraph: {
      type: "article",
      title,
      url: canonical,
      description: summary,
    },
    twitter: {
      title: `${title} | ${SITE_TITLE}`,
      description: summary,
    },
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
