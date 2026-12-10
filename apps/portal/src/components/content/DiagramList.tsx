import type { Diagram } from "@/content/diagrams";
import { MermaidBlock } from "@/components/content/MermaidBlock";

/**
 * Mermaid diagrams for an article. Each one is a `<pre><code class="language-mermaid">`
 * block in the static HTML (readable without scripts); the Mermaid enhancer turns it
 * into an SVG after load, as for diagrams inside Markdown. The wrapper id is what links
 * in the article's Markdown point to.
 */
export function DiagramList({ diagrams }: { diagrams: Pick<Diagram, "id" | "title" | "source">[] }) {
  if (diagrams.length === 0) return null;
  return (
    <MermaidBlock>
      <div className="space-y-8">
        {diagrams.map((d) => (
          <div key={d.id} id={d.id} className="scroll-mt-20">
            <h3 className="mb-2 text-base font-semibold text-gray-700 dark:text-gray-200">{d.title}</h3>
            <pre>
              <code className="language-mermaid">{d.source}</code>
            </pre>
          </div>
        ))}
      </div>
    </MermaidBlock>
  );
}
