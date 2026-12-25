"use client";

import { useEffect, useState } from "react";
import type { ScoreBand } from "@/content/quiz-parser";
import {
  bandForScore,
  getBestAttempt,
  loadQuizAttempts,
  type QuizAttempt,
} from "./quiz-results";

interface Props {
  slug: string;
  total: number;
  bands: ScoreBand[];
}

/**
 * Shows the visitor's best locally saved score for a quiz. Renders nothing
 * until mounted (results live in localStorage) or when there are no attempts.
 */
export function BestScoreBadge({ slug, total, bands }: Props) {
  const [best, setBest] = useState<QuizAttempt | null>(null);

  useEffect(() => {
    const refreshBest = () => setBest(getBestAttempt(loadQuizAttempts(slug)));
    refreshBest();
    window.addEventListener("sdp-quiz-updated", refreshBest);
    window.addEventListener("storage", refreshBest);
    return () => {
      window.removeEventListener("sdp-quiz-updated", refreshBest);
      window.removeEventListener("storage", refreshBest);
    };
  }, [slug]);

  if (!best) return null;

  const band = bandForScore(bands, best.score, best.total);
  const percentage = Math.round((best.score / best.total) * 100);

  return (
    <p className="mb-6 text-sm text-gray-600 dark:text-gray-400">
      Your best score:{" "}
      <span className="font-semibold text-gray-900 dark:text-gray-100">
        {best.score}/{best.total} ({percentage}%)
      </span>
      {band && (
        <>
          {" "}
          - <span className="font-medium text-blue-700 dark:text-blue-300">{band.assessment}</span>
        </>
      )}
      {total > 0 && best.total !== total && (
        <span className="ml-1">(quiz now has {total} questions)</span>
      )}
    </p>
  );
}
