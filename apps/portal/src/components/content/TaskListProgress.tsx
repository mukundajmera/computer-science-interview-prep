"use client";

import { useEffect, useRef, useState, type ReactNode } from "react";
import { browserStorage, resetTaskList } from "@/components/progress/reset-storage";

const TASKLIST_KEY_PREFIX = "tasklist-";
const CHECKBOX_SELECTOR = "li.task-list-item input[type=checkbox]";

function hashItemText(text: string): string {
  let hash = 0x811c9dc5;
  for (let i = 0; i < text.length; i += 1) {
    hash ^= text.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(36);
}

function getItemText(input: HTMLInputElement, index: number): string {
  const item = input.closest("li.task-list-item");
  const raw = (item?.textContent ?? "").replace(/\s+/g, " ").trim();
  return raw || `Checklist item ${index + 1}`;
}

function readChecklistState(
  storage: Storage | null,
  storageKey: string
): Record<string, boolean> {
  if (!storage) return {};
  try {
    const raw = storage.getItem(storageKey);
    if (!raw) return {};
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) {
      return {};
    }
    const result: Record<string, boolean> = {};
    for (const [key, value] of Object.entries(parsed)) {
      if (typeof value === "boolean") {
        result[key] = value;
      }
    }
    return result;
  } catch {
    return {};
  }
}

export function TaskListProgress({
  route,
  children,
}: {
  route: string;
  children: ReactNode;
}) {
  const containerRef = useRef<HTMLDivElement>(null);
  const [hasCheckboxes, setHasCheckboxes] = useState(false);
  const storageKey = `${TASKLIST_KEY_PREFIX}${route}`;

  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;

    const inputs = Array.from(
      container.querySelectorAll<HTMLInputElement>(CHECKBOX_SELECTOR)
    );
    setHasCheckboxes(inputs.length > 0);
    if (inputs.length === 0) return;

    const storage = browserStorage();
    const state = readChecklistState(storage, storageKey);
    const cleanups: Array<() => void> = [];

    inputs.forEach((input, index) => {
      const text = getItemText(input, index);
      const itemKey = `${index}:${hashItemText(text)}`;

      input.disabled = false;
      input.removeAttribute("disabled");
      input.setAttribute("aria-label", text);

      if (typeof state[itemKey] === "boolean") {
        input.checked = state[itemKey];
      }

      const handleChange = () => {
        state[itemKey] = input.checked;
        try {
          browserStorage()?.setItem(storageKey, JSON.stringify(state));
        } catch {
          // Ignore blocked or full storage.
        }
      };

      input.addEventListener("change", handleChange);
      cleanups.push(() => input.removeEventListener("change", handleChange));
    });

    return () => {
      for (const cleanup of cleanups) cleanup();
    };
  }, [storageKey]);

  const handleReset = () => {
    const container = containerRef.current;
    resetTaskList(browserStorage(), route);
    if (!container) return;
    const inputs = container.querySelectorAll<HTMLInputElement>(CHECKBOX_SELECTOR);
    inputs.forEach((input) => {
      input.checked = false;
    });
  };

  return (
    <div ref={containerRef}>
      {hasCheckboxes && (
        <div className="mb-4 flex items-center justify-end">
          <button
            type="button"
            onClick={handleReset}
            className="rounded border border-gray-300 bg-white px-3 py-1.5 text-xs font-medium text-gray-700 hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-700"
          >
            Reset this checklist
          </button>
        </div>
      )}
      {children}
    </div>
  );
}
