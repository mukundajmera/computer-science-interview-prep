import { resolveSiteUrl } from "../../site-config.mjs";

export const SOCIAL_IMAGE_PATH = "og-image.png";
export const SOCIAL_IMAGE_WIDTH = 1200;
export const SOCIAL_IMAGE_HEIGHT = 630;

/** Absolute URL of the shared preview image, so it follows the site URL and base path. */
export function socialImageUrl(): string {
  return `${resolveSiteUrl()}/${SOCIAL_IMAGE_PATH}`;
}

export function socialImages() {
  return [
    {
      url: socialImageUrl(),
      width: SOCIAL_IMAGE_WIDTH,
      height: SOCIAL_IMAGE_HEIGHT,
      alt: "System Design Prep",
    },
  ];
}
