"use client";

import { usePathname } from "next/navigation";
import Link from "next/link";
import { buildCrumbs } from "@/lib/breadcrumbs";

interface BreadcrumbProps {
  routeHrefs: string[];
}

export function Breadcrumb({ routeHrefs }: BreadcrumbProps) {
  const pathname = usePathname();
  if (pathname === "/") return null;

  const crumbs = buildCrumbs(pathname, routeHrefs);

  return (
    <nav
      aria-label="Breadcrumb"
      className="flex flex-wrap items-center gap-1 text-sm text-gray-500 dark:text-gray-400"
    >
      <Link href="/" className="inline-flex min-h-11 items-center px-1 hover:text-gray-700 dark:hover:text-gray-200">
        Home
      </Link>
      {crumbs.map((crumb) => (
        <span key={crumb.href} className="flex items-center gap-1">
          <span>/</span>
          {!crumb.isCurrent && crumb.isRoute ? (
            <Link href={crumb.href} className="inline-flex min-h-11 items-center px-1 hover:text-gray-700 dark:hover:text-gray-200">
              {crumb.label}
            </Link>
          ) : (
            <span aria-current={crumb.isCurrent ? "page" : undefined}>
              {crumb.label}
            </span>
          )}
        </span>
      ))}
    </nav>
  );
}
