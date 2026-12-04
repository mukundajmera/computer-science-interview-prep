"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  useCallback,
  useEffect,
  useId,
  useRef,
  useState,
  type KeyboardEvent as ReactKeyboardEvent,
} from "react";
import { createPortal } from "react-dom";
import type { SearchEntry } from "@/content/search-index";
import { PORTAL_SECTIONS } from "@/lib/sections";
import { slugToTitle } from "@/lib/utils";
import {
  getSearchKeyAction,
  moveActiveResultIndex,
} from "@/components/layout/search-keys";
import {
  DEFAULT_GITHUB_PAGES_BASE_PATH,
  normalizeBasePath,
} from "../../../site-config.mjs";

interface SearchBoxProps {
  entries?: SearchEntry[];
}

interface SearchResultItem {
  href: string;
  title: string;
  excerpt: string;
  section?: string;
}

interface PagefindResultData {
  url: string;
  excerpt?: string;
  meta?: {
    title?: string;
  };
}

interface PagefindResult {
  id: string;
  score: number;
  data: () => Promise<PagefindResultData>;
}

interface PagefindSearchResponse {
  results: PagefindResult[];
}

interface PagefindModule {
  init?: () => Promise<void>;
  search: (query: string) => Promise<PagefindSearchResponse>;
}

type SearchBackend = "idle" | "loading" | "pagefind" | "fallback";

const EMPTY_ENTRIES: SearchEntry[] = [];
const MAX_RESULTS = 10;

