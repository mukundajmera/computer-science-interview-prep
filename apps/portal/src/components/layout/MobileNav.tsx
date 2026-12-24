"use client";
import { useState, useEffect, useRef, useCallback } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { createPortal } from "react-dom";
import { SectionNav } from "./SectionNav";
import type { PortalSectionSummary } from "@/content/section-summaries";

export function MobileNav({ sections }: { sections: PortalSectionSummary[] }) {
  const [isOpen, setIsOpen] = useState(false);
  const pathname = usePathname();
  const drawerRef = useRef<HTMLDivElement>(null);
  const toggleRef = useRef<HTMLButtonElement>(null);

  const closeDrawer = useCallback(() => {
    setIsOpen(false);
    toggleRef.current?.focus();
  }, []);

  useEffect(() => {
    setIsOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!isOpen) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [isOpen]);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape" && isOpen) closeDrawer();
      if (e.key === "Tab" && isOpen && drawerRef.current) {
        const focusableElements = drawerRef.current.querySelectorAll(
          'a[href], button, textarea, input[type="text"], input[type="radio"], input[type="checkbox"], select'
        );
        const firstElement = focusableElements[0] as HTMLElement;
        const lastElement = focusableElements[focusableElements.length - 1] as HTMLElement;

        if (e.shiftKey) {
          if (document.activeElement === firstElement) {
            lastElement.focus();
            e.preventDefault();
          }
        } else {
          if (document.activeElement === lastElement) {
            firstElement.focus();
            e.preventDefault();
          }
        }
      }
    };
    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [isOpen, closeDrawer]);

  useEffect(() => {
    if (isOpen && drawerRef.current) {
      const focusableElements = drawerRef.current.querySelectorAll(
        'a[href], button, textarea, input[type="text"], input[type="radio"], input[type="checkbox"], select'
      );
      if (focusableElements.length > 0) {
        (focusableElements[0] as HTMLElement).focus();
      }
    }
  }, [isOpen]);

  return (
    <>
      <button
        type="button"
        ref={toggleRef}
        aria-expanded={isOpen}
        aria-controls="mobile-drawer"
        aria-label="Toggle navigation"
        className="md:hidden inline-flex min-h-11 min-w-11 items-center justify-center p-2 -ml-2 rounded-md hover:bg-surface"
        onClick={() => setIsOpen(!isOpen)}
      >
        <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor">
          {isOpen ? (
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
          ) : (
            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 6h16M4 12h16M4 18h16" />
          )}
        </svg>
      </button>

      {isOpen && createPortal(
        <div className="fixed inset-0 z-40 md:hidden">
          <div className="fixed inset-0 bg-black/20" aria-hidden="true" onClick={closeDrawer} />
          <div
            id="mobile-drawer"
            ref={drawerRef}
            role="dialog"
            aria-modal="true"
            aria-label="Site menu"
            className="fixed inset-y-0 left-0 z-40 w-64 max-w-[85vw] bg-background border-r border-border shadow-xl overflow-y-auto"
          >
            <div className="p-4 border-b border-border flex justify-between items-center">
              <span className="font-bold">Menu</span>
              <button
                type="button"
                onClick={closeDrawer}
                aria-label="Close navigation"
                className="inline-flex min-h-11 min-w-11 items-center justify-center p-2 -mr-2 rounded-md hover:bg-surface"
              >
                <svg className="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M6 18L18 6M6 6l12 12" />
                </svg>
              </button>
            </div>
            <div className="p-4 space-y-4">
              <SectionNav sections={sections} />
              <nav aria-label="Utility links" className="border-t border-border pt-4 flex flex-col gap-1">
                <Link
                  href="/progress"
                  className="flex min-h-11 items-center rounded-lg px-3 py-2 text-sm font-medium text-muted hover:bg-surface hover:text-foreground"
                >
                  Progress
                </Link>
                <Link
                  href="/flashcards"
                  className="flex min-h-11 items-center rounded-lg px-3 py-2 text-sm font-medium text-muted hover:bg-surface hover:text-foreground"
                >
                  Flashcards
                </Link>
                <Link
                  href="/resources"
                  className="flex min-h-11 items-center rounded-lg px-3 py-2 text-sm font-medium text-muted hover:bg-surface hover:text-foreground"
                >
                  Resources
                </Link>
              </nav>
            </div>
          </div>
        </div>,
        document.body
      )}
    </>
  );
}
