import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { ContentList } from "@/components/content/ContentList";
import { ContentSection } from "@/components/content/ContentSection";
import { PageHeader } from "@/components/content/PageHeader";
import {
  getResourceCategory,
  listResourceCategories,
  listResourceEntries,
} from "@/content/resources";
import { categoryNav } from "@/content/resource-nav";
import { SiblingNav } from "@/components/content/SiblingNav";
import { pageMetadata } from "@/lib/page-metadata";
import { resourceCategoryMeta } from "@/lib/route-titles";

interface Props {
  params: {
    category: string;
  };
}

export function generateStaticParams() {
  return listResourceCategories().map((category) => ({
    category: category.slug,
  }));
}

export function generateMetadata({ params }: Props): Metadata {
  const category = getResourceCategory(params.category);
  if (!category) return {};
  return pageMetadata(`/resources/${params.category}`, resourceCategoryMeta(category.label, category.description));
}


export default function ResourceCategoryPage({ params }: Props) {
  const category = getResourceCategory(params.category);
  if (!category) notFound();

  const items = listResourceEntries().filter(
    (resource) => resource.categorySlug === category.slug
  );

  const nav = categoryNav(listResourceCategories(), category.slug);

  return (
    <div data-pagefind-body="">
      <PageHeader title={category.label} description={category.description} />

      <ContentSection>
        <ContentList items={items} />
      </ContentSection>
      <SiblingNav
        kind="category"
        prev={nav.prev}
        next={nav.next}
        backHref="/resources"
        backLabel="All resources"
      />
    </div>
  );
}
