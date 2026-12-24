import { MermaidBlock } from "@/components/content/MermaidBlock";

/** Renders pre-processed HTML from markdown */
export function MarkdownRenderer({
  html,
  searchable = true,
}: {
  html: string;
  searchable?: boolean;
}) {
  return (
    <MermaidBlock>
      <article
        {...(searchable ? { "data-pagefind-body": "" } : {})}
        className="prose prose-slate max-w-[70ch] prose-headings:scroll-mt-20 prose-a:text-blue-600 dark:prose-a:text-blue-400 prose-code:rounded prose-code:bg-gray-100 dark:prose-code:bg-gray-800 prose-code:px-1 prose-code:py-0.5 prose-pre:bg-gray-900"
        dangerouslySetInnerHTML={{ __html: html }}
      />
    </MermaidBlock>
  );
}
