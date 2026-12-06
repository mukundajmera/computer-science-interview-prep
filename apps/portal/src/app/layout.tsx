import type { Metadata } from "next";
import Script from "next/script";
import "katex/dist/katex.min.css";
import "./globals.css";
import { buildSectionSummaries } from "@/content/section-summaries";
import { buildSearchIndex } from "@/content/search-index";
import { buildRegistry } from "@/content/registry";
import { AppShell } from "@/components/layout/AppShell";
import {
  resolveGitHubPagesBasePath,
  resolveSiteUrl,
  SITE_DESCRIPTION,
  SITE_TITLE,
} from "../../site-config.mjs";

// Site-level defaults. Article pages override them with their own tags. No
// page URL is set here: a constant one would describe the home page on every
// route, so each page supplies its own absolute URL from the SITE_URL value.
const siteUrl = `${resolveSiteUrl()}/`;

export const metadata: Metadata = {
  metadataBase: new URL(siteUrl),
  title: SITE_TITLE,
  description: SITE_DESCRIPTION,
  applicationName: SITE_TITLE,
  openGraph: {
    type: "website",
    siteName: SITE_TITLE,
    locale: "en_US",
  },
  twitter: { card: "summary" },
  robots: { index: true, follow: true },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  const basePath =
    process.env.GITHUB_PAGES === "true" ? resolveGitHubPagesBasePath() : "";
  const sections = buildSectionSummaries();
  const routeHrefs = buildSearchIndex().map((entry) => entry.href);

  const registry = buildRegistry();
  const totalItems = [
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
  ].length;

  return (
    <html lang="en" data-base-path={basePath}>
      <body>
        <a
          href="#main-content"
          className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-4 focus:z-50 focus:rounded focus:bg-white focus:px-4 focus:py-2 focus:text-sm focus:font-medium focus:text-gray-900 focus:shadow-lg dark:focus:bg-gray-900 dark:focus:text-gray-100"
        >
          Skip to main content
        </a>
        {/* AppShell owns the <main> element; give it the skip-link target id */}
        <Script id="main-content-landmark" strategy="afterInteractive">
          {`document.querySelector("main")?.setAttribute("id", "main-content");`}
        </Script>
        {/* Set the theme class before first paint to avoid a theme flash */}
        <Script id="theme-init" strategy="beforeInteractive">
          {`(function(){try{var t=window.localStorage.getItem("sdp-theme");if(t==="dark"||(t!=="light"&&window.matchMedia("(prefers-color-scheme: dark)").matches)){document.documentElement.classList.add("dark");}}catch(e){}})()`}
        </Script>
        <AppShell
          searchEntries={[]}
          sections={sections}
          routeHrefs={routeHrefs}
          totalItems={totalItems}
        >
          {children}
        </AppShell>
      </body>
    </html>
  );
}
