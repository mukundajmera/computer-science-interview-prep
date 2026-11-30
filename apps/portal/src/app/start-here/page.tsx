"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect } from "react";

/**
 * /start-here was an orphan duplicate of /start. Redirect to /start
 * client-side so the page still exports statically (no server redirect).
 */
export default function StartHereRedirect() {
  const router = useRouter();

  useEffect(() => {
    router.replace("/start");
  }, [router]);

  return (
    <div className="mx-auto max-w-2xl py-16 text-center">
      <h1 className="mb-4 text-2xl font-bold text-gray-900 dark:text-white">
        This page has moved
      </h1>
      <p className="mb-6 text-gray-600 dark:text-gray-400">
        The Start Here page now lives at /start.
      </p>
      <Link
        href="/start"
        className="rounded bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
      >
        Continue to Start
      </Link>
    </div>
  );
}
