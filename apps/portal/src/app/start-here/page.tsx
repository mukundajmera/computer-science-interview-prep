import Link from "next/link";
import { pageMetadata } from "@/lib/page-metadata";

export const metadata = pageMetadata(
  "/start",
  {
    title: "Start Here Redirect | System Design Prep",
    description: "The onboarding page has moved to the Start Here page.",
  },
  { index: false }
);

export default function StartHereRedirect() {
  return (
    <div className="mx-auto max-w-2xl py-16 text-center">
      <meta httpEquiv="refresh" content="0;url=../start/" />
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
