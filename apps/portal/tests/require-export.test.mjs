import assert from "node:assert/strict";
import test from "node:test";
import { assertExportRequired } from "./require-export.mjs";

test("required export guard rejects a missing static export", () => {
  const original = process.env.PORTAL_REQUIRE_EXPORT;
  process.env.PORTAL_REQUIRE_EXPORT = "1";

  try {
    assert.throws(() => assertExportRequired("/missing-portal-export"), /apps\/portal\/out is required/);
  } finally {
    if (original === undefined) delete process.env.PORTAL_REQUIRE_EXPORT;
    else process.env.PORTAL_REQUIRE_EXPORT = original;
  }
});

test("required export guard allows optional local test runs", () => {
  const original = process.env.PORTAL_REQUIRE_EXPORT;
  delete process.env.PORTAL_REQUIRE_EXPORT;

  try {
    assert.doesNotThrow(() => assertExportRequired());
  } finally {
    if (original !== undefined) process.env.PORTAL_REQUIRE_EXPORT = original;
  }
});
