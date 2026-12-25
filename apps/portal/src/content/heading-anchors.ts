/**
 * Reading-layout pass for article pages (SITE-03).
 *
 * The Markdown pipeline emits attribute-free headings (`remark-rehype` drops
 * raw HTML, so every heading in the output came from `#` syntax), which lets
 * this module add anchor ids, anchor links and table scroll boxes as a pure
 * string pass over already-sanitised HTML. A heading that already carries an id
 * is skipped, so the pass is idempotent. Keeping the pass page-scoped is the
 * point: an article renders several Markdown files, and ids must stay unique
 * across all of them, not just within one file.
 *
 * No imports on purpose — the pass is dependency-free so it can be unit tested
 * by transpiling this file alone (see tests/site-reading-layout.test.mjs).
 */

/** One heading of a rendered article, in document order. */
export interface ArticleHeading {
  id: string;
  text: string;
  level: number;
}

/** Shape of a rendered Markdown section (structurally `MarkdownSection`). */
export interface ArticleSection {
  label?: string;
  id?: string;
  html: string;
  headings?: ArticleHeading[];
}

/** One top-level group in the on-page contents list. */
export interface TocGroup {
  id: string;
  text: string;
  items: ArticleHeading[];
}

/** Options for {@link buildArticleOutline}. */
export interface ArticleOutlineOptions {
  /**
   * Demote Markdown headings one level (`h1` to `h2`, `h6` stays `h6`) when the
   * enclosing page prints its own `h1`. Defaults to `true`.
   */
  demote?: boolean;
  /** Ids already claimed by non-Markdown sections (such as `#code` and `#page-diagrams`). */
  reservedIds?: readonly string[];
}

/** Sections with anchors applied, plus the headings collected across them. */
export interface ArticleOutline {
  sections: ArticleSection[];
  moreSections: ArticleSection[];
  headings: ArticleHeading[];
}

export const ANCHOR_CLASS = "heading-anchor";
export const TABLE_BOX_CLASS = "table-scroll";

/** Minimum h2/h3 headings before the on-page contents list is worth showing. */
export const MIN_TOC_HEADINGS = 3;

const HEADING_PATTERN = /<h([1-6])((?:\s[^>]*)?)>([\s\S]*?)<\/h\1>/g;

const ESCAPED_ENTITIES: Record<string, string> = {
  "&amp;": "&",
  "&lt;": "<",
  "&gt;": ">",
  "&quot;": '"',
  "&#39;": "'",
  "&#x27;": "'",
  "&#x26;": "&",
  "&#x3C;": "<",
  "&nbsp;": " ",
};

const KATEX_OPEN = '<span class="katex">';

/**
 * KaTeX writes every formula three times: MathML tokens, the TeX source in an
 * <annotation>, and the visual spans. Keep only the MathML tokens, so a heading
 * like "$100\\text{PB}$" reads "100PB" instead of leaking its TeX source.
 */
function collapseKatex(html: string): string {
  let out = html;
  let start = out.indexOf(KATEX_OPEN);
  while (start !== -1) {
    const spanTags = /<(\/?)span\b[^>]*>/g;
    spanTags.lastIndex = start;
    let depth = 0;
    let end = out.length;
    for (let tag = spanTags.exec(out); tag; tag = spanTags.exec(out)) {
      depth += tag[1] ? -1 : 1;
      if (depth === 0) {
        end = spanTags.lastIndex;
        break;
      }
    }
    const math = /<math[\s\S]*?<\/math>/.exec(out.slice(start, end))?.[0] ?? "";
    const tokens = math
      .replace(/<annotation[\s\S]*?<\/annotation>/g, "")
      .replace(/<[^>]*>/g, "");
    out = out.slice(0, start) + tokens + out.slice(end);
    start = out.indexOf(KATEX_OPEN);
  }
  return out;
}

