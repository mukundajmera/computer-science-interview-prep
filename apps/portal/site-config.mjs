export const DEFAULT_GITHUB_PAGES_REPOSITORY = "computer-science-interview-prep";
export const DEFAULT_GITHUB_PAGES_BASE_PATH = `/${DEFAULT_GITHUB_PAGES_REPOSITORY}`;

export const DEFAULT_SITE_URL_ORIGIN = "https://mukundajmera.github.io";
export const DEFAULT_SITE_URL = `${DEFAULT_SITE_URL_ORIGIN}${DEFAULT_GITHUB_PAGES_BASE_PATH}`;

export const SITE_TITLE = "System Design Prep";
export const SITE_DESCRIPTION =
  "The ultimate system-design and GenAI system-design preparation portal";
export const MAX_DESCRIPTION_LENGTH = 160;

export function normalizeBasePath(value) {
  const normalized = (value ?? "").replace(/^\/+|\/+$/g, "");
  return normalized ? `/${normalized}` : "";
}

export function resolveGitHubPagesBasePath(env = process.env) {
  return normalizeBasePath(
    env.GITHUB_PAGES_BASE_PATH ?? DEFAULT_GITHUB_PAGES_REPOSITORY
  );
}

/**
 * The one public site URL every canonical link, sitemap entry and social tag
 * is built from. `SITE_URL` wins verbatim so a custom domain is a single
 * setting; with it unset the URL follows the GitHub Pages base path, because
 * `GITHUB_PAGES_BASE_PATH=""` publishes the same site at the domain root.
 */
export function resolveSiteUrl(env = process.env) {
  const configured = normalizeSiteUrl(env.SITE_URL);
  if (configured) return configured;

  const base = normalizeSiteUrl(DEFAULT_SITE_URL_ORIGIN);
  return `${base}${resolveGitHubPagesBasePath(env)}`;
}

function normalizeSiteUrl(value) {
  const trimmed = String(value ?? "").trim().replace(/\/+$/, "");
  if (!trimmed) return "";

  if (!/^[a-z][a-z0-9+.-]*:\/\/[^/]/i.test(trimmed)) {
    throw new Error(
      `Invalid SITE_URL: ${value} (expected an absolute http(s) URL, for example ${DEFAULT_SITE_URL})`
    );
  }

  return trimmed;
}

/** Page URL for a route href, matching the `trailingSlash: true` export. */
export function publicPageUrl(href, siteUrl = resolveSiteUrl()) {
  const base = normalizeSiteUrl(siteUrl);
  const path = String(href ?? "/").trim().replace(/^\/+|\/+$/g, "");
  return path ? `${base}/${path}/` : `${base}/`;
}

/** URL for an exported file such as `sitemap.xml`, which keeps no slash. */
export function publicFileUrl(file, siteUrl = resolveSiteUrl()) {
  const base = normalizeSiteUrl(siteUrl);
  const path = String(file ?? "").trim().replace(/^\/+|\/+$/g, "");
  return path ? `${base}/${path}` : `${base}/`;
}

/**
 * Metadata description for a page: the first sentence of the rendered
 * markdown, clipped on a word boundary at `MAX_DESCRIPTION_LENGTH`.
 */
export function buildMetaDescription(html) {
  const text = plainTextFromHtml(html);
  if (!text) return "";

  const stop = firstSentenceEnd(text);
  const sentence = stop > 0 ? text.slice(0, stop + 1) : text;
  return truncateDescription(sentence);
}

const NON_TERMINAL_WORDS = new Set(["vs", "etc", "e.g", "i.e", "approx", "eg", "ie", "dr", "mr", "mrs", "ms", "st", "no", "fig"]);

/**
 * Index of the punctuation that ends the first sentence. A period after an
 * abbreviation ("Lambda vs. Fargate") or after a bare number ("Theory 1. Intro")
 * does not end it.
 */
function firstSentenceEnd(text) {
  const pattern = /[.!?](?=\s|$)/g;
  let match;
  while ((match = pattern.exec(text)) !== null) {
    if (match[0] === ".") {
      const word = text.slice(0, match.index).split(/\s+/).pop().toLowerCase();
      if (NON_TERMINAL_WORDS.has(word) || /^\d+$/.test(word)) continue;
    }
    return match.index;
  }
  return -1;
}

function plainTextFromHtml(html) {
  return String(html ?? "")
    .replace(/<(pre|script|style)\b[\s\S]*?<\/\1>/gi, " ")
    .replace(/<[^>]*>/g, " ")
    .replace(
      /&(?:amp|lt|gt|quot|#39|nbsp);/g,
      (entity) =>
        ({
          "&amp;": "&",
          "&lt;": "<",
          "&gt;": ">",
          "&quot;": '"',
          "&#39;": "'",
          "&nbsp;": " ",
        })[entity] ?? " "
    )
    .replace(/\s+/g, " ")
    .trim();
}

function truncateDescription(value) {
  if (value.length <= MAX_DESCRIPTION_LENGTH) return value;

  const clipped = value.slice(0, MAX_DESCRIPTION_LENGTH - 1);
  const lastSpace = clipped.lastIndexOf(" ");
  return `${(lastSpace > 0 ? clipped.slice(0, lastSpace) : clipped).trimEnd()}…`;
}
