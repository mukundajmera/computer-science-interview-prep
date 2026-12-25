import { buildRegistry } from "@/content/registry";
import { ContentList } from "@/components/content/ContentList";
import { PageHeader } from "@/components/content/PageHeader";
import { hubMetadata } from "@/lib/page-metadata";

export const metadata = hubMetadata("/genai/hld");

export default function GenAIHLDPage() {
  const { genaiHLD } = buildRegistry();

  return (
    <div data-pagefind-body="">
      <PageHeader title="🤖 GenAI HLD Systems" description="High-level design case studies for GenAI systems" />
      <ContentList items={genaiHLD} />
    </div>
  );
}
