"use client";

import Link from "next/link";
import { useState } from "react";

export default function GlobalError({
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  const [storageError, setStorageError] = useState(false);

  function resetLocalData() {
    try {
      window.localStorage.clear();
      setStorageError(false);
      reset();
    } catch {
      setStorageError(true);
    }
  }

  return (
    <html lang="en">
      <body className="bg-white px-4 py-16 font-sans text-gray-900 dark:bg-gray-950 dark:text-gray-100">
        <main className="mx-auto max-w-2xl text-center">
          <h1 className="text-3xl font-bold">Something went wrong</h1>
          <p className="mt-3 text-gray-600 dark:text-gray-300">
            An unexpected error stopped the portal. You can try again or return
            home.
          </p>
          <div className="mt-6 flex flex-wrap justify-center gap-3">
            <button
              type="button"
              onClick={reset}
              className="min-h-11 rounded-lg bg-blue-600 px-5 font-semibold text-white hover:bg-blue-700"
            >
              Try again
            </button>
            <Link
              href="/"
              className="inline-flex min-h-11 items-center rounded-lg border px-5 font-semibold hover:bg-gray-50 dark:border-gray-700 dark:hover:bg-gray-800"
            >
              Home
            </Link>
            <button
              type="button"
              onClick={resetLocalData}
              className="min-h-11 rounded-lg border px-5 font-semibold hover:bg-gray-50 dark:border-gray-700 dark:hover:bg-gray-800"
            >
              Reset local data
            </button>
          </div>
          {storageError && (
            <p role="status" className="mt-4 text-sm text-red-700 dark:text-red-300">
              Local data could not be reset. Check your browser storage settings.
            </p>
          )}
        </main>
      </body>
    </html>
  );
}