function resolveBasePath(): string {
  if (typeof document === "undefined") return "";
  const attr = document.documentElement.getAttribute("data-base-path");
  if (attr !== null) return normalizeBasePath(attr);

  const nextScript = document.querySelector<HTMLScriptElement>(
    'script[src*="/_next/"]'
  );
  if (nextScript) {
    const match = nextScript.getAttribute("src")?.match(/^(.*)\/_next\//);
    if (match) return normalizeBasePath(match[1]);
  }

  return "";
}

function stripKnownBasePath(pathname: string, basePath: string): string {
  let clean = pathname;
  for (const prefix of [basePath, DEFAULT_GITHUB_PAGES_BASE_PATH]) {
    if (!prefix) continue;
    if (clean === prefix) {
      clean = "/";
      break;
    }
    if (clean.startsWith(`${prefix}/`)) {
      clean = clean.slice(prefix.length) || "/";
      break;
    }
  }
  clean = clean.replace(/\/index\.html$/i, "/");
  if (clean.length > 1 && clean.endsWith("/")) {
    clean = clean.slice(0, -1);
  }
  return clean.startsWith("/") ? clean : `/${clean}`;
}

function normalizeResultHref(rawUrl: string, basePath: string): string {
  let pathname = rawUrl;
  try {
    pathname = new URL(rawUrl, "https://portal.local").pathname;
  } catch {
    pathname = rawUrl;
  }

  let clean = pathname;
  if (basePath && (clean === basePath || clean.startsWith(`${basePath}/`))) {
    clean = clean.slice(basePath.length) || "/";
  }
  clean = clean.replace(/\/index\.html$/i, "/");
  if (clean.length > 1 && clean.endsWith("/")) {
    clean = clean.slice(0, -1);
  }
  return clean.startsWith("/") ? clean : `/${clean}`;
}

function titleFromHref(href: string): string {
  const matchedSection = PORTAL_SECTIONS.find(
    (section) => section.href === href
  );
  if (matchedSection) return matchedSection.label;
  const segments = href.split("/").filter(Boolean);
  const lastSegment = segments[segments.length - 1];
  return lastSegment ? slugToTitle(lastSegment) : "Home";
}

function sectionEntriesFallback(): SearchEntry[] {
  return PORTAL_SECTIONS.map((section) => ({
    href: section.href,
    title: section.label,
    section: section.label,
    description: section.description,
    searchText: [section.label, section.description, section.href]
      .join(" ")
      .toLowerCase(),
  }));
}

function parseSitemapToEntries(xml: string, basePath: string): SearchEntry[] {
  const matches = Array.from(xml.matchAll(/<loc>\s*([^<\s]+)\s*<\/loc>/gi));
  const seen = new Set<string>();
  const entries: SearchEntry[] = [];

  for (const match of matches) {
    const loc = match[1];
    let pathname = loc;
    try {
      pathname = new URL(loc).pathname;
    } catch {
      continue;
    }

    const href = stripKnownBasePath(pathname, basePath);
    if (href === "/" || href.startsWith("/reveal/") || seen.has(href)) {
      continue;
    }
    seen.add(href);

    const matchedSection = PORTAL_SECTIONS.find(
      (section) =>
        href === section.href || href.startsWith(`${section.href}/`)
    );
    const segments = href.split("/").filter(Boolean);
    const sectionName =
      matchedSection?.label ?? (segments[0] ? slugToTitle(segments[0]) : "Portal");
    const title = titleFromHref(href);
    const description =
      matchedSection && href === matchedSection.href
        ? matchedSection.description
        : "";

    entries.push({
      href,
      title,
      section: sectionName,
      description,
      searchText: [title, sectionName, description, href]
        .join(" ")
        .toLowerCase(),
    });
  }

  return entries.length > 0 ? entries : sectionEntriesFallback();
}

function decodeBasicEntities(value: string): string {
  return value.replace(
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
  );
}

function stripNonMarkTags(html: string): string {
  return html.replace(/<(?!\/?mark\b)[^>]*>/gi, "");
}

function ExcerptText({ excerpt }: { excerpt: string }) {
  const sanitized = stripNonMarkTags(excerpt);
  const parts = sanitized.split(/(<mark\b[^>]*>[\s\S]*?<\/mark>)/gi);

  return (
    <>
      {parts.map((part, index) => {
        const markMatch = part.match(/^<mark\b[^>]*>([\s\S]*?)<\/mark>$/i);
        if (markMatch) {
          return (
            <mark
              key={index}
              className="rounded bg-accent/20 px-0.5 text-foreground"
            >
              {decodeBasicEntities(markMatch[1])}
            </mark>
          );
        }
        return (
          <span key={index}>{decodeBasicEntities(part)}</span>
        );
      })}
    </>
  );
}

export function SearchBox({ entries = EMPTY_ENTRIES }: SearchBoxProps) {
  const [isOpen, setIsOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [results, setResults] = useState<SearchResultItem[]>([]);
  const [activeIndex, setActiveIndex] = useState(-1);
  const [isSearching, setIsSearching] = useState(false);
  const [backend, setBackend] = useState<SearchBackend>("idle");

  const pathname = usePathname();
  const router = useRouter();

  const dialogTitleId = useId();
  const inputId = useId();
  const listId = useId();
  const statusId = useId();

  const dialogRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLInputElement>(null);
  const previousFocusRef = useRef<HTMLElement | null>(null);
  const pagefindRef = useRef<PagefindModule | null>(null);
  const backendRef = useRef<SearchBackend>("idle");
  const fallbackEntriesRef = useRef<SearchEntry[] | null>(
    entries.length > 0 ? entries : null
  );
  const backendPromiseRef = useRef<Promise<SearchBackend> | null>(null);
  const searchSeqRef = useRef(0);

  const closeDialog = useCallback(() => {
    setIsOpen(false);
    setActiveIndex(-1);
    const previous = previousFocusRef.current;
    previousFocusRef.current = null;
    if (previous && typeof previous.focus === "function") {
      requestAnimationFrame(() => previous.focus());
    }
  }, []);

  const openDialog = useCallback(() => {
    if (typeof document !== "undefined") {
      previousFocusRef.current =
        document.activeElement instanceof HTMLElement
          ? document.activeElement
          : null;
    }
    setIsOpen(true);
  }, []);

  const navigateTo = useCallback(
    (href: string) => {
      closeDialog();
      setQuery("");
      router.push(href);
    },
    [closeDialog, router]
  );

  const ensureSearchBackend = useCallback(async (): Promise<SearchBackend> => {
    if (pagefindRef.current) return "pagefind";
    if (backendRef.current === "fallback" && fallbackEntriesRef.current) {
      return "fallback";
    }
    if (backendPromiseRef.current) return backendPromiseRef.current;

    backendRef.current = "loading";
    setBackend("loading");
    const promise = (async (): Promise<SearchBackend> => {
      const basePath = resolveBasePath();
      const url = `${basePath}/pagefind/pagefind.js`;

      try {
        const mod = (await import(
          /* webpackIgnore: true */ url
        )) as PagefindModule;
        if (!mod || typeof mod.search !== "function") {
          throw new Error("Pagefind module missing search()");
        }
        if (typeof mod.init === "function") {
          await mod.init();
        }
        pagefindRef.current = mod;
        backendRef.current = "pagefind";
        setBackend("pagefind");
        return "pagefind";
      } catch {
        if (!fallbackEntriesRef.current) {
          if (entries.length > 0) {
            fallbackEntriesRef.current = entries;
          } else {
            try {
              const response = await fetch(`${basePath}/sitemap.xml`);
              if (response.ok) {
                const xml = await response.text();
                fallbackEntriesRef.current = parseSitemapToEntries(
                  xml,
                  basePath
                );
              } else {
                fallbackEntriesRef.current = sectionEntriesFallback();
              }
            } catch {
              fallbackEntriesRef.current = sectionEntriesFallback();
            }
          }
        }
        backendRef.current = "fallback";
        setBackend("fallback");
        return "fallback";
      } finally {
        backendPromiseRef.current = null;
      }
    })();

    backendPromiseRef.current = promise;
    return promise;
  }, [entries]);

  // Close when navigating to a new route
  useEffect(() => {
    setIsOpen(false);
    setActiveIndex(-1);
  }, [pathname]);

  // Global Ctrl+K / Cmd+K shortcut
  useEffect(() => {
    const handleGlobalKeyDown = (event: KeyboardEvent) => {
      if (getSearchKeyAction(event) === "toggle") {
        event.preventDefault();
        setIsOpen((prev) => {
          if (!prev) {
            previousFocusRef.current =
              document.activeElement instanceof HTMLElement
                ? document.activeElement
                : null;
            return true;
          }
          setActiveIndex(-1);
          const previous = previousFocusRef.current;
          previousFocusRef.current = null;
          if (previous && typeof previous.focus === "function") {
            requestAnimationFrame(() => previous.focus());
          }
          return false;
        });
      }
    };

    window.addEventListener("keydown", handleGlobalKeyDown);
    return () => window.removeEventListener("keydown", handleGlobalKeyDown);
  }, []);

  // Load search index lazily and focus the dialog input when opened
  useEffect(() => {
    if (!isOpen) return;
    void ensureSearchBackend();
    inputRef.current?.focus();
  }, [isOpen, ensureSearchBackend]);

  // Focus trap inside the open dialog
  useEffect(() => {
    if (!isOpen) return;

    const handleDocumentKeyDown = (event: KeyboardEvent) => {
      if (event.key !== "Tab" || !dialogRef.current) return;

      const focusables = Array.from(
        dialogRef.current.querySelectorAll<HTMLElement>(
          'a[href], button:not([disabled]), input:not([disabled]), [tabindex]:not([tabindex="-1"])'
        )
      );
      if (focusables.length === 0) return;

      const first = focusables[0];
      const last = focusables[focusables.length - 1];
      const active = document.activeElement;

      if (event.shiftKey) {
        if (active === first || !dialogRef.current.contains(active)) {
          event.preventDefault();
          last.focus();
        }
      } else if (active === last || !dialogRef.current.contains(active)) {
        event.preventDefault();
        first.focus();
      }
    };

    document.addEventListener("keydown", handleDocumentKeyDown);
    return () => document.removeEventListener("keydown", handleDocumentKeyDown);
  }, [isOpen]);

  // Execute search when query changes
  useEffect(() => {
    if (!isOpen) return;
    const trimmed = query.trim();
    const seq = ++searchSeqRef.current;

    if (trimmed.length < 2) {
      setResults([]);
      setActiveIndex(-1);
      setIsSearching(false);
      return;
    }

    let cancelled = false;
    setIsSearching(true);

    const runSearch = async () => {
      const mode = await ensureSearchBackend();
      if (cancelled || searchSeqRef.current !== seq) return;

      const basePath = resolveBasePath();

      if (mode === "pagefind" && pagefindRef.current) {
        try {
          const response = await pagefindRef.current.search(trimmed);
          const loaded = await Promise.all(
            response.results.slice(0, MAX_RESULTS).map((item) => item.data())
          );
          if (cancelled || searchSeqRef.current !== seq) return;

          const mapped: SearchResultItem[] = loaded.map((data) => {
            const href = normalizeResultHref(data.url, basePath);
            return {
              href,
              title: data.meta?.title?.trim() || titleFromHref(href),
              excerpt: data.excerpt ?? "",
            };
          });
          setResults(mapped);
          setActiveIndex(mapped.length > 0 ? 0 : -1);
          setIsSearching(false);
          return;
        } catch {
          // Fall through to title fallback if Pagefind search throws
        }
      }

      const normalized = trimmed.toLowerCase();
      const sourceEntries =
        fallbackEntriesRef.current ??
        (entries.length > 0 ? entries : sectionEntriesFallback());
      const mapped: SearchResultItem[] = sourceEntries
        .filter((entry) => entry.searchText.includes(normalized))
        .slice(0, MAX_RESULTS)
        .map((entry) => ({
          href: entry.href,
          title: entry.title,
          section: entry.section,
          excerpt: entry.description || entry.section,
        }));

      if (cancelled || searchSeqRef.current !== seq) return;
      setResults(mapped);
      setActiveIndex(mapped.length > 0 ? 0 : -1);
      setIsSearching(false);
    };

    void runSearch();

    return () => {
      cancelled = true;
    };
  }, [isOpen, query, ensureSearchBackend, entries]);

  // Keep keyboard-selected result scrolled into view
  useEffect(() => {
    if (!isOpen || activeIndex < 0) return;
    const activeOption = document.getElementById(
      `${listId}-option-${activeIndex}`
    );
    activeOption?.scrollIntoView({ block: "nearest" });
  }, [activeIndex, isOpen, listId]);

  const handleDialogKeyDown = (event: ReactKeyboardEvent<HTMLDivElement>) => {
    const action = getSearchKeyAction(event.nativeEvent);
    if (action === "close") {
      event.preventDefault();
      closeDialog();
      return;
    }
    if (action === "next") {
      event.preventDefault();
      setActiveIndex((prev) =>
        moveActiveResultIndex(prev, 1, results.length)
      );
      return;
    }
    if (action === "prev") {
      event.preventDefault();
      setActiveIndex((prev) =>
        moveActiveResultIndex(prev, -1, results.length)
      );
      return;
    }
    if (action === "select") {
      if (event.target instanceof HTMLAnchorElement) {
        return;
      }
      if (activeIndex >= 0 && activeIndex < results.length) {
        event.preventDefault();
        navigateTo(results[activeIndex].href);
      }
    }
  };

  const trimmedQuery = query.trim();
  const hasSearchQuery = trimmedQuery.length >= 2;
  const resultStatus = !hasSearchQuery
    ? "Enter at least two characters to search."
    : isSearching
      ? "Searching..."
      : results.length > 0
        ? `${results.length} results available.`
        : "No results found.";

  const activeOptionId =
    activeIndex >= 0 && results[activeIndex]
      ? `${listId}-option-${activeIndex}`
      : undefined;

  const dialog =
    isOpen && typeof document !== "undefined"
      ? createPortal(
          <div
            className="fixed inset-0 z-50 flex items-start justify-center bg-black/40 p-4 pt-16 sm:pt-24"
            onClick={(event) => {
              if (event.target === event.currentTarget) {
                closeDialog();
              }
            }}
          >
            <div
              ref={dialogRef}
              role="dialog"
              aria-modal="true"
              aria-labelledby={dialogTitleId}
              onKeyDown={handleDialogKeyDown}
              className="w-full max-w-xl overflow-hidden rounded-xl border border-border bg-background shadow-2xl"
            >
              <h2 id={dialogTitleId} className="sr-only">
                Search portal
              </h2>
              <div className="flex items-center gap-2 border-b border-border px-3 py-2">
                <label htmlFor={inputId} className="sr-only">
                  Search topics, quizzes, projects
                </label>
                <input
                  ref={inputRef}
                  id={inputId}
                  type="search"
                  value={query}
                  onChange={(event) => setQuery(event.target.value)}
                  placeholder="Search topics, concepts, projects..."
                  role="combobox"
                  aria-expanded={results.length > 0}
                  aria-controls={listId}
                  aria-autocomplete="list"
                  aria-activedescendant={activeOptionId}
                  aria-describedby={statusId}
                  className="h-11 min-w-0 flex-1 bg-transparent px-2 text-sm text-foreground outline-none placeholder:text-muted"
                />
                <button
                  type="button"
                  onClick={closeDialog}
                  aria-label="Close search"
                  className="inline-flex min-h-11 min-w-11 shrink-0 items-center justify-center rounded-lg px-2 text-xs font-medium text-muted hover:bg-surface hover:text-foreground"
                >
                  Esc
                </button>
              </div>

              <p id={statusId} className="sr-only" aria-live="polite">
                {resultStatus}
              </p>

              <div className="max-h-[60vh] overflow-y-auto">
                {!hasSearchQuery ? (
                  <p className="px-4 py-6 text-sm text-muted">
                    Type at least 2 characters to search across articles, patterns, and projects.
                  </p>
                ) : isSearching && results.length === 0 ? (
                  <p className="px-4 py-6 text-sm text-muted">Searching...</p>
                ) : results.length === 0 ? (
                  <p className="px-4 py-6 text-sm text-muted">
                    No results found for &ldquo;{trimmedQuery}&rdquo;.
                  </p>
                ) : (
                  <ul id={listId} role="listbox" className="divide-y divide-border">
                    {results.map((result, index) => {
                      const isActive = index === activeIndex;
                      return (
                        <li
                          key={result.href}
                          id={`${listId}-option-${index}`}
                          role="option"
                          aria-selected={isActive}
                        >
                          <Link
                            href={result.href}
                            onClick={() => {
                              closeDialog();
                              setQuery("");
                            }}
                            onMouseEnter={() => setActiveIndex(index)}
                            className={`block min-h-11 px-4 py-3 text-sm transition-colors ${
                              isActive
                                ? "bg-surface text-foreground"
                                : "hover:bg-surface"
                            }`}
                          >
                            <div className="flex items-baseline justify-between gap-2">
                              <span className="font-medium text-foreground">
                                {result.title}
                              </span>
                              {result.section ? (
                                <span className="shrink-0 text-xs text-muted">
                                  {result.section}
                                </span>
                              ) : null}
                            </div>
                            {result.excerpt ? (
                              <p className="mt-1 line-clamp-2 text-xs text-muted">
                                <ExcerptText excerpt={result.excerpt} />
                              </p>
                            ) : null}
                          </Link>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </div>

              <div className="flex items-center justify-between border-t border-border bg-surface/60 px-4 py-2 text-xs text-muted">
                <span>↑↓ navigate · Enter open · Esc close</span>
                {backend === "fallback" ? (
                  <span>Title search (dev fallback)</span>
                ) : null}
              </div>
            </div>
          </div>,
          document.body
        )
      : null;

  return (
    <div className="relative w-full max-w-xl" role="search">
      <button
        type="button"
        onClick={openDialog}
        aria-label="Search portal (Ctrl+K)"
        aria-haspopup="dialog"
        aria-expanded={isOpen}
        className="flex min-h-11 w-full items-center justify-between gap-2 rounded-lg border border-border bg-background px-3 text-sm text-muted transition hover:bg-surface hover:text-foreground"
      >
        <span className="truncate">Search topics, projects...</span>
        <kbd className="hidden shrink-0 rounded border border-border bg-surface px-1.5 py-0.5 text-xs font-medium text-muted sm:inline-block">
          Ctrl+K
        </kbd>
      </button>
      {dialog}
    </div>
  );
}
