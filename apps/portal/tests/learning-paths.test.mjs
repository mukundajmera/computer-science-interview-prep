import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const read = (p) => fs.readFileSync(new URL(p, import.meta.url), "utf-8");

test("every level assessment result links to its learning-path card", () => {
  const assessment = read("../src/components/start/level-assessment.tsx");
  const page = read("../src/app/learning-paths/page.tsx");
  const data = read("../src/components/learning-paths/LearningPathData.ts");
  const levels = [...assessment.match(/type Level = ([^;]+);/)[1].matchAll(/"([^"]+)"/g)]
    .map((match) => match[1]);
  const pathIds = [...data.matchAll(/^\s{4}id: "([a-z]+)",\s*$/gm)]
    .map((match) => match[1]);

  for (const level of levels) {
    const id = level.toLowerCase();
    assert.ok(pathIds.includes(id), `${level} has a learning path`);

    const caseStart = assessment.indexOf(`case "${level}":`);
    assert.notEqual(caseStart, -1, `${level} has a recommendation`);
    const nextCase = assessment.indexOf("case ", caseStart + 1);
    const recommendation = assessment.slice(caseStart, nextCase === -1 ? undefined : nextCase);
    assert.ok(
      recommendation.includes(`href: "/learning-paths/#${id}"`),
      `${level} recommendation links to its learning path`
    );
  }

  assert.match(page, /<div key=\{path\.id\} id=\{path\.id\}>/);
});
