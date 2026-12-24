import assert from "node:assert/strict";
import fs from "node:fs";
import { fileURLToPath } from "node:url";

const outDir = fileURLToPath(new URL("../out/", import.meta.url));

export function assertExportRequired(exportDir = outDir) {
  if (process.env.PORTAL_REQUIRE_EXPORT === "1") {
    assert.ok(fs.existsSync(exportDir), "apps/portal/out is required for export checks");
  }
}

assertExportRequired();
