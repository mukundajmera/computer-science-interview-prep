"use client";

import { useState, useEffect, useRef } from "react";
import { StructuredQuiz } from "@/content/quiz-parser";
import { bandForScore, loadQuizAttempts } from "@/app/quizzes/quiz-results";
import { browserStorage, resetQuiz } from "@/components/progress/reset-storage";

interface Props {
  quiz: StructuredQuiz;
}

interface Attempt {
  date: string;
  score: number;
  total: number;
  sections: Record<string, { correct: number; total: number }>;
  missed: number[];
}

export function QuizRunner({ quiz }: Props) {
  const [answers, setAnswers] = useState<Record<number, string>>({});
  const [submitted, setSubmitted] = useState(false);
  const [attempts, setAttempts] = useState<Attempt[]>([]);
  const [retryIds, setRetryIds] = useState<number[] | null>(null);
  const [retryResult, setRetryResult] = useState<{ correct: number; total: number } | null>(null);
  const scorePanelRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const loaded = loadQuizAttempts(quiz.slug).filter(
      (attempt): attempt is Attempt => Array.isArray(attempt.missed)
    );
    setAttempts(loaded);
  }, [quiz.slug]);

  useEffect(() => {
    if (!submitted) return;
    scorePanelRef.current?.focus({ preventScroll: true });
    scorePanelRef.current?.scrollIntoView({ block: "start" });
  }, [submitted]);

  const handleSelect = (qId: number, letter: string) => {
    // If submitted, don't allow selecting unless we are in retry mode
    if (submitted && retryIds === null) return;
    setAnswers((prev) => ({ ...prev, [qId]: letter }));
  };

  const handleSubmit = () => {
    setSubmitted(true);
    let correct = 0;
    const sections: Record<string, { correct: number; total: number }> = {};
    const missed: number[] = [];

    const questionsToScore = retryIds === null
      ? quiz.questions
      : quiz.questions.filter((q) => retryIds.includes(q.id));

    questionsToScore.forEach((q) => {
      if (!sections[q.section]) {
        sections[q.section] = { correct: 0, total: 0 };
      }
      sections[q.section].total++;

      const ans = quiz.answers[q.id]?.answer;
      if (answers[q.id] === ans) {
        correct++;
        sections[q.section].correct++;
      } else {
        missed.push(q.id);
      }
    });

    if (retryIds !== null) {
      setRetryResult({ correct, total: questionsToScore.length });
      return;
    }

    const attempt: Attempt = {
      date: new Date().toISOString(),
      score: correct,
      total: questionsToScore.length,
      sections,
      missed,
    };

    const newAttempts = [...attempts, attempt];
    setAttempts(newAttempts);
    try {
      localStorage.setItem(`quiz-progress-${quiz.slug}`, JSON.stringify(newAttempts));
    } catch {}
    window.dispatchEvent(new CustomEvent("sdp-quiz-updated"));
  };

  const handleClearAttempts = () => {
    if (
      typeof window !== "undefined" &&
      !window.confirm(
        "Clear all saved attempts for this quiz? This cannot be undone."
      )
    ) {
      return;
    }
    resetQuiz(browserStorage(), quiz.slug);
    setAttempts([]);
    setSubmitted(false);
    setAnswers({});
    setRetryIds(null);
    setRetryResult(null);
  };

  const currentAttempt = submitted ? attempts[attempts.length - 1] : null;
  const band = currentAttempt
    ? bandForScore(quiz.bands, currentAttempt.score, currentAttempt.total)
    : null;

  return (
    <div className="max-w-3xl mx-auto py-8">
      <div className="mb-6 flex flex-wrap justify-between items-center gap-3 bg-gray-50 p-4 rounded-lg dark:bg-gray-900">
        <div>
          <p className="font-semibold text-gray-700 dark:text-gray-200">⏱️ Time suggested: {quiz.timeStr}</p>
        </div>
        {attempts.length > 0 && (
          <div className="flex flex-wrap items-center gap-3">
            {!submitted && (
              <div className="text-sm text-gray-500 dark:text-gray-400">
                Previous best: {Math.max(...attempts.map(a => a.score))}/{quiz.questions.length}
              </div>
            )}
            <button
              type="button"
              onClick={handleClearAttempts}
              className="rounded px-3 py-1 text-sm font-medium bg-red-100 text-red-700 hover:bg-red-200 dark:bg-red-900 dark:text-red-200 dark:hover:bg-red-800"
            >
              Clear attempts
            </button>
          </div>
        )}
      </div>

      {retryResult && submitted ? (
        <div ref={scorePanelRef} tabIndex={-1} className="mb-8 scroll-mt-20 p-6 bg-blue-50 border border-blue-200 rounded-lg dark:bg-blue-950 dark:border-blue-800">
          <h2 className="text-2xl font-bold text-blue-900 mb-2 dark:text-blue-100">
            {retryResult.correct} of {retryResult.total} missed now correct
          </h2>
        </div>
      ) : submitted && currentAttempt && (
        <div ref={scorePanelRef} tabIndex={-1} className="mb-8 scroll-mt-20 p-6 bg-blue-50 border border-blue-200 rounded-lg dark:bg-blue-950 dark:border-blue-800">
          <h2 className="text-2xl font-bold text-blue-900 mb-2 dark:text-blue-100">
            Score: {currentAttempt.score} / {currentAttempt.total} ({Math.round((currentAttempt.score / currentAttempt.total) * 100)}%)
          </h2>
          {band && (
            <div className="mb-4">
              <span className="inline-block bg-blue-200 text-blue-800 px-3 py-1 rounded-full font-semibold mr-2 dark:bg-blue-900 dark:text-blue-200">{band.assessment}</span>
              <span className="text-blue-700 dark:text-blue-300">{band.recommendation}</span>
            </div>
          )}
          
          <h3 className="font-semibold mb-2">Section Breakdown:</h3>
          <ul className="text-sm space-y-1 mb-4">
            {Object.entries(currentAttempt.sections).map(([sec, stats]) => (
              <li key={sec} className="flex justify-between border-b border-blue-100 pb-1">
                <span className="truncate pr-4">{sec}</span>
                <span>{stats.correct}/{stats.total}</span>
              </li>
            ))}
          </ul>
          
          {currentAttempt.missed.length > 0 && (
            <button
              onClick={() => {
                  const missed = currentAttempt.missed;
                  setRetryIds(missed);
                  setRetryResult(null);
                  setAnswers((previous) => {
                    const next = { ...previous };
                    missed.forEach((id) => delete next[id]);
                    return next;
                  });
                  setSubmitted(false);
                }}
                className="text-sm font-medium text-blue-600 dark:text-blue-400 hover:text-blue-800 dark:hover:text-blue-400 underline"
              >
              Retry/Review missed only
            </button>
          )}
        </div>
      )}

      {retryIds !== null && (
        <div className="mb-4">
          <button
            type="button"
            onClick={() => {
              setRetryIds(null);
              setRetryResult(null);
            }}
            className="text-sm font-medium text-blue-600 dark:text-blue-400 hover:text-blue-800 underline"
          >
            Show all questions
          </button>
        </div>
      )}

      <div className="space-y-8">
        {quiz.questions
          .filter((q) => retryIds === null || retryIds.includes(q.id))
          .map((q) => (
          <div key={q.id} id={`question-${q.id}`} className="border border-gray-200 rounded-lg p-6 bg-white shadow-sm dark:border-gray-800 dark:bg-gray-900">
            {/* GitHub slug of "### Question N ⭐": the lld-interview-framework answer key links to #question-N- */}
            <span id={`question-${q.id}-`} aria-hidden="true" />
            <div className="text-xs font-semibold text-gray-500 mb-2 uppercase tracking-wider dark:text-gray-400">{q.section}</div>
            <div className="mb-4 flex gap-2 text-lg font-medium text-gray-900 dark:text-gray-100">
              <span>{q.id}.</span>
              {q.textHtml !== undefined ? (
                <div
                  className="prose prose-slate min-w-0 max-w-none prose-p:my-1"
                  data-quiz-question-text
                  dangerouslySetInnerHTML={{ __html: q.textHtml }}
                />
              ) : (
                <div className="whitespace-pre-wrap">{q.text}</div>
              )}
            </div>
            <div className="space-y-2">
              {q.options.map((opt) => {
                const isSelected = answers[q.id] === opt.letter;
                const isCorrect = submitted && quiz.answers[q.id]?.answer === opt.letter;
                const isWrongSelected = submitted && isSelected && !isCorrect;
                
                let bgClass = "bg-white hover:bg-gray-50 border-gray-300 dark:bg-gray-900 dark:hover:bg-gray-800 dark:border-gray-700";
                if (isSelected && !submitted) bgClass = "bg-blue-50 border-blue-500 text-blue-700 dark:bg-blue-950 dark:border-blue-400 dark:text-blue-200";
                if (submitted && isCorrect) bgClass = "bg-green-100 border-green-500 text-green-800 dark:bg-green-900 dark:border-green-700 dark:text-green-200";
                if (submitted && isWrongSelected) bgClass = "bg-red-100 border-red-500 text-red-800 dark:bg-red-900 dark:border-red-700 dark:text-red-200";

                return (
                  <button
                    key={opt.letter}
                    onClick={() => handleSelect(q.id, opt.letter)}
                    disabled={submitted && retryIds === null}
                    className={`w-full text-left p-3 rounded border transition-colors flex items-start ${bgClass}`}
                  >
                    <span className="font-bold mr-3">{opt.letter})</span>
                    <span>{opt.text}</span>
                  </button>
                );
              })}
            </div>
            {submitted && quiz.answers[q.id] && (
                <div className="mt-4 p-4 bg-gray-50 rounded text-sm text-gray-700 dark:bg-gray-900 dark:text-gray-200">
                    <strong>Explanation:</strong>
                    {quiz.answers[q.id].explanationHtml !== undefined ? (
                      <div
                        className="prose prose-sm prose-slate mt-1 max-w-none"
                        data-quiz-explanation
                        dangerouslySetInnerHTML={{ __html: quiz.answers[q.id].explanationHtml as string }}
                      />
                    ) : (
                      <div className="mt-1 whitespace-pre-wrap">{quiz.answers[q.id].explanation}</div>
                    )}
                </div>
            )}
          </div>
        ))}
      </div>

      {!submitted && (
        <div className="mt-8 flex justify-end">
          <button
            onClick={handleSubmit}
            disabled={Object.keys(answers).length === 0}
            className="px-6 py-3 bg-blue-600 text-white font-semibold rounded-lg shadow hover:bg-blue-700 disabled:opacity-50 transition-colors"
          >
            Submit Quiz
          </button>
        </div>
      )}
    </div>
  );
}
