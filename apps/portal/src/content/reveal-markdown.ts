import {
  resolveRevealMarkdownPath,
  type ResolveRevealOptions,
} from "./safe-content";

export interface RevealMarkdownDependencies extends ResolveRevealOptions {
  loadFile: (relativePath: string) => string | null;
  renderMarkdown: (
    markdown: string,
    relativePath: string
  ) => Promise<{ html: string }>;
}

const POINTER_MAX_WORDS = 80;
const STRONG_ANSWER_LINK = /\]\(([^)\s]*STRONG-ANSWER\.md)\)/g;
const STRONG_ANSWER_TARGET = /^02-lld-projects\/[a-z0-9-]+\/STRONG-ANSWER\.md$/;

/**
 * A solutions/ file that only points the reader at a project's STRONG-ANSWER.md
 * (under 80 words, exactly one such link) is a pointer stub. The reveal shows the
 * answer itself, so the learner is not sent out of the interview flow.
 * Returns the repo-relative target path, or null for a normal solution file.
 */
export function pointerStubTarget(raw: string, relativePath: string): string | null {
  if (raw.trim().split(/\s+/).length >= POINTER_MAX_WORDS) return null;
  const links = Array.from(raw.matchAll(STRONG_ANSWER_LINK));
  if (links.length !== 1) return null;
  const dir = relativePath.split("/").slice(0, -1);
  const parts: string[] = [];
  for (const part of [...dir, ...links[0][1].split("/")]) {
    if (part === "" || part === ".") continue;
    if (part === "..") parts.pop();
    else parts.push(part);
  }
  const target = parts.join("/");
  return STRONG_ANSWER_TARGET.test(target) ? target : null;
}

export async function renderRevealMarkdown(
  request: unknown,
  dependencies: RevealMarkdownDependencies
): Promise<string | null> {
  const relativePath = resolveRevealMarkdownPath(request, dependencies);
  if (!relativePath) return null;

  const raw = dependencies.loadFile(relativePath);
  if (!raw) return null;

  const target = pointerStubTarget(raw, relativePath);
  const targetRaw = target ? dependencies.loadFile(target) : null;
  const { html } = targetRaw
    ? await dependencies.renderMarkdown(targetRaw, target as string)
    : await dependencies.renderMarkdown(raw, relativePath);
  return html;
}
