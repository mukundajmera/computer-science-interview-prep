"use client";

import { useEffect, useState, useCallback, useMemo } from "react";
import {
  emptyProgressState,
  importProgressFile,
  normalizeProgressState,
  parseProgressExportFile,
  readProgressFromStorage,
  writeProgressToStorage,
  STORAGE_KEY,
  type ParseProgressExportResult,
  type ProgressState,
  type ProgressStorage,
} from "../../lib/progress-schema";

/** `window.localStorage` itself throws when site data is blocked, so the handle
 *  is acquired defensively and every later read/write stays wrapped too. */
function currentStorage(): ProgressStorage | null {
  if (typeof window === "undefined") return null;
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

const PROGRESS_CHANGED_EVENT = "sdp-progress-changed";

function notifyProgressChanged() {
  if (typeof window === "undefined") return;
  queueMicrotask(() => {
    window.dispatchEvent(new CustomEvent(PROGRESS_CHANGED_EVENT));
  });
}

function loadProgress(knownIds?: readonly string[]): ProgressState {
  return readProgressFromStorage(currentStorage(), { knownIds });
}

function saveProgress(state: ProgressState) {
  writeProgressToStorage(currentStorage(), state);
  notifyProgressChanged();
}

export function useProgress(knownIds?: readonly string[]) {
  const normalizeOptions = useMemo(() => ({ knownIds }), [knownIds]);
  const [progress, setProgress] = useState<ProgressState>(emptyProgressState());

  const loadAndSet = useCallback(() => {
    const next = loadProgress(knownIds);
    setProgress(next);
  }, [knownIds]);

  useEffect(() => {
    loadAndSet();
    const handleStorage = (e: StorageEvent) => {
      if (e.key === STORAGE_KEY) {
        loadAndSet();
      }
    };
    window.addEventListener("storage", handleStorage);
    window.addEventListener(PROGRESS_CHANGED_EVENT, loadAndSet);
    return () => {
      window.removeEventListener("storage", handleStorage);
      window.removeEventListener(PROGRESS_CHANGED_EVENT, loadAndSet);
    };
  }, [loadAndSet]);

  const isCompleted = useCallback((id: string) => !!progress.completed[id], [progress]);

  const toggleComplete = useCallback((id: string) => {
    setProgress((prev) => {
      const next = { ...prev, completed: { ...prev.completed } };
      if (next.completed[id]) {
        delete next.completed[id];
      } else {
        next.completed[id] = new Date().toISOString();
      }
      const normalized = normalizeProgressState(next, normalizeOptions);
      saveProgress(normalized);
      return normalized;
    });
  }, [normalizeOptions]);

  const removeLegacy = useCallback((id: string) => {
    setProgress((prev) => {
      const next = {
        ...prev,
        completed: { ...prev.completed },
        legacyCompleted: { ...prev.legacyCompleted },
      };
      delete next.legacyCompleted[id];
      const normalized = normalizeProgressState(next, normalizeOptions);
      saveProgress(normalized);
      return normalized;
    });
  }, [normalizeOptions]);

  const validateProgressFile = useCallback(
    (rawJson: string): ParseProgressExportResult =>
      parseProgressExportFile(rawJson, normalizeOptions),
    [normalizeOptions]
  );

  const importProgress = useCallback(
    (rawJson: string, mode: "merge" | "replace"): ParseProgressExportResult => {
      const storage = currentStorage();
      if (!storage) {
        return {
          ok: false,
          error:
            "This browser is blocking local storage, so progress cannot be imported.",
        };
      }
      const result = importProgressFile(rawJson, progress, mode, {
        storage,
        ...normalizeOptions,
      });
      if (result.ok) {
        setProgress(result.state);
        notifyProgressChanged();
      }
      return result;
    },
    [normalizeOptions, progress]
  );

  const completedCount = Object.keys(progress.completed).length;

  return { progress, isCompleted, toggleComplete, removeLegacy, validateProgressFile, importProgress, completedCount };
}
