import Link from "next/link";

const plans = [
  {
    id: "1-week",
    title: "1-Week Crash Course",
    duration: "7 Days",
    desc: "For urgent upcoming interviews. Covers absolute essentials.",
    href: "/resources/study-plans/1-week-plan",
  },
  {
    id: "1-month",
    title: "1-Month Intensive",
    duration: "30 Days",
    desc: "Solid preparation covering HLD concepts and top 5 LLD/HLD projects.",
    href: "/resources/study-plans/1-month-plan",
  },
  {
    id: "60-day",
    title: "60-Day Comprehensive",
    duration: "60 Days",
    desc: "In-depth coverage including deep dives, advanced patterns, and GenAI.",
    href: "/resources/study-plans/60-day-plan",
  },
  {
    id: "90-day",
    title: "90-Day Mastery",
    duration: "90 Days",
    desc: "The ultimate guide for Staff+ roles. Leaves no stone unturned.",
    href: "/resources/study-plans/90-day-plan",
  },
  {
    id: "genai-crash-track",
    title: "GenAI Crash Track",
    duration: "GenAI",
    desc: "A focused path through the essential concepts and systems behind GenAI.",
    href: "/resources/study-plans/genai-crash-track",
  },
  {
    id: "genai-deep-dive",
    title: "GenAI Deep Dive",
    duration: "GenAI",
    desc: "A deeper study plan for building expertise in GenAI systems.",
    href: "/resources/study-plans/genai-deep-dive",
  },
  {
    id: "system-design-in-a-hurry",
    title: "System Design in a Hurry",
    duration: "By topic",
    desc: "A concise, topic-focused route through system design preparation.",
    href: "/resources/study-plans/system-design-in-a-hurry",
  },
  {
    id: "topic-based-plan",
    title: "Topic-Based Plan",
    duration: "By topic",
    desc: "Choose topics and structure your preparation around what you need to learn.",
    href: "/resources/study-plans/topic-based-plan",
  },
];

const planGroups = [
  { title: "By timeline", plans: plans.slice(0, 4) },
  { title: "GenAI", plans: plans.slice(4, 6) },
  { title: "By topic", plans: plans.slice(6) },
];

export function StudyTrackSelector() {
  return (
    <div className="mt-12">
      <h2 className="text-2xl font-bold text-gray-900 dark:text-gray-100">
        Quick Links to Study Plans
      </h2>
      <p className="mt-2 text-gray-600 dark:text-gray-400">
        Have a specific timeline? Pick a structured study plan to guide your daily learning.
      </p>

      {planGroups.map((group) => (
        <section key={group.title} className="mt-6">
          <h3 className="mb-3 text-lg font-semibold text-gray-900 dark:text-gray-100">
            {group.title}
          </h3>
          <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {group.plans.map((plan) => (
              <Link
                key={plan.id}
                href={plan.href}
                className="group flex flex-col rounded-xl border border-gray-200 bg-white p-6 transition-all hover:border-blue-500 hover:shadow-md dark:border-gray-800 dark:bg-gray-950 dark:hover:border-blue-500"
              >
                <div className="mb-4 inline-flex items-center rounded-full bg-blue-100 px-3 py-1 text-xs font-semibold text-blue-800 dark:bg-blue-900/30 dark:text-blue-300">
                  {plan.duration}
                </div>
                <h3 className="mb-2 text-lg font-semibold text-gray-900 group-hover:text-blue-600 dark:text-gray-100 dark:group-hover:text-blue-400">
                  {plan.title}
                </h3>
                <p className="text-sm text-gray-600 dark:text-gray-400 flex-1">
                  {plan.desc}
                </p>
                <div className="mt-4 flex items-center text-sm font-medium text-blue-600 dark:text-blue-400">
                  View Plan
                  <svg
                    className="ml-1 h-4 w-4 transition-transform group-hover:translate-x-1"
                    fill="none"
                    viewBox="0 0 24 24"
                    stroke="currentColor"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      strokeWidth={2}
                      d="M9 5l7 7-7 7"
                    />
                  </svg>
                </div>
              </Link>
            ))}
          </div>
        </section>
      ))}
      <p className="mt-6 text-sm text-gray-600 dark:text-gray-400">
        Prefer a level-based path?{" "}
        <Link href="/learning-paths" className="font-medium text-blue-600 hover:underline dark:text-blue-400">
          Explore learning paths
        </Link>
      </p>
    </div>
  );
}