/** Heading markup into the plain text used for the slug and the contents list. */
export function headingPlainText(inlineHtml: string): string {
  const withoutTags = collapseKatex(inlineHtml).replace(/<[^>]*>/g, " ");
  const decoded = withoutTags.replace(
    /&(?:amp|lt|gt|quot|nbsp|#39|#x27|#x26|#x3C);/g,
    (entity) => ESCAPED_ENTITIES[entity] ?? entity
  );
  return decoded.replace(/\s+/g, " ").trim();
}

/**
 * GitHub-flavoured slug written by hand: lowercase, punctuation dropped,
 * whitespace collapsed into single hyphens. Emoji and other non-letter,
 * non-digit characters become word breaks, so "📊 Scoring Rubric" slugs to
 * "scoring-rubric".
 */
export function slugifyHeading(text: string): string {
  return text
    .toLowerCase()
    .replace(/['\u2018\u2019\u201B\u02BC]/g, "")
    .replace(/[\u2010-\u2015\u2212]/g, "-")
    .replace(/[^a-z0-9\u00C0-\u024F\s_-]/g, " ")
    .replace(/[_\s]+/g, "-")
    .replace(/-{2,}/g, "-")
    .replace(/^-+|-+$/g, "");
}

function uniqueHeadingId(text: string, used: Record<string, boolean>): string {
  const root = slugifyHeading(text) || "heading";
  if (!used[root]) {
    used[root] = true;
    return root;
  }
  let suffix = 1;
  while (used[`${root}-${suffix}`]) {
    suffix += 1;
  }
  const id = `${root}-${suffix}`;
  used[id] = true;
  return id;
}

function anchorMarkup(id: string): string {
  return (
    `<a class="${ANCHOR_CLASS}" href="#${id}" aria-label="Link to this section">#</a>`
  );
}

/**
 * Moves every heading in rendered Markdown one level down (h1 to h2, h6 stays
 * h6) for pages that print their own h1 and do not go through
 * buildArticleOutline. Run it once, on HTML straight from the Markdown renderer.
 */
export function demoteHeadings(html: string): string {
  return html.replace(
    /<(\/?)h([1-6])(?=[\s>])/g,
    (_match: string, slash: string, level: string) =>
      `<${slash}h${Math.min(Number(level) + 1, 6)}`
  );
}

/** Gives every wide table its own horizontally scrolling box. */
export function wrapWideTables(html: string): string {
  if (html.indexOf(`class="${TABLE_BOX_CLASS}"`) !== -1) {
    return html;
  }
  return html
    .replace(/<table(\s[^>]*)?>/g, `<div class="${TABLE_BOX_CLASS}"><table$1>`)
    .replace(/<\/table>/g, "</table></div>");
}

function annotateSections(
  sections: readonly ArticleSection[],
  used: Record<string, boolean>,
  headings: ArticleHeading[],
  demote: boolean
): ArticleSection[] {
  return sections.map((section) => {
    const sectionId =
      section.id ??
      (section.label ? uniqueHeadingId(section.label, used) : undefined);
    const sectionHeadings: ArticleHeading[] = [];
    const html = section.html.replace(
      HEADING_PATTERN,
      (
        match: string,
        levelText: string,
        attributes: string,
        innerHtml: string
      ) => {
        // Already anchored: leave it alone so a second pass changes nothing.
        if (/(?:^|\s)id=/.test(attributes)) {
          return match;
        }
        // When the page prints its own h1, Markdown headings sit one level
        // lower (a "#" title becomes h2, "##" becomes h3, h6 stays h6).
        const rawLevel = Number(levelText);
        const level = demote ? Math.min(rawLevel + 1, 6) : rawLevel;
        const text = headingPlainText(innerHtml);
        const id = uniqueHeadingId(text, used);
        const heading = { id, text, level };
        headings.push(heading);
        sectionHeadings.push(heading);
        return `<h${level}${attributes} id="${id}">${innerHtml}${anchorMarkup(
          id
        )}</h${level}>`;
      }
    );
    const labeled: ArticleSection = {
      html: wrapWideTables(html),
      headings: sectionHeadings,
    };
    if (section.label !== undefined) {
      labeled.label = section.label;
    }
    if (sectionId !== undefined) {
      labeled.id = sectionId;
    }
    return labeled;
  });
}

/**
 * Adds heading ids, heading anchor links and table scroll boxes to every
 * section of one article page. Headings are numbered in document order and ids
 * are unique across both the main and the "more" sections, so contents links
 * and anchor links always resolve inside the same page.
 */
export function buildArticleOutline(
  sections: readonly ArticleSection[],
  moreSections: readonly ArticleSection[] = [],
  options: ArticleOutlineOptions = {}
): ArticleOutline {
  const demote = options.demote ?? true;
  const used: Record<string, boolean> = {};
  for (const id of options.reservedIds ?? []) {
    used[id] = true;
  }
  const headings: ArticleHeading[] = [];
  return {
    sections: annotateSections(sections, used, headings, demote),
    moreSections: annotateSections(moreSections, used, headings, demote),
    headings,
  };
}

/**
 * Headings that belong in the contents list: the Markdown "##" and "###"
 * headings, which are h3 and h4 once the Markdown "#" title is demoted to h2.
 */
export function selectTocHeadings(
  headings: readonly ArticleHeading[]
): ArticleHeading[] {
  return headings.filter(
    (heading) => heading.level === 3 || heading.level === 4
  );
}

/**
 * Groups TOC headings under their document section, followed by Diagrams and
 * Code entries when present. Unlabelled sections emit a group with empty
 * `id`/`text` so single-document pages keep a flat list.
 */
export function buildTocGroups(
  outline: ArticleOutline,
  options: { hasDiagrams?: boolean; hasCode?: boolean } = {}
): TocGroup[] {
  const groups: TocGroup[] = [];
  for (const section of [...outline.sections, ...outline.moreSections]) {
    const items = selectTocHeadings(section.headings ?? []);
    if (section.label && section.id) {
      groups.push({ id: section.id, text: section.label, items });
    } else if (items.length > 0) {
      groups.push({ id: "", text: "", items });
    }
  }
  if (options.hasDiagrams) {
    groups.push({ id: "page-diagrams", text: "Diagrams", items: [] });
  }
  if (options.hasCode) {
    groups.push({ id: "code", text: "Code", items: [] });
  }
  return groups;
}
