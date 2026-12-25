import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const portalRoot = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const read = (relativePath) =>
  fs.readFileSync(path.join(portalRoot, relativePath), "utf-8");

test("HLD registry and page wire Code Walkthrough and Capacity documents", () => {
  const types = read("src/content/types.ts");
  const hldType = types.slice(
    types.indexOf("export interface HLDProject"),
    types.indexOf("/** GenAI concept")
  );
  assert.match(hldType, /walkthrough: string \| null;/);
  assert.match(hldType, /capacity: string \| null;/);

  const registry = read("src/content/registry.ts");
  const hldRegistry = registry.slice(
    registry.indexOf("// --- 04-hld-projects ---"),
    registry.indexOf("// --- 06-genai-systems/00-concepts ---")
  );
  assert.match(hldRegistry, /walkthrough(?::| =) checkDoc\(base, "CODE-WALKTHROUGH\.md"\)/);
  assert.match(hldRegistry, /capacity(?::| =) checkDoc\(base, "CAPACITY\.md"\)/);

  const page = read("src/app/hld/[project]/page.tsx");
  assert.match(page, /key: "walkthrough", label: "Code Walkthrough"/);
  assert.match(page, /key: "capacity", label: "Capacity"/);

  const resourceLinks = read("src/content/resource-links.ts");
  const hldDocs = resourceLinks.slice(
    resourceLinks.indexOf("const HLD_PROJECT_DOCS"),
    resourceLinks.indexOf("const HLD_CONCEPT_DOCS")
  );
  assert.match(hldDocs, /"CAPACITY"/);
});
