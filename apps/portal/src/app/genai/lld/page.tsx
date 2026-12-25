import { buildRegistry } from "@/content/registry";
import { ContentList } from "@/components/content/ContentList";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/genai/lld");

export default function GenAILLDPage() {
  const { genaiLLD } = buildRegistry();

  return (
    <div data-pagefind-body="">
      <PageHeader title="🤖 GenAI LLD Components" description="Low-level design components for GenAI systems" />
      <ContentList items={genaiLLD} />
    </div>
  );
}
