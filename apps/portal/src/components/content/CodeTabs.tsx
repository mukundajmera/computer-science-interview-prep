"use client";

import { useState } from "react";
import type { CodeLanguage } from "@/content/code-files";

interface Props {
  languages: CodeLanguage[];
  /** Used to keep element ids unique when a page has more than one. */
  idPrefix?: string;
}

/**
 * Language tabs, then version/test tabs, then every file as a plain code block.
 * All panels are in the static HTML (inactive ones are `hidden`), so the code is
 * indexable and works with scripts off after the first paint.
 */
export function CodeTabs({ languages, idPrefix = "code" }: Props) {
  const [lang, setLang] = useState(languages[0]?.id ?? "");
  const [groupByLang, setGroupByLang] = useState<Record<string, string>>({});
  if (languages.length === 0) return null;

  return (
    <div>
      <div role="tablist" aria-label="Language" className="flex gap-2 border-b border-border">
        {languages.map((l) => (
          <button
            key={l.id}
            role="tab"
            type="button"
            id={`${idPrefix}-${l.id}-tab`}
            aria-selected={lang === l.id}
            aria-controls={`${idPrefix}-${l.id}-panel`}
            onClick={() => setLang(l.id)}
            className={`px-3 py-2 text-sm font-medium ${
              lang === l.id ? "border-b-2 border-accent text-accent" : "text-muted hover:text-foreground"
            }`}
          >
            {l.label}
          </button>
        ))}
      </div>
      {languages.map((l) => {
        const active = groupByLang[l.id] ?? l.groups[0].id;
        return (
          <div
            key={l.id}
            role="tabpanel"
            id={`${idPrefix}-${l.id}-panel`}
            aria-labelledby={`${idPrefix}-${l.id}-tab`}
            hidden={lang !== l.id}
            className="mt-3"
          >
            <div role="tablist" aria-label={`${l.label} versions`} className="flex flex-wrap gap-2">
              {l.groups.map((g) => (
                <button
                  key={g.id}
                  role="tab"
                  type="button"
                  id={`${idPrefix}-${l.id}-${g.id}-tab`}
                  aria-selected={active === g.id}
                  aria-controls={`${idPrefix}-${l.id}-${g.id}-panel`}
                  onClick={() => setGroupByLang((s) => ({ ...s, [l.id]: g.id }))}
                  className={`rounded-md border px-2 py-1 text-xs ${
                    active === g.id ? "border-accent text-accent" : "border-border text-muted"
                  }`}
                >
                  {g.label}
                </button>
              ))}
            </div>
            {l.groups.map((g) => (
              <div
                key={g.id}
                role="tabpanel"
                id={`${idPrefix}-${l.id}-${g.id}-panel`}
                aria-labelledby={`${idPrefix}-${l.id}-${g.id}-tab`}
                hidden={active !== g.id}
                className="mt-3 space-y-4"
              >
                {g.files.map((f) => (
                  <section key={f.name}>
                    <h4 className="font-mono text-sm text-muted">{f.name}</h4>
                    <pre className="mt-1 max-w-full overflow-x-auto rounded-md border border-border p-3 text-xs">
                      <code>{f.code}</code>
                    </pre>
                  </section>
                ))}
              </div>
            ))}
          </div>
        );
      })}
    </div>
  );
}
