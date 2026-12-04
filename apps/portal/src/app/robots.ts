import type { MetadataRoute } from "next";
import { publicFileUrl, resolveSiteUrl } from "../../site-config.mjs";

/**
 * Static export writes this metadata route to `out/robots.txt`. Every route in
 * the sitemap is crawlable, so nothing is blocked here.
 */
export default function robots(): MetadataRoute.Robots {
  const siteUrl = resolveSiteUrl();

  return {
    rules: [{ userAgent: "*", allow: "/" }],
    sitemap: publicFileUrl("sitemap.xml", siteUrl),
  };
}
