import type { MetadataRoute } from "next";
import { getAllDecks } from "@/content/flashcards";
import { listInterviewProblems } from "@/content/interviews";
import { listQuizAnswerSlugs, listQuizSlugs } from "@/content/quizzes";
import { buildRegistry } from "@/content/registry";
import { createRouteManifest } from "@/content/route-manifest";
import {
  listResourceCategoryEntries,
  listResourceEntries,
} from "@/content/resources";
import { publicPageUrl, resolveSiteUrl } from "../../site-config.mjs";

/**
 * Static export writes this metadata route to `out/sitemap.xml` at build time;
 * `output: "export"` already forbids anything dynamic here.
 */
export default function sitemap(): MetadataRoute.Sitemap {
  const siteUrl = resolveSiteUrl();
  const manifest = createRouteManifest({
    registry: buildRegistry(),
    resourceEntries: [
      ...listResourceCategoryEntries(),
      ...listResourceEntries(),
    ],
    flashcardDecks: getAllDecks(),
    quizSlugs: listQuizSlugs(),
    quizAnswerSlugs: listQuizAnswerSlugs(),
    interviewProblems: listInterviewProblems(),
  });

  return manifest.routes.map((route) => ({
    url: publicPageUrl(route.href, siteUrl),
  }));
}
