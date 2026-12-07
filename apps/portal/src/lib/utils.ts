export { slugToTitle } from "@/lib/slug-title";

import { PORTAL_SECTIONS, type PortalSection } from "@/lib/sections";

export const SECTIONS = PORTAL_SECTIONS.map((section) => ({
  ...section,
  description: section.description.replace(/^\d+\s+/, ""),
}));

export type { PortalSection as SectionInfo };
