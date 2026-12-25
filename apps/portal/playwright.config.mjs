import { defineConfig, devices } from "@playwright/test";

const PORT = Number(process.env.E2E_PORT ?? 4173);
const BASE = "/computer-science-interview-prep";

// Runs against the static export. Build first: GITHUB_PAGES=true npm run build.
// Set E2E_BROWSERS=chromium,firefox,webkit to choose engines (default: chromium).
const engines = (process.env.E2E_BROWSERS ?? "chromium").split(",").map((s) => s.trim());
const devicesByName = {
  chromium: devices["Desktop Chrome"],
  firefox: devices["Desktop Firefox"],
  webkit: devices["Desktop Safari"],
};

export default defineConfig({
  testDir: "./tests-e2e",
  timeout: 30_000,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? "github" : "list",
  use: { baseURL: `http://127.0.0.1:${PORT}${BASE}/`, trace: "off" },
  projects: engines.map((name) => ({ name, use: devicesByName[name] })),
  webServer: {
    command: "node scripts/serve-static.mjs",
    env: { PORT: String(PORT) },
    url: `http://127.0.0.1:${PORT}${BASE}/`,
    reuseExistingServer: !process.env.CI,
  },
});
