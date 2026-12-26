"use client";

import { useState, useEffect, useCallback, useRef } from "react";
import { browserStorage, resetInterviewSession } from "@/components/progress/reset-storage";
import { DifficultyBadge } from "@/components/content/DifficultyBadge";
import type { Difficulty } from "@/content/types";
import { readRecord } from "@/lib/safe-storage";
import type { InterviewTemplate } from "./interview-data";

interface Props {
  template: InterviewTemplate;
  problemTitle: string;
  type: string;
  slug: string;
  difficulty?: Difficulty;
}

function timerDisplay(
  overTime: boolean,
  elapsedSec: number,
  stepDurationSec: number,
  remaining: number,
  formatTime: (sec: number) => string
): string {
  if (overTime) return `+${formatTime(elapsedSec - stepDurationSec)}`;
  return formatTime(remaining);
}

export function InterviewStepper({ template, problemTitle, type, slug, difficulty }: Props) {
  const storageKey = `interview-session-${type}-${slug}`;
  const [currentStep, setCurrentStep] = useState(0);
  const [elapsedByStep, setElapsedByStep] = useState<number[]>(() =>
    template.steps.map(() => 0)
  );
  const [running, setRunning] = useState(false);
  const [finished, setFinished] = useState(false);
  const [stepNotes, setStepNotes] = useState<Record<number, string>>({});
  const [hydrated, setHydrated] = useState(false);
  const dirtyRef = useRef(false);
  const startedAtRef = useRef<number | null>(null);
  const baseElapsedRef = useRef(0);
  const latestSessionRef = useRef({
    storageKey,
    step: currentStep,
    elapsedByStep,
    finished,
    notes: stepNotes,
  });
  latestSessionRef.current = {
    storageKey,
    step: currentStep,
    elapsedByStep,
    finished,
    notes: stepNotes,
  };

  const step = template.steps[currentStep];
  const stepDurationSec = step.durationMin * 60;
  const elapsedSec = elapsedByStep[currentStep] ?? 0;

  // Restore saved session on mount or route change
  useEffect(() => {
    const saved = readRecord(storageKey);
    const restoredStep =
      typeof saved.step === "number" &&
      Number.isInteger(saved.step) &&
      saved.step >= 0 &&
      saved.step < template.steps.length
        ? saved.step
        : 0;
    const restoredElapsedSec =
      typeof saved.elapsedSec === "number" &&
      Number.isFinite(saved.elapsedSec) &&
      saved.elapsedSec >= 0
        ? Math.floor(saved.elapsedSec)
        : 0;
    const restoredElapsedByStep = Array.isArray(saved.elapsedByStep)
      ? template.steps.map((_, i) => {
          const val = (saved.elapsedByStep as unknown[])[i];
          return typeof val === "number" && Number.isFinite(val) && val >= 0
            ? Math.floor(val)
            : 0;
        })
      : template.steps.map((_, i) => (i === restoredStep ? restoredElapsedSec : 0));
    const restoredFinished = saved.finished === true;
    const restoredNotes: Record<number, string> = {};
    if (
      saved.notes !== null &&
      typeof saved.notes === "object" &&
      !Array.isArray(saved.notes)
    ) {
      for (const [key, value] of Object.entries(saved.notes as Record<string, unknown>)) {
        const idx = Number(key);
        if (
          Number.isInteger(idx) &&
          idx >= 0 &&
          idx < template.steps.length &&
          typeof value === "string"
        ) {
          restoredNotes[idx] = value;
        }
      }
    }

    setCurrentStep(restoredStep);
    setElapsedByStep(restoredElapsedByStep);
    setFinished(restoredFinished);
    setStepNotes(restoredNotes);
    setRunning(false);
    startedAtRef.current = null;
    baseElapsedRef.current = restoredElapsedByStep[restoredStep] ?? 0;
    dirtyRef.current = false;
    setHydrated(true);
  }, [storageKey, template.steps.length]);

  const commitRunningElapsed = useCallback((): number[] | null => {
    if (startedAtRef.current === null) return null;
    const nextSec =
      baseElapsedRef.current +
      Math.max(0, Math.floor((Date.now() - startedAtRef.current) / 1000));
    const { step: activeStep, elapsedByStep: prev } = latestSessionRef.current;
    if (prev[activeStep] === nextSec) return prev;
    dirtyRef.current = true;
    const next = [...prev];
    next[activeStep] = nextSec;
    setElapsedByStep(next);
    return next;
  }, []);

  const flushSession = useCallback(() => {
    const committed = running ? commitRunningElapsed() : null;
    if (!dirtyRef.current) return;
    const storage = browserStorage();
    if (!storage) return;
    const {
      storageKey: key,
      step: savedStep,
      elapsedByStep: savedElapsedByStep,
      finished: savedFinished,
      notes,
    } = latestSessionRef.current;
    try {
      storage.setItem(
        key,
        JSON.stringify({
          step: savedStep,
          elapsedByStep: committed ?? savedElapsedByStep,
          finished: savedFinished,
          notes,
        })
      );
      dirtyRef.current = false;
    } catch {
      // Ignore blocked or quota-exceeded storage.
    }
  }, [running, commitRunningElapsed]);

  // Debounced persistence on change
  useEffect(() => {
    if (!hydrated || !dirtyRef.current) return;
    const timeoutId = window.setTimeout(flushSession, 250);
    return () => window.clearTimeout(timeoutId);
  }, [hydrated, flushSession, currentStep, elapsedByStep, finished, stepNotes]);

  useEffect(() => {
    window.addEventListener("pagehide", flushSession);
    window.addEventListener("beforeunload", flushSession);
    return () => {
      window.removeEventListener("pagehide", flushSession);
      window.removeEventListener("beforeunload", flushSession);
    };
  }, [flushSession]);

  // Timer tick (wall-clock based so background tab throttling does not lose time)
  useEffect(() => {
    if (!running) return;
    if (startedAtRef.current === null) {
      startedAtRef.current = Date.now();
    }
    const syncElapsed = () => {
      commitRunningElapsed();
    };
    syncElapsed();
    const id = window.setInterval(syncElapsed, 250);
    return () => window.clearInterval(id);
  }, [running, commitRunningElapsed]);

  const formatTime = useCallback((sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${String(s).padStart(2, "0")}`;
  }, []);

  const overTime = elapsedSec > stepDurationSec;
  const remaining = Math.max(0, stepDurationSec - elapsedSec);

  function toggleTimer() {
    if (running) {
      commitRunningElapsed();
      startedAtRef.current = null;
      setRunning(false);
    } else {
      baseElapsedRef.current = elapsedByStep[currentStep] ?? 0;
      startedAtRef.current = Date.now();
      setRunning(true);
    }
  }

  function goToStep(idx: number) {
    if (idx === currentStep) return;
    if (running) {
      commitRunningElapsed();
      startedAtRef.current = null;
      setRunning(false);
    }
    dirtyRef.current = true;
    setCurrentStep(idx);
    baseElapsedRef.current = elapsedByStep[idx] ?? 0;
  }

  function handleFinish() {
    if (running) {
      commitRunningElapsed();
      startedAtRef.current = null;
      setRunning(false);
    }
    dirtyRef.current = true;
    setFinished(true);
  }

  function handleReset() {
    const confirmed = window.confirm(
      "Reset timer, step, and notes for this interview session?"
    );
    if (!confirmed) return;
    dirtyRef.current = false;
    startedAtRef.current = null;
    baseElapsedRef.current = 0;
    setRunning(false);
    setFinished(false);
    setElapsedByStep(template.steps.map(() => 0));
    setCurrentStep(0);
    setStepNotes({});
    resetInterviewSession(browserStorage(), type, slug);
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-wrap items-center gap-3">
        <h1 className="text-2xl font-bold">{problemTitle}</h1>
        <span className="rounded-full bg-blue-100 px-3 py-1 text-xs font-semibold text-blue-800 dark:bg-blue-900 dark:text-blue-200">
          {template.label} · {template.totalMin} min
        </span>
        {difficulty ? <DifficultyBadge difficulty={difficulty} /> : null}
      </div>

      {/* Step progress bar */}
      <div className="flex gap-1">
        {template.steps.map((s, i) => (
          <button
            key={i}
            onClick={() => goToStep(i)}
            title={s.title}
            aria-label={s.title}
            aria-current={i === currentStep ? "step" : undefined}
            className={`h-2 flex-1 rounded-full transition-colors ${
              i < currentStep
                ? "bg-green-500"
                : i === currentStep
                ? "bg-blue-600"
                : "bg-gray-200 dark:bg-gray-700"
            }`}
          />
        ))}
      </div>

      {/* Current step card */}
      <div className="rounded-xl border p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <span className="text-sm text-gray-500 dark:text-gray-400">
              Step {currentStep + 1} of {template.steps.length}
            </span>
            <h2 className="text-xl font-semibold">{step.title}</h2>
          </div>
          <div className="text-right">
            <div
              className={`text-2xl font-mono font-bold ${
                overTime ? "text-red-600 dark:text-red-400" : "text-gray-900 dark:text-gray-100"
              }`}
            >
              {timerDisplay(overTime, elapsedSec, stepDurationSec, remaining, formatTime)}
            </div>
            <span className="text-xs text-gray-500 dark:text-gray-400">
              {step.durationMin} min allotted
            </span>
          </div>
        </div>

        {/* Timer controls */}
        <div className="mt-4 flex gap-2">
          <button
            onClick={toggleTimer}
            className={`rounded-lg px-4 py-2 text-sm font-medium transition-colors ${
              running
                ? "bg-yellow-100 text-yellow-800 hover:bg-yellow-200 dark:bg-yellow-900 dark:text-yellow-200 dark:hover:bg-yellow-800"
                : "bg-green-100 text-green-800 hover:bg-green-200 dark:bg-green-900 dark:text-green-200 dark:hover:bg-green-800"
            }`}
          >
            {running ? "⏸ Pause" : "▶ Start Timer"}
          </button>
          <button
            onClick={handleReset}
            className="rounded-lg bg-gray-100 px-4 py-2 text-sm font-medium text-gray-700 transition-colors hover:bg-gray-200 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-700"
          >
            ↻ Reset
          </button>
        </div>

        {/* Prompt */}
        <div className="mt-5 rounded-lg bg-blue-50 p-4 dark:bg-blue-950">
          <p className="font-medium text-blue-900 dark:text-blue-100">{step.prompt}</p>
        </div>

        {/* Tips */}
        <div className="mt-4">
          <h3 className="text-sm font-semibold text-gray-600 dark:text-gray-300">💡 Tips</h3>
          <ul className="mt-1 space-y-1">
            {step.tips.map((tip, i) => (
              <li key={i} className="flex items-start gap-2 text-sm text-gray-600 dark:text-gray-300">
                <span className="mt-0.5 text-gray-400">•</span>
                {tip}
              </li>
            ))}
          </ul>
        </div>

        {/* Notes area */}
        <div className="mt-4">
          <label htmlFor="step-notes" className="text-sm font-semibold text-gray-600 dark:text-gray-300">
            📝 Your Notes
          </label>
          <textarea
            id="step-notes"
            value={stepNotes[currentStep] ?? ""}
            onChange={(e) => {
              const value = e.target.value;
              dirtyRef.current = true;
              setStepNotes((prev) => ({
                ...prev,
                [currentStep]: value,
              }));
            }}
            placeholder="Jot down your thoughts for this step..."
            rows={4}
            className="mt-1 w-full rounded-lg border p-3 text-sm text-gray-900 placeholder:text-gray-500 focus:border-blue-400 focus:outline-none focus:ring-1 focus:ring-blue-400 dark:border-gray-700 dark:bg-gray-900 dark:text-gray-100 dark:placeholder:text-gray-400"
          />
        </div>
      </div>

      {/* Navigation */}
      <div className="flex justify-between">
        <button
          disabled={currentStep === 0}
          onClick={() => goToStep(currentStep - 1)}
          className="rounded-lg bg-gray-100 px-4 py-2 text-sm font-medium text-gray-700 transition-colors hover:bg-gray-200 disabled:opacity-40 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-700"
        >
          ← Previous
        </button>
        {currentStep < template.steps.length - 1 ? (
          <button
            onClick={() => goToStep(currentStep + 1)}
            className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-blue-700"
          >
            Next →
          </button>
        ) : finished ? (
          <span className="rounded-lg bg-green-100 px-4 py-2 text-sm font-semibold text-green-800 dark:bg-green-900 dark:text-green-200">
            ✅ Interview Complete
          </span>
        ) : (
          <button
            type="button"
            onClick={handleFinish}
            className="rounded-lg bg-green-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-green-700"
          >
            Finish interview
          </button>
        )}
      </div>
    </div>
  );
}
