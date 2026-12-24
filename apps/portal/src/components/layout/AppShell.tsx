import Link from "next/link";
import { Breadcrumb } from "@/components/layout/Breadcrumb";
import { SearchBox } from "@/components/layout/SearchBox";
import { SectionNav } from "@/components/layout/SectionNav";
import { ProgressBadge } from "@/components/progress/ProgressBadge";
import { ThemeToggle } from "@/components/layout/ThemeToggle";
import { MobileNav } from "@/components/layout/MobileNav";
import type { PortalSectionSummary } from "@/content/section-summaries";
import type { SearchEntry } from "@/content/search-index";

export function AppShell({
  children,
  searchEntries,
  sections,
  routeHrefs,
  totalItems,
}: {
  children: React.ReactNode;
  searchEntries: SearchEntry[];
  sections: PortalSectionSummary[];
  routeHrefs: string[];
  totalItems: number;
}) {
  return (
    <>
      <header className="sticky top-0 z-30 border-b border-border bg-background/95 backdrop-blur">
        <div className="mx-auto flex min-h-14 max-w-screen-2xl flex-wrap items-center gap-1.5 px-3 py-2 sm:gap-3 sm:px-4">
          <MobileNav sections={sections} />
          <Link
            href="/"
            aria-label="System Design Prep home"
            className="flex min-h-11 min-w-11 shrink-0 items-center justify-center gap-2 font-bold"
          >
            🎯 <span className="hidden sm:inline">System Design Prep</span>
          </Link>
          <div className="min-w-0 flex-1 flex flex-wrap justify-end gap-1 sm:gap-3 items-center">
            <Link href="/progress" className="hidden md:inline-flex min-h-11 items-center px-2 text-sm font-medium text-muted hover:text-foreground">Progress</Link>
            <Link href="/flashcards" className="hidden md:inline-flex min-h-11 items-center px-2 text-sm font-medium text-muted hover:text-foreground">Flashcards</Link>
            <Link href="/resources" className="hidden md:inline-flex min-h-11 items-center px-2 text-sm font-medium text-muted hover:text-foreground">Resources</Link>
            <ThemeToggle />
            <div className="shrink-0 [&>span]:px-2 [&>span]:py-0.5 sm:[&>span]:px-3 sm:[&>span]:py-1">
              <ProgressBadge totalItems={totalItems} />
            </div>
            <div className="min-w-11 flex-1 max-w-xs sm:ml-1">
              <SearchBox entries={searchEntries} />
            </div>
          </div>
        </div>
      </header>

      <div className="mx-auto flex max-w-screen-2xl">
        <aside className="sticky top-[61px] hidden h-[calc(100vh-61px)] w-56 shrink-0 overflow-y-auto border-r border-border p-4 md:block">
          <SectionNav sections={sections} />
        </aside>

        <main id="main-content" tabIndex={-1} className="min-w-0 flex-1 focus:outline-none overflow-x-clip px-4 sm:px-6 py-4">
          <Breadcrumb routeHrefs={routeHrefs} />
          <div className="mt-4 prose-table:block prose-table:overflow-x-auto sm:prose-pre:max-w-none prose-pre:max-w-[calc(100vw-2rem)]">
            {children}
          </div>
          <footer className="mt-10 flex flex-wrap gap-x-5 gap-y-1 border-t border-border pt-3 text-sm text-muted">
            <a
              href="https://github.com/mukundajmera/computer-science-interview-prep/blob/main/LICENSE"
              className="inline-flex min-h-11 items-center hover:text-foreground"
            >
              MIT License
            </a>
            <a
              href="https://github.com/mukundajmera/computer-science-interview-prep"
              className="inline-flex min-h-11 items-center hover:text-foreground"
            >
              Source
            </a>
            <a
              href="https://github.com/mukundajmera/computer-science-interview-prep/issues"
              className="inline-flex min-h-11 items-center hover:text-foreground"
            >
              Report a problem
            </a>
            <Link
              href="/progress"
              className="inline-flex min-h-11 items-center hover:text-foreground"
            >
              Progress is saved only in this browser.
            </Link>
          </footer>
          <style>{`
            .prose pre { overflow-x: auto; }
            @media (max-width: 640px) {
              .flex.gap-2 { flex-wrap: wrap; }
            }
          `}</style>
        </main>
      </div>
    </>
  );
}
