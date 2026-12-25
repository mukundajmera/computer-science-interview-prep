import type { Metadata } from "next";
import { buildRegistry } from "@/content/registry";
import { slugToTitle } from "@/lib/utils";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import { listDirs } from "@/content/loader";
import { notFound } from "next/navigation";
import { pageMetadata } from "@/lib/page-metadata";
import { theoryAreaMeta } from "@/lib/route-titles";

interface Props {
  params: { topicArea: string };
}

export function generateStaticParams() {
  return listDirs("00-theory").map((area) => ({ topicArea: area }));
}

export function generateMetadata({ params }: Props): Metadata {
  return pageMetadata(`/theory/${params.topicArea}`, theoryAreaMeta(slugToTitle(params.topicArea)));
}


export default function TopicAreaPage({ params }: Props) {
  const { theory } = buildRegistry();
  const articles = theory.filter((a) => a.topicArea === params.topicArea);
  if (articles.length === 0) notFound();

  return (
    <div data-pagefind-body="">
      <PageHeader title={slugToTitle(params.topicArea)} />
      <ContentSection>
        <ContentList items={articles} columns="one" />
      </ContentSection>
    </div>
  );
}
