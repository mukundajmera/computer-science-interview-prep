import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";
import { fileURLToPath } from "node:url";

function readSource(relativePath) {
  return fs.readFileSync(fileURLToPath(new URL(relativePath, import.meta.url)), "utf-8");
}

function parseThemeVars(css, selector) {
  const block = css.match(new RegExp(selector.replace(".", "\\.") + "\\s*\\{([^}]*)\\}"));
  assert.ok(block, `missing ${selector} block`);
  const vars = {};
  for (const match of block[1].matchAll(/--([a-z-]+):\s*(#[0-9a-fA-F]{6})\s*;/g)) {
    vars[match[1]] = match[2].toLowerCase();
  }
  return vars;
}

function luminance(hex) {
  const [r, g, b] = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255);
  const channel = (c) => (c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4));
  return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);
}

function contrast(a, b) {
  const [hi, lo] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
}

test("body text, muted text and links meet WCAG AA in both themes", () => {
  const css = readSource("../src/app/globals.css");
  for (const selector of [":root", ".dark"]) {
    const vars = parseThemeVars(css, selector);
    for (const key of ["background", "foreground", "muted", "accent", "accent-foreground"]) {
      assert.ok(vars[key], `${selector} is missing --${key}`);
    }
    const pairs = [
      ["foreground", "background"],
      ["muted", "background"],
      ["accent", "background"],
      ["accent-foreground", "accent"],
    ];
    for (const [fg, bg] of pairs) {
      const ratio = contrast(vars[fg], vars[bg]);
      assert.ok(
        ratio >= 4.5,
        `${selector}: ${fg} on ${bg} has contrast ${ratio.toFixed(2)} (< 4.5)`
      );
    }
  }
});

test("dark mode is class-based and the body follows the tokens", () => {
  const config = readSource("../tailwind.config.ts");
  assert.match(config, /darkMode:\s*"class"/);
  assert.match(config, /muted:\s*"var\(--muted\)"/);
  assert.match(config, /surface:\s*"var\(--surface\)"/);

  const css = readSource("../src/app/globals.css");
  assert.doesNotMatch(css, /@apply bg-white text-gray-900/);
  assert.match(css, /background-color:\s*var\(--background\)/);
  assert.match(css, /color:\s*var\(--foreground\)/);
});

test("the theme class is set before first paint from localStorage", () => {
  const source = readSource("../src/app/layout.tsx");
  assert.match(source, /next\/script/);
  assert.match(source, /beforeInteractive/);
  assert.match(source, /sdp-theme/);
  assert.match(source, /classList\.add\("dark"\)/);
});

test("the theme toggle cycles light, dark and system, wrapped for storage failure", () => {
  const source = readSource("../src/components/layout/ThemeToggle.tsx");
  assert.match(source, /"light"\s*\|\s*"dark"\s*\|\s*"system"/);
  assert.match(source, /localStorage\.setItem/);
  assert.match(source, /catch/);
  assert.match(source, /prefers-color-scheme: dark/);
  assert.match(source, /classList\.toggle\("dark"/);
  assert.match(source, /aria-label/);

  const shell = readSource("../src/components/layout/AppShell.tsx");
  assert.match(shell, /<ThemeToggle \/>/);
});

test("shell, nav, search and cards follow the tokens", () => {
  const appShell = readSource("../src/components/layout/AppShell.tsx");
  assert.match(appShell, /bg-background\/95/);
  assert.doesNotMatch(appShell, /bg-white/);

  const searchBox = readSource("../src/components/layout/SearchBox.tsx");
  assert.match(searchBox, /bg-background/);
  assert.doesNotMatch(searchBox, /bg-white/);

  const contentList = readSource("../src/components/content/ContentList.tsx");
  assert.doesNotMatch(contentList, /text-gray-/);
  assert.match(contentList, /text-muted/);
});
