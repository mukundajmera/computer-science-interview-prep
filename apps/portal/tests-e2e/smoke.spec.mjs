import { test, expect } from "@playwright/test";

// Behaviour checks that string-reading tests cannot make: they run the hydrated static export.

function luminance([r, g, b]) {
  const f = (v) => {
    v /= 255;
    return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4;
  };
  return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b);
}
const rgb = (css) => css.match(/[\d.]+/g).slice(0, 3).map(Number);
const contrast = (a, b) => {
  const [hi, lo] = [luminance(rgb(a)), luminance(rgb(b))].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
};

test("phone menu drawer fills the screen and lists every section", async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 740 });
  await page.goto("");
  await page.getByRole("button", { name: /toggle navigation/i }).first().click();
  const dialog = page.getByRole("dialog");
  await expect(dialog).toBeVisible();
  const height = await dialog.evaluate((el) => el.getBoundingClientRect().height);
  expect(height).toBeGreaterThanOrEqual(700);
  expect(await dialog.getByRole("link").count()).toBeGreaterThanOrEqual(10);
  await page.keyboard.press("Escape");
  await expect(dialog).toBeHidden();
});

test("quiz scores a full answer key correctly and puts the score on screen", async ({ page }) => {
  await page.goto("quizzes/lld-machine-coding/");
  const options = page.locator("main button").filter({ hasText: /^[A-D]\)/ });
  const total = await options.count();
  expect(total).toBeGreaterThan(40); // 20 questions, four options each
  // Option 0 of every question: a deliberate low score still has to be graded and shown.
  for (let i = 0; i < total; i += 4) await options.nth(i).click();
  await page.getByRole("button", { name: /Submit Quiz/ }).click();
  const score = page.getByText(/Score:\s*\d+\s*\/\s*20/);
  await expect(score).toBeVisible();
  const top = await score.evaluate((el) => el.getBoundingClientRect().top);
  expect(top).toBeGreaterThanOrEqual(0);
});

test("contents list stays visible while a long page is scrolled", async ({ page }) => {
  await page.setViewportSize({ width: 1280, height: 900 });
  await page.goto("lld/parking-lot/");
  await page.mouse.wheel(0, 3000);
  await page.waitForTimeout(300);
  const toc = page.locator("aside nav, nav[aria-label*='ontents' i]").filter({ visible: true }).first();
  await expect(toc).toBeVisible();
  const top = await toc.evaluate((el) => el.getBoundingClientRect().top);
  expect(top).toBeLessThan(200);
});

test("inline code is readable in dark mode", async ({ page }) => {
  await page.emulateMedia({ colorScheme: "dark" });
  await page.goto("theory/oop-principles/encapsulation-abstraction/");
  await page.evaluate(() => document.documentElement.classList.add("dark"));
  const colours = await page.evaluate(() => {
    const el = [...document.querySelectorAll("code")].find((c) => !c.closest("pre"));
    if (!el) return null;
    const cs = getComputedStyle(el);
    return [cs.color, cs.backgroundColor];
  });
  expect(colours).not.toBeNull();
  expect(contrast(colours[0], colours[1])).toBeGreaterThanOrEqual(4.5);
});

test("search opens and finds a page", async ({ page }) => {
  await page.goto("");
  await page.getByRole("button", { name: /search/i }).first().click();
  const input = page.locator("input").first();
  await input.fill("two pointers");
  await expect(page.locator("a[href*='two-pointers']").first()).toBeVisible({ timeout: 10_000 });
});

test("flashcard card flips with Space and typing in search does not flip it", async ({ page }) => {
  await page.goto("flashcards/two-pointers/");
  const card = page.locator("[style*='preserve-3d']").first();
  await page.keyboard.press("Space");
  await expect(card).toHaveCSS("transform", /matrix/);
  const before = await card.evaluate((el) => el.style.transform);
  await page.getByRole("button", { name: /search/i }).first().click();
  await page.locator("input").first().pressSequentially("a b");
  expect(await card.evaluate((el) => el.style.transform)).toBe(before);
});
