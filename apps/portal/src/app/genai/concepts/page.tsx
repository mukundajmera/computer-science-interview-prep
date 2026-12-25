import { buildRegistry } from "@/content/registry";
import { ContentList } from "@/components/content/ContentList";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/genai/concepts");

export default function GenAIConceptsPage() {
  const { genaiConcepts } = buildRegistry();

  return (
    <div data-pagefind-body="">
      <PageHeader title="🤖 GenAI Concepts" description="Core concepts for generative AI and LLM systems" />
      <ContentList items={genaiConcepts} />
    </div>
  );
}
