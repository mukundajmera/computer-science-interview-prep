import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";
import { fileURLToPath } from "node:url";

const sourcePaths = [
  "../src/components/content/MarkdownRenderer.tsx",
  "../src/components/content/SectionCard.tsx",
  "../src/components/quiz/QuizRunner.tsx",
  "../src/components/layout/SectionNav.tsx",
  "../src/components/progress/ProgressDashboard.tsx",
  "../src/components/learning-paths/LearningPathCard.tsx",
  "../src/app/flashcards/FlashcardCatalog.tsx",
  "../src/app/flashcards/[deck]/FlashcardViewer.tsx",
  "../src/app/resources/[category]/[resource]/page.tsx",
];

test("blue links in className strings have dark-mode blue variants", () => {
  const classNamePattern = /className\s*=\s*(?:"([^"]*)"|'([^']*)'|\{`([^`]*)`\})/gs;
  const lightBluePattern = /(?:^|\s)(?:[\w-]+:)*text-blue-[67]00(?=[\s"'`]|$)/;
  const darkBluePattern = /(?:^|\s)dark:(?:[\w-]+:)*text-blue-\d{3}(?=[\s"'`]|$)/;
  const failures = [];

  for (const relativePath of sourcePaths) {
    const sourcePath = fileURLToPath(new URL(relativePath, import.meta.url));
    const source = fs.readFileSync(sourcePath, "utf-8");

    for (const match of source.matchAll(classNamePattern)) {
      const className = match[1] ?? match[2] ?? match[3] ?? "";
      if (lightBluePattern.test(className) && !darkBluePattern.test(className)) {
        failures.push(`${relativePath}: ${className}`);
      }
    }
  }

  assert.deepEqual(failures, []);
});
