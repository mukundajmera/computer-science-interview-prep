"use client";

import { useEffect, useRef, type ReactNode } from "react";
import {
  MERMAID_CODE_SELECTOR,
  MERMAID_CONTAINER_ATTR,
  MERMAID_FALLBACK_NOTICE,
  MERMAID_NOTICE_ATTR,
  MERMAID_SOURCE_ATTR,
  excludeFromJson,
  pickMermaidTheme,
  renderMermaidSource,
  type MermaidBlockRenderResult,
  type MermaidTheme,
} from "@/components/content/mermaid-utils";

interface DiagramItem {
  initialTarget: HTMLElement;
  source: string;
  container: HTMLDivElement | null;
}

let nextDiagramId = 0;

const DARK_FILL_TEXT_COLOR = ",color:#111827";
const STYLE_OR_CLASSDEF_LINE = /^\s*(?:style|classDef)\b/;
const FILL_PROPERTY = /(?:^|[\s,;])fill\s*:/i;
const COLOR_PROPERTY = /(?:^|[\s,;])color\s*:/i;

/**
 * Adds dark text (`color:#111827`) to `style`/`classDef` lines that specify
 * `fill:` without `color:` when rendering in dark mode, so pastel node fills
 * remain readable against the dark theme's default light text.
 */
export function prepareMermaidSource(
  source: string,
  theme: MermaidTheme
): string {
  if (theme !== "dark") return source;

  return source
    .split("\n")
    .map((line) => {
      if (
        !STYLE_OR_CLASSDEF_LINE.test(line) ||
        !FILL_PROPERTY.test(line) ||
        COLOR_PROPERTY.test(line)
      ) {
        return line;
      }
      return line.replace(/(\s*;?\s*)$/, `${DARK_FILL_TEXT_COLOR}$1`);
    })
    .join("\n");
}

function buildFallbackPre(source: string): HTMLPreElement {
  const pre = document.createElement("pre");
  const code = document.createElement("code");
  code.className = "language-mermaid";
  code.textContent = source;
  pre.appendChild(code);
  return pre;
}

function buildFallbackNotice(notice: string): HTMLParagraphElement {
  const paragraph = document.createElement("p");
  paragraph.setAttribute("role", "status");
  paragraph.setAttribute(MERMAID_NOTICE_ATTR, "true");
  paragraph.className = "mt-2 text-xs text-muted";
  paragraph.textContent = notice;
  return paragraph;
}

function cleanupOrphanMermaidNode(id: string) {
  document.getElementById(id)?.remove();
  document.getElementById(`d${id}`)?.remove();
}

function applyMermaidResult(
  item: DiagramItem,
  result: MermaidBlockRenderResult
) {
  const container = item.container ?? document.createElement("div");
  container.setAttribute(MERMAID_SOURCE_ATTR, item.source);

  if (!item.container) {
    item.container = container;
    item.initialTarget.replaceWith(container);
  }

  if (result.ok) {
    container.setAttribute(MERMAID_CONTAINER_ATTR, "rendered");
    container.className =
      "my-6 overflow-x-auto rounded-lg border border-border bg-surface p-4";
    container.innerHTML = result.svg;
    result.bindFunctions?.(container);
  } else {
    container.setAttribute(MERMAID_CONTAINER_ATTR, "error");
    container.className = "my-6";
    container.replaceChildren(
      buildFallbackPre(item.source),
      buildFallbackNotice(result.notice)
    );
  }
}

/**
 * Client enhancer for Markdown articles (SITE-05).
 *
 * Scans the rendered article for `<code class="language-mermaid">` elements after
 * mount and dynamic-imports `mermaid` only when at least one diagram exists, so
 * diagram-free pages never fetch the Mermaid bundle. Re-renders when the `dark`
 * class on `<html>` changes and falls back to the source block on any error.
 */
export function MermaidBlock({ children }: { children: ReactNode }) {
  const rootRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const root = rootRef.current;
    if (!root) return;

    const codeElements = Array.from(
      root.querySelectorAll<HTMLElement>(MERMAID_CODE_SELECTOR)
    ).filter((el) => !el.closest(`[${MERMAID_CONTAINER_ATTR}]`));

    if (codeElements.length === 0) return;

    const items: DiagramItem[] = codeElements.map((codeEl) => ({
      initialTarget: codeEl.closest("pre") ?? codeEl,
      source: codeEl.textContent ?? "",
      container: null,
    }));

    let cancelled = false;
    let currentTheme: MermaidTheme = pickMermaidTheme(
      document.documentElement.classList
    );
    let renderChain = Promise.resolve();

    const runRender = (theme: MermaidTheme) => {
      renderChain = renderChain.then(async () => {
        if (cancelled) return;

        try {
          const mermaidModule = await import("mermaid");
          if (cancelled) return;
          const mermaid = mermaidModule.default;
          excludeFromJson(document.documentElement);
          mermaid.initialize({
            startOnLoad: false,
            securityLevel: "strict",
            theme,
          });

          for (const item of items) {
            if (cancelled) return;
            const id = `mermaid-diagram-${++nextDiagramId}`;
            const result = await renderMermaidSource(
              mermaid,
              id,
              prepareMermaidSource(item.source, theme)
            );
            if (cancelled) return;

            if (!result.ok) {
              cleanupOrphanMermaidNode(id);
            }
            applyMermaidResult(item, result);
          }
        } catch (err) {
          if (cancelled) return;
          const message = err instanceof Error ? err.message : String(err);
          for (const item of items) {
            applyMermaidResult(item, {
              ok: false,
              source: item.source,
              notice: MERMAID_FALLBACK_NOTICE,
              error: message,
            });
          }
        }
      });
    };

    runRender(currentTheme);

    const observer = new MutationObserver(() => {
      if (cancelled) return;
      const nextTheme = pickMermaidTheme(document.documentElement.classList);
      if (nextTheme === currentTheme) return;
      currentTheme = nextTheme;
      runRender(nextTheme);
    });

    observer.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ["class"],
    });

    return () => {
      cancelled = true;
      observer.disconnect();
    };
  }, []);

  return <div ref={rootRef}>{children}</div>;
}
