import Link from "next/link";

export interface SiblingLink {
  href: string;
  title: string;
}

interface Props {
  /** Singular noun used in the accessible labels, e.g. "quiz". */
  kind: string;
  prev: SiblingLink | null;
  next: SiblingLink | null;
  /** Always shown: the way back to the section index. */
  backHref: string;
  backLabel: string;
}

/**
 * Previous, back and next links for pages outside the registry sections
 * (quizzes, interview sessions, flashcard decks, reveal pages, resources).
 * PrevNext covers the registry sections; this covers the rest. The back link is
 * always present, so a first, last or only page is never a dead end.
 */
export function SiblingNav({ kind, prev, next, backHref, backLabel }: Props) {
  return (
    <nav
      data-pagefind-ignore=""
      aria-label={`${kind} navigation`}
      className="mt-12 flex flex-wrap items-stretch justify-between gap-3 border-t border-border pt-6"
    >
      {prev ? (
        <div className="min-w-0 flex-1 text-left">
          <Link
            href={prev.href}
            className="block rounded-md border border-border px-3 py-2 hover:border-accent"
            aria-label={`Previous ${kind}: ${prev.title}`}
          >
            <span className="block text-xs uppercase tracking-wide text-muted">Previous</span>
            <span className="mt-1 block text-sm font-medium text-foreground">{prev.title}</span>
          </Link>
        </div>
      ) : (
        <span className="min-w-0 flex-1" aria-hidden="true" />
      )}
      <div className="flex items-center">
        <Link href={backHref} className="text-sm text-accent hover:underline">
          {backLabel}
        </Link>
      </div>
      {next ? (
        <div className="min-w-0 flex-1 sm:text-right">
          <Link
            href={next.href}
            className="block rounded-md border border-border px-3 py-2 hover:border-accent"
            aria-label={`Next ${kind}: ${next.title}`}
          >
            <span className="block text-xs uppercase tracking-wide text-muted">Next</span>
            <span className="mt-1 block text-sm font-medium text-foreground">{next.title}</span>
          </Link>
        </div>
      ) : (
        <span className="min-w-0 flex-1" aria-hidden="true" />
      )}
    </nav>
  );
}
