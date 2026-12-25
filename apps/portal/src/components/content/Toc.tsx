"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import type { ArticleHeading, TocGroup } from "@/content/heading-anchors";

function HeadingLinks({
  items,
  activeId,
  indented,
}: {
  items: ArticleHeading[];
  activeId: string | null;
  indented: boolean;
}) {
  return (
    <ul className={indented ? "mt-1 space-y-1 border-l border-border pl-3" : "space-y-1"}>
      {items.map((item) => {
        const isActive = item.id === activeId;
        const classes = ["block", "text-muted", "hover:text-foreground"];
        if (isActive) {
          classes.push("font-medium", "text-foreground");
        }
        if (item.level >= 4) {
          classes.push("pl-3");
        }
        return (
          <li key={item.id}>
            <a
              href={`#${item.id}`}
              aria-current={isActive ? "location" : undefined}
              className={classes.join(" ")}
            >
              {item.text}
            </a>
          </li>
        );
      })}
    </ul>
  );
}

function TocList({
  groups,
  activeId,
  activeGroupId,
}: {
  groups: TocGroup[];
  activeId: string | null;
  activeGroupId: string | null;
}) {
  return (
    <ul className="mt-2 space-y-1.5 text-sm">
      {groups.map((group, index) => {
        if (!group.id) {
          return (
            <li key={`flat-${index}`}>
              <HeadingLinks items={group.items} activeId={activeId} indented={false} />
            </li>
          );
        }
        const isGroupActive = group.id === activeId;
        const isExpanded = group.id === activeGroupId && group.items.length > 0;
        return (
          <li key={group.id}>
            <a
              href={`#${group.id}`}
              aria-current={isGroupActive ? "location" : undefined}
              className={
                isGroupActive || group.id === activeGroupId
                  ? "block font-semibold text-foreground"
                  : "block font-medium text-muted hover:text-foreground"
              }
            >
              {group.text}
            </a>
            {isExpanded ? (
              <HeadingLinks items={group.items} activeId={activeId} indented />
            ) : null}
          </li>
        );
      })}
    </ul>
  );
}

/**
 * On-page contents for an article (SITE-03 / WG-016). Renders a collapsible
 * `<details>` block above the article below `lg`, and a sticky right-hand rail
 * at `lg` and above with only the active document group expanded.
 */
export function Toc({ groups }: { groups: TocGroup[] }) {
  const [activeId, setActiveId] = useState<string | null>(null);
  const asideRef = useRef<HTMLElement>(null);

  const allIds = useMemo(() => {
    const ids: string[] = [];
    for (const group of groups) {
      if (group.id) ids.push(group.id);
      for (const item of group.items) {
        ids.push(item.id);
      }
    }
    return ids;
  }, [groups]);

  const activeGroupId = useMemo(() => {
    if (!activeId) {
      return groups.find((group) => group.id !== "")?.id ?? null;
    }
    const match = groups.find(
      (group) =>
        group.id === activeId ||
        group.items.some((item) => item.id === activeId)
    );
    return match?.id ?? null;
  }, [activeId, groups]);

  useEffect(() => {
    if (typeof IntersectionObserver === "undefined") return;
    if (allIds.length === 0) return;

    const visible = new Set<string>();
    const targets: HTMLElement[] = [];
    allIds.forEach((id) => {
      const element = document.getElementById(id);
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
        activateHeading(allIds[allIds.length - 1]);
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
            ? allIds[allIds.length - 1]
            : allIds.find((id) => visible.has(id));
        if (current) activateHeading(current);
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
  }, [allIds]);

  if (allIds.length === 0) return null;

  return (
    <>
      <details className="mb-6 rounded-lg border border-border bg-surface lg:hidden">
        <summary className="cursor-pointer select-none px-4 py-2.5 text-sm font-semibold text-foreground">
          On this page
        </summary>
        <nav aria-label="On this page" className="border-t border-border px-4 py-3">
          <TocList groups={groups} activeId={activeId} activeGroupId={activeGroupId} />
        </nav>
      </details>

      <aside
        ref={asideRef}
        className="hidden lg:block lg:order-last lg:w-44 lg:shrink-0 lg:self-stretch xl:w-56"
      >
        <div className="sticky top-20 max-h-[calc(100vh-6rem)] overflow-y-auto border-l border-border pl-4">
          <nav aria-label="On this page">
            <p className="text-xs font-semibold uppercase tracking-wide text-muted">
              Contents
            </p>
            <TocList groups={groups} activeId={activeId} activeGroupId={activeGroupId} />
          </nav>
        </div>
      </aside>
    </>
  );
}
