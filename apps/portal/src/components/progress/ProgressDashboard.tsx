"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useProgress } from "./use-progress";
import {
  progressExportFileName,
  serializeProgressExport,
} from "@/lib/progress-schema";
import { CATEGORY_TO_SECTION_LABEL, type PortalSection } from "@/lib/sections";
import { LEARNING_PATHS_DATA } from "@/components/learning-paths/LearningPathData";
import { readRecord } from "@/lib/safe-storage";
import { browserStorage, resetAll } from "./reset-storage";

interface Props {
  knownIds: string[];
  registryMap: Record<string, { id: string; title: string; category: string; href: string }>;
  sections: PortalSection[];
}

export function ProgressDashboard({ knownIds, registryMap, sections }: Props) {
  const { progress, completedCount, toggleComplete, removeLegacy, validateProgressFile, importProgress } = useProgress(knownIds);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [pathTicks, setPathTicks] = useState<Record<string, Record<string, boolean>>>({});

  useEffect(() => {
    const loadTicks = () => {
      const next: Record<string, Record<string, boolean>> = {};
      for (const path of LEARNING_PATHS_DATA) {
        next[path.id] = readRecord(
          `learning_path_progress_${path.id}`,
          (v): v is boolean => typeof v === "boolean"
        );
      }
      setPathTicks(next);
    };
    loadTicks();
    const handleStorage = (e: StorageEvent) => {
      if (e.key === null || e.key.startsWith("learning_path_progress_")) {
        loadTicks();
      }
    };
    window.addEventListener("storage", handleStorage);
    window.addEventListener("sdp-progress-changed", loadTicks);
    return () => {
      window.removeEventListener("storage", handleStorage);
      window.removeEventListener("sdp-progress-changed", loadTicks);
    };
  }, []);

  const idByHref = new Map<string, string>();
  Object.values(registryMap).forEach((item) => {
    idByHref.set(item.href, item.id);
  });

  const entries = Object.entries(progress.completed).sort(
    ([, a], [, b]) => new Date(b).getTime() - new Date(a).getTime()
  );
  const legacyEntries = Object.entries(progress.legacyCompleted).sort(
    ([, a], [, b]) => new Date(b).getTime() - new Date(a).getTime()
  );

  const totalKnown = knownIds.length;
  const overallPct = totalKnown > 0 ? Math.round((completedCount / totalKnown) * 100) : 0;

  const sectionStats: Record<string, { total: number; completed: number }> = {};
  sections.forEach(s => {
    sectionStats[s.label] = { total: 0, completed: 0 };
  });

  Object.values(registryMap).forEach(item => {
    const label = CATEGORY_TO_SECTION_LABEL[item.category];
    if (label && sectionStats[label]) {
      sectionStats[label].total++;
      if (progress.completed[item.id]) {
        sectionStats[label].completed++;
      }
    }
  });

  const handleExport = () => {
    let fileName = "";
    try {
      fileName = progressExportFileName();
      const blob = new Blob([serializeProgressExport(progress)], {
        type: "application/json",
      });
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = fileName;
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      // Revoking synchronously can abort the download; the click has only
      // queued it, so release the object URL on the next task.
      setTimeout(() => URL.revokeObjectURL(url), 0);
    } catch {
      setNotice(
        `Could not save ${fileName || "the progress file"}. The browser blocked the download.`
      );
    }
  };

  const handleImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onerror = () => {
      setNotice(`Could not read ${file.name}.`);
    };
    reader.onload = (event) => {
      const content = event.target?.result as string;
      const validation = validateProgressFile(content);
      if (!validation.ok) {
        setNotice(`Could not import progress: ${validation.error}`);
        return;
      }

      let mode: "merge" | "replace" = "replace";
      const hasLocalProgress =
        completedCount > 0 ||
        Object.keys(progress.reviews?.cards ?? {}).length > 0 ||
        Object.keys(progress.extras ?? {}).length > 0;
      if (hasLocalProgress) {
        const merge = window.confirm(
          "Press OK to merge the file into your current progress (the newer timestamp wins per topic). Press Cancel to replace your current progress with the file instead."
        );
        if (!merge) {
          const confirmed = window.confirm(
            "Replacing overwrites all progress stored in this browser. Continue?"
          );
          if (!confirmed) return;
          mode = "replace";
        } else {
          mode = "merge";
        }
      }

      const result = importProgress(content, mode);
      if (result.ok) {
        setNotice(mode === "merge" ? "Progress merged successfully!" : "Progress imported successfully!");
      } else {
        setNotice(`Could not import progress: ${result.error}`);
      }
    };
    reader.readAsText(file);
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
    }
  };

  const handleResetAll = () => {
    const confirmed = window.confirm(
      "Reset all progress, flashcard review schedules, quiz attempts, learning path ticks, and interview sessions? This cannot be undone. Consider using Export JSON first to back up your progress."
    );
    if (!confirmed) return;
    resetAll(browserStorage());
    // Notify mounted useProgress hooks (including this dashboard) to re-read cleared storage.
    if (typeof window !== "undefined") {
      window.dispatchEvent(new CustomEvent("sdp-progress-changed"));
    }
  };

  return (
    <div className="max-w-4xl">
      {notice && (
        <p
          role="status"
          className="mb-4 flex items-start justify-between gap-3 rounded border border-blue-200 bg-blue-50 px-3 py-2 text-sm text-blue-900 dark:border-blue-800 dark:bg-blue-950 dark:text-blue-100"
        >
          <span>{notice}</span>
          <button type="button" onClick={() => setNotice(null)} className="shrink-0 font-medium underline">
            Dismiss
          </button>
        </p>
      )}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">📈 Progress Dashboard</h1>
          <p className="mt-1 text-gray-600 dark:text-gray-300">
            {completedCount} of {totalKnown} completed ({overallPct}%)
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <button onClick={handleExport} className="rounded bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700">Export JSON</button>
          <button onClick={() => fileInputRef.current?.click()} className="rounded bg-gray-200 px-4 py-2 text-sm font-medium text-gray-800 hover:bg-gray-300 dark:bg-gray-700 dark:text-gray-100 dark:hover:bg-gray-600">Import JSON</button>
          <button onClick={handleResetAll} className="rounded bg-red-100 px-4 py-2 text-sm font-medium text-red-700 hover:bg-red-200 dark:bg-red-900 dark:text-red-200 dark:hover:bg-red-800">Reset all progress</button>
          <input type="file" accept=".json" ref={fileInputRef} onChange={handleImport} className="hidden" />
        </div>
      </div>
      
      <div className="mt-4 h-4 w-full rounded-full bg-gray-200 overflow-hidden dark:bg-gray-700">
        <div className="h-full bg-blue-600 transition-all duration-500" style={{ width: `${overallPct}%` }} />
      </div>

      <div className="mt-8 grid gap-6 md:grid-cols-2">
        <section>
          <h2 className="text-xl font-semibold mb-4">By Section</h2>
          <div className="space-y-4">
            {sections.filter(s => sectionStats[s.label] && sectionStats[s.label].total > 0).map(s => {
              const stat = sectionStats[s.label];
              const pct = Math.round((stat.completed / stat.total) * 100);
              return (
                <div key={s.label} className="rounded-lg border p-4">
                  <div className="flex justify-between text-sm font-medium mb-2">
                    <Link href={s.href} className="text-blue-700 dark:text-blue-400 hover:underline">
                      {s.emoji} {s.label}
                    </Link>
                    <span>{stat.completed} / {stat.total} ({pct}%)</span>
                  </div>
                  <div className="h-2 w-full rounded-full bg-gray-100 overflow-hidden dark:bg-gray-800">
                    <div className="h-full bg-green-500 transition-all duration-500" style={{ width: `${pct}%` }} />
                  </div>
                </div>
              );
            })}
          </div>
          <p className="mt-4 text-sm text-gray-500 dark:text-gray-400">
            Tracked separately:{" "}
            {sections
              .filter(s => ["Quizzes", "Flashcards", "Interview Mode"].includes(s.label))
              .map((s, i) => (
                <span key={s.label}>
                  {i > 0 ? ", " : ""}
                  <Link href={s.href} className="text-blue-700 dark:text-blue-400 hover:underline">{s.label}</Link>
                </span>
              ))}
            {" "}— quiz attempts, flashcard grades, and interview step notes/timers are saved locally in this browser. Start Here, Resources, and this Progress Tracker are navigation tools, not completion-counted curriculum units.
          </p>
        </section>

        <section>
          <h2 className="text-xl font-semibold mb-4">Recent Activity</h2>
          {entries.length === 0 ? (
            <p className="text-gray-500 dark:text-gray-400">
              No topics completed yet.{" "}
              <Link href="/start" className="text-blue-700 dark:text-blue-400 hover:underline">Start here</Link>
              {" or "}
              <Link href="/learning-paths" className="text-blue-700 dark:text-blue-400 hover:underline">pick a learning path</Link>.
            </p>
          ) : (
            <ul className="space-y-2 max-h-[600px] overflow-y-auto pr-2">
              {entries.map(([id, timestamp]) => {
                const item = registryMap[id];
                return (
                  <li key={id} className="flex items-center justify-between rounded-lg border p-3 bg-white dark:bg-gray-900">
                    <div className="flex-1 min-w-0">
                      <p className="font-medium truncate" title={item?.title || id}>
                        {item ? (
                          <Link href={item.href} className="text-blue-700 dark:text-blue-400 hover:underline">{item.title}</Link>
                        ) : (
                          id
                        )}
                      </p>
                      <p className="text-xs text-gray-500 dark:text-gray-400">{new Date(timestamp).toLocaleDateString()} • {item?.category || "Unknown"}</p>
                    </div>
                    <button onClick={() => toggleComplete(id)} aria-label={`Remove ${item?.title || id}`} className="ml-4 shrink-0 text-sm text-red-600 hover:text-red-800 dark:text-red-400 dark:hover:text-red-300">Remove</button>
                  </li>
                );
              })}
            </ul>
          )}
        </section>
      </div>

      <section className="mt-8 border-t pt-6 dark:border-gray-800">
        <h2 className="text-xl font-semibold mb-4">Learning paths</h2>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {LEARNING_PATHS_DATA.map((path) => {
            const items = path.milestones.flatMap((m) => m.items);
            const ticks = pathTicks[path.id] ?? {};
            const done = items.filter((item) => {
              if (ticks[item.id]) return true;
              const contentId = idByHref.get(item.href);
              return Boolean(contentId && progress.completed[contentId]);
            }).length;
            const total = items.length;
            const pct = total > 0 ? Math.round((done / total) * 100) : 0;
            return (
              <div key={path.id} className="rounded-lg border p-4 dark:border-gray-800">
                <div className="flex justify-between gap-2 text-sm font-medium mb-2">
                  <Link href={`/learning-paths#${path.id}`} className="text-blue-700 dark:text-blue-400 hover:underline">
                    {path.title}
                  </Link>
                  <span className="shrink-0">{done} / {total} ({pct}%)</span>
                </div>
                <div className="h-2 w-full rounded-full bg-gray-100 overflow-hidden dark:bg-gray-800">
                  <div className="h-full bg-blue-600 transition-all duration-500" style={{ width: `${pct}%` }} />
                </div>
              </div>
            );
          })}
        </div>
      </section>

      {legacyEntries.length > 0 && (
        <section className="mt-8 border-t pt-6">
          <h2 className="text-lg font-semibold">Legacy or Unmapped Progress</h2>
          <ul className="mt-3 space-y-2 max-h-64 overflow-y-auto">
            {legacyEntries.map(([id, timestamp]) => (
              <li key={id} className="flex items-center justify-between rounded-lg border border-amber-200 bg-amber-50 p-3 dark:bg-amber-900/30 dark:border-amber-800">
                <div>
                  <span className="font-medium">{id}</span>
                  <span className="ml-2 text-xs text-amber-700 dark:text-amber-400">{new Date(timestamp).toLocaleDateString()}</span>
                </div>
                <button onClick={() => removeLegacy(id)} aria-label={`Remove ${id}`} className="text-sm text-red-600 hover:text-red-800 dark:text-red-400 dark:hover:text-red-300">Remove</button>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  );
}
