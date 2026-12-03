"use client";

import { useEffect, useState } from "react";
import type { ArticleHeading } from "@/content/heading-anchors";

/**
 * On-page contents for an article (SITE-03). Hidden below the `lg` breakpoint;
 * the article body keeps its anchor links there, so headings stay linkable on
 * small screens even without the rail.
 */
export function Toc({ items }: { items: ArticleHeading[] }) {
  const [activeId, setActiveId] = useState<string | null>(null);

  useEffect(() => {
    if (typeof IntersectionObserver === "undefined") return;
    if (items.length === 0) return;

    const visible = new Set<string>();
    const targets: HTMLElement[] = [];
    items.forEach((item) => {
      const element = document.getElementById(item.id);
      if (element) targets.push(element);
    });
    if (targets.length === 0) return;

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            visible.add(entry.target.id);
          } else {
            visible.delete(entry.target.id);
          }
        });
        const current = items.find((item) => visible.has(item.id));
        if (current) setActiveId(current.id);
      },
      // A heading counts as current once it sits in the top third of the
      // viewport, so the highlight moves before the heading leaves the screen.
      { rootMargin: "0px 0px -65% 0px", threshold: 0 }
    );
    targets.forEach((target) => observer.observe(target));

    return () => observer.disconnect();
  }, [items]);

  if (items.length === 0) return null;

  return (
    <aside className="hidden lg:block lg:w-44 lg:shrink-0 lg:self-start xl:w-56">
      <div className="sticky top-16 max-h-[calc(100vh-5rem)] overflow-y-auto border-l border-border pl-4">
        <nav aria-label="On this page">
          <p className="text-xs font-semibold uppercase tracking-wide text-muted">
            Contents
          </p>
          <ul className="mt-2 space-y-1 text-sm">
            {items.map((item) => {
              const classes = ["block", "text-muted", "hover:text-foreground"];
              if (item.id === activeId) {
                classes.push("font-medium", "text-foreground");
              }
              if (item.level >= 3) {
                classes.push("pl-3");
              }
              return (
                <li key={item.id}>
                  <a
                    href={`#${item.id}`}
                    aria-current={item.id === activeId ? "location" : undefined}
                    className={classes.join(" ")}
                  >
                    {item.text}
                  </a>
                </li>
              );
            })}
          </ul>
        </nav>
      </div>
    </aside>
  );
}
