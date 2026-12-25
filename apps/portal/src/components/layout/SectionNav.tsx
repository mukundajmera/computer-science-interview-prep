"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { isActiveSectionRoute } from "@/lib/navigation";
import type { PortalSectionSummary } from "@/content/section-summaries";

interface SectionNavProps {
  sections: PortalSectionSummary[];
}

const UTILITY_LINKS = [
  { href: "/progress", label: "Progress" },
  { href: "/flashcards", label: "Flashcards" },
  { href: "/resources", label: "Resources" },
] as const;

function getAriaCurrent(
  pathname: string,
  href: string,
  active: boolean
): "page" | "true" | undefined {
  if (pathname.replace(/\/+$/, "") === href) return "page";
  return active ? "true" : undefined;
}

export function UtilityNav() {
  const pathname = usePathname();

  return (
    <>
      {UTILITY_LINKS.map((link) => {
        const active = isActiveSectionRoute(pathname, link.href);
        return (
          <Link
            key={link.href}
            href={link.href}
            aria-current={getAriaCurrent(pathname, link.href, active)}
            className={`hidden md:inline-flex min-h-11 items-center rounded-lg px-2 text-sm font-medium transition-colors ${
              active
                ? "bg-blue-50 font-semibold text-blue-700 dark:bg-blue-950 dark:text-blue-200"
                : "text-muted hover:text-foreground"
            }`}
          >
            {link.label}
          </Link>
        );
      })}
    </>
  );
}

export function SectionNav({ sections }: SectionNavProps) {
  const pathname = usePathname();

  const sidebarSections = sections.filter(
    (s) => !["/progress", "/flashcards", "/resources"].includes(s.href)
  );

  return (
    <nav className="flex flex-col gap-1">
      {sidebarSections.map((section) => {
        const active = isActiveSectionRoute(pathname, section.href);
        return (
          <Link
            key={section.href}
            href={section.href}
            aria-current={getAriaCurrent(pathname, section.href, active)}
            className={`flex min-h-11 items-center gap-2 rounded-lg px-3 py-2 text-sm transition-colors ${
              active
                ? "bg-blue-50 font-semibold text-blue-700 dark:bg-blue-950 dark:text-blue-200"
                : "text-muted hover:bg-surface hover:text-foreground"
            }`}
          >
            <span>{section.emoji}</span>
            <span className="min-w-0 flex-1 truncate">{section.label}</span>
            {section.summary ? (
              <span className="shrink-0 text-xs text-muted">
                {section.summary}
              </span>
            ) : null}
          </Link>
        );
      })}
    </nav>
  );
}
