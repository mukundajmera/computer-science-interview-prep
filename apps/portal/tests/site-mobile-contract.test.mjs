import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

function readSource(relativePath) {
  return fs.readFileSync(fileURLToPath(new URL(relativePath, import.meta.url)), "utf-8");
}

function listLayoutFiles() {
  const layoutDir = fileURLToPath(new URL("../src/components/layout", import.meta.url));
  return fs
    .readdirSync(layoutDir)
    .filter((name) => name.endsWith(".tsx"))
    .sort()
    .map((name) => ({
      name,
      source: fs.readFileSync(path.join(layoutDir, name), "utf-8"),
    }));
}

/**
 * Extracts JSX opening tags (e.g. `<button ...>`, `<Link ...>`, `<a ...>`)
 * while respecting `{...}` expression braces (such as `=>` in arrow handlers)
 * and quoted attribute strings.
 */
function extractJsxOpeningTags(source, tagNames) {
  const tags = [];
  const prefixPattern = new RegExp(`^<(?:${tagNames.join("|")})(?=[\\s>/])`);

  for (let i = 0; i < source.length; i += 1) {
    if (source[i] !== "<") continue;
    const slice = source.slice(i);
    if (!prefixPattern.test(slice)) continue;

    let braceDepth = 0;
    let quote = null;
    let end = -1;

    for (let j = i + 1; j < source.length; j += 1) {
      const ch = source[j];
      const prev = source[j - 1];

      if (quote) {
        if (ch === quote && prev !== "\\") {
          quote = null;
        }
        continue;
      }

      if (ch === '"' || ch === "'" || ch === "`") {
        quote = ch;
        continue;
      }

      if (ch === "{") {
        braceDepth += 1;
        continue;
      }

      if (ch === "}") {
        if (braceDepth > 0) braceDepth -= 1;
        continue;
      }

      if (ch === ">" && braceDepth === 0) {
        end = j;
        break;
      }
    }

    if (end !== -1) {
      tags.push(source.slice(i, end + 1));
      i = end;
    }
  }

  return tags;
}

const TAP_TARGET_44_RE = /\b(?:min-h-11|h-11|min-h-\[44px\]|h-\[44px\]|size-11)\b/;

test("every <button>, <Link>, and <a> in layout components meets 44px minimum tap target", () => {
  const layoutFiles = listLayoutFiles();
  assert.ok(layoutFiles.length > 0, "Expected layout components to exist");

  for (const { name, source } of layoutFiles) {
    const tags = extractJsxOpeningTags(source, ["button", "Link", "a"]);
    for (const tag of tags) {
      assert.match(
        tag,
        TAP_TARGET_44_RE,
        `${name} has interactive element without 44px minimum target: ${tag}`
      );
    }
  }
});

test("layout components contain no fixed width classes above 360px", () => {
  const layoutFiles = listLayoutFiles();

  for (const { name, source } of layoutFiles) {
    assert.doesNotMatch(
      source,
      /\b(?:min-)?w-96\b/,
      `${name} should not use fixed w-96 (384px > 360px)`
    );

    const pxMatches = Array.from(source.matchAll(/\b(?:min-)?w-\[(\d+(?:\.\d+)?)px\]/g));
    for (const match of pxMatches) {
      const px = Number(match[1]);
      assert.ok(
        px <= 360,
        `${name} uses fixed width ${match[0]} (> 360px)`
      );
    }

    const remMatches = Array.from(source.matchAll(/\b(?:min-)?w-\[(\d+(?:\.\d+)?)rem\]/g));
    for (const match of remMatches) {
      const px = Number(match[1]) * 16;
      assert.ok(
        px <= 360,
        `${name} uses fixed width ${match[0]} (${px}px > 360px)`
      );
    }
  }
});

test("AppShell clips horizontal overflow on main and MobileNav exposes utility routes", () => {
  const appShell = readSource("../src/components/layout/AppShell.tsx");
  assert.match(appShell, /<main[^>]*\bmin-w-0\b[^>]*\boverflow-x-clip\b/);

  const mobileNav = readSource("../src/components/layout/MobileNav.tsx");
  assert.match(mobileNav, /createPortal\(/);
  assert.match(mobileNav, /document\.body/);
  assert.match(mobileNav, /href="\/progress"/);
  assert.match(mobileNav, /href="\/flashcards"/);
  assert.match(mobileNav, /href="\/resources"/);
});

test("AppShell keeps header single-row across tablet/mobile widths and offsets sidebar by 61px", () => {
  const appShell = readSource("../src/components/layout/AppShell.tsx");
  const sectionNav = readSource("../src/components/layout/SectionNav.tsx");

  assert.match(appShell, /<UtilityNav\s*\/>/);
  for (const href of ["/progress", "/flashcards", "/resources"]) {
    assert.match(
      sectionNav,
      new RegExp(`href:\\s*"${href}"`),
      `Expected ${href} in UtilityNav`
    );
  }
  assert.match(sectionNav, /function UtilityNav[\s\S]*\bhidden md:inline-flex\b/);

  assert.match(appShell, /\bmin-w-11\b[^>]*>\s*<SearchBox\b/);
  assert.match(appShell, /<aside[^>]*\btop-\[61px\][^>]*\bh-\[calc\(100vh-61px\)\]/);

  const mobileNav = readSource("../src/components/layout/MobileNav.tsx");
  assert.match(mobileNav, /\bmd:hidden\b/);
});

test("AppShell footer provides source, licence, feedback, and browser-only progress links", () => {
  const appShell = readSource("../src/components/layout/AppShell.tsx");
  const footer = appShell.match(/<footer\b[\s\S]*?<\/footer>/)?.[0];
  assert.ok(footer, "Expected a footer inside the main content");
  assert.match(appShell, /<main[\s\S]*?\{children\}[\s\S]*?<footer/);
  assert.match(footer, /href="https:\/\/github\.com\/mukundajmera\/computer-science-interview-prep\/blob\/main\/LICENSE"/);
  assert.match(footer, /href="https:\/\/github\.com\/mukundajmera\/computer-science-interview-prep"/);
  assert.match(footer, /href="https:\/\/github\.com\/mukundajmera\/computer-science-interview-prep\/issues"/);
  assert.match(footer, /href="\/progress"/);
  assert.match(footer, /MIT License/);
  assert.match(footer, /Report a problem/);
  assert.match(footer, /Progress is saved only in this browser\./);

  const links = extractJsxOpeningTags(footer, ["Link", "a"]);
  assert.equal(links.length, 4, "Expected all four footer links");
  for (const link of links) {
    assert.match(link, /\binline-flex\b/);
    assert.match(link, /\bmin-h-11\b/);
    assert.match(link, /\bitems-center\b/);
  }
});

test("globals.css prevents horizontal page overflow and wraps tables and pre in scroll containers", () => {
  const css = readSource("../src/app/globals.css");

  assert.match(css, /html,\s*body\s*\{[^}]*overflow-x:\s*clip;/s);
  assert.match(css, /\.prose\s+table\s*\{[^}]*overflow-x:\s*auto;/s);
  assert.match(css, /\.table-scroll\s*\{[^}]*overflow-x:\s*auto;/s);
  assert.match(css, /\.prose\s+pre\s*\{[^}]*overflow-x:\s*auto;/s);
});
