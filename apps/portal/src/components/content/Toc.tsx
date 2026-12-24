"use client";

import { useEffect, useRef, useState } from "react";
import type { ArticleHeading } from "@/content/heading-anchors";

/**
 * On-page contents for an article (SITE-03). Hidden below the `lg` breakpoint;
 * the article body keeps its anchor links there, so headings stay linkable on
 * small screens even without the rail.
 */
export function Toc({ items }: { items: ArticleHeading[] }) {
  const [activeId, setActiveId] = useState<string | null>(null);
  const asideRef = useRef<HTMLElement>(null);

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

    const activateHeading = (id: string) => {
      setActiveId(id);
      const activeLink = Array.from(
        asideRef.current?.querySelectorAll<HTMLAnchorElement>("a") ?? []
      ).find((link) => link.getAttribute("href") === `#${id}`);
      activeLink?.scrollIntoView({ block: "nearest" });
    };
    const activateLastHeadingAtBottom = () => {
      if (window.innerHeight + window.scrollY >= document.body.scrollHeight - 2) {
        activateHeading(items[items.length - 1].id);
      }
    };

    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            visible.add(entry.target.id);
          } else {
            visible.delete(entry.target.id);
          }
        });
        const current =
          window.innerHeight + window.scrollY >= document.body.scrollHeight - 2
            ? items[items.length - 1]
            : items.find((item) => visible.has(item.id));
        if (current) activateHeading(current.id);
      },
      // A heading counts as current once it sits in the top third of the
      // viewport, so the highlight moves before the heading leaves the screen.
      { rootMargin: "0px 0px -65% 0px", threshold: 0 }
    );
    targets.forEach((target) => observer.observe(target));
    window.addEventListener("scroll", activateLastHeadingAtBottom);
    window.addEventListener("resize", activateLastHeadingAtBottom);
    activateLastHeadingAtBottom();

    return () => {
      observer.disconnect();
      window.removeEventListener("scroll", activateLastHeadingAtBottom);
      window.removeEventListener("resize", activateLastHeadingAtBottom);
    };
  }, [items]);

  if (items.length === 0) return null;

  return (
    <aside
      ref={asideRef}
      className="hidden lg:block lg:w-44 lg:shrink-0 lg:self-stretch xl:w-56"
    >
      <div className="sticky top-20 max-h-[calc(100vh-6rem)] overflow-y-auto border-l border-border pl-4">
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
