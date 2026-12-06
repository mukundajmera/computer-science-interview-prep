/**
 * Level of each LLD and HLD project page, keyed by project folder.
 *
 * Levels follow docs/backlog/site-audit/LEVEL-RUBRIC.md and come from the
 * per-page level proposals in docs/audit/site-audit-2026-12-05/<section>/P1-*.md.
 * Projects the audit did not rate keep the level the portal showed before and are
 * marked "unrated". A project missing here falls back to "intermediate" and
 * fails tests/site-unit-levels.test.mjs.
 */
import type { Difficulty } from "./types";

export const LLD_PROJECT_LEVELS: Readonly<Record<string, Difficulty>> = {
  "ad-click-aggregator": "advanced",
  "amazon-locker": "intermediate",
  "api-gateway": "advanced",
  "api-gateway-middleware": "intermediate",
  "atm-system": "intermediate",
  "car-rental": "intermediate",
  "chess-game": "intermediate",
  "circuit-breaker": "advanced",
  "circuit-breaker-engine": "intermediate",
  "connect-four": "beginner",
  "deck-of-cards": "beginner",
  "distributed-counter": "intermediate",
  "dynamic-config-feature-flag": "intermediate",
  "dynamic-config-service": "advanced",
  "elevator-system": "intermediate",
  "event-bus-pubsub-broker": "advanced",
  "file-system": "advanced",
  "finite-state-machine": "intermediate",
  "food-delivery-platform": "intermediate",
  "food-delivery-system": "intermediate",
  "hotel-management-system": "intermediate",
  "hotel-reservation": "intermediate",
  "in-memory-event-bus": "intermediate",
  "instagram-core": "advanced",
  "inventory-management": "intermediate",
  "job-scheduler": "advanced",
  "key-value-store-lsm": "advanced",
  "library-management": "intermediate",
  "linkedin-connection": "advanced",
  "live-comments": "advanced",
  "logging-framework": "intermediate",
  "lru-cache": "advanced",
  "market-alert-engine": "advanced",
  "meeting-room-scheduler": "intermediate",
  "message-queue": "advanced",
  "movie-ticket-booking": "intermediate",
  "multi-policy-cache": "advanced",
  "notification-service": "advanced",
  "online-auction": "advanced",
  "online-code-judge": "intermediate",
  "online-shopping-cart": "intermediate",
  "parking-lot": "intermediate",
  "payment-gateway-router": "advanced",
  "payment-system": "advanced",
  "price-tracking-service": "advanced",
  "rate-limiter": "advanced",
  "restaurant-management": "intermediate",
  "ride-sharing-system": "advanced", // unrated
  "rideshare-matching-engine": "intermediate", // unrated
  "snake-and-ladder": "beginner", // unrated
  "social-post-search": "advanced", // unrated
  splitwise: "advanced", // unrated
  "stack-overflow": "advanced", // unrated
  "task-planner": "intermediate", // unrated
  "text-editor": "intermediate", // unrated
  "tic-tac-toe": "intermediate",
  "unix-vfs": "intermediate",
  "vending-machine": "intermediate",
  "web-crawler": "advanced",
  "webhook-dispatcher": "advanced",
  "youtube-top-k": "advanced",
};

export const HLD_PROJECT_LEVELS: Readonly<Record<string, Difficulty>> = {
  "ad-click-aggregator": "advanced",
  "api-gateway": "advanced",
  "bot-detection": "advanced",
  "bot-detection-platform": "advanced",
  "brokerage-platform": "advanced",
  "chat-service": "advanced",
  "collaborative-doc-editor": "advanced",
  "content-delivery-network": "advanced",
  "content-moderation": "advanced",
  "content-moderation-platform": "advanced",
  "digital-wallet": "advanced",
  "distributed-cache": "advanced",
  "distributed-cloud-storage-s3": "advanced",
  "distributed-email-service": "advanced",
  "distributed-lock": "advanced",
  "distributed-object-storage": "advanced",
  "distributed-tracing": "advanced",
  "distributed-tracing-system": "advanced",
  "distributed-unique-id-snowflake": "advanced",
  "distributed-workflow-orchestrator": "advanced",
  "ecommerce-backend": "advanced",
  "file-storage": "advanced",
  "google-maps": "advanced",
  "job-scheduler": "advanced",
  "kafka-distributed-broker": "advanced",
  "key-value-store": "advanced",
  "live-comments": "advanced",
  "live-video-streaming-pipeline": "advanced",
  "metrics-monitoring": "advanced",
  "multi-region-active-active": "advanced",
  "nearby-friends": "advanced",
  "news-feed": "advanced",
  "notification-service": "advanced",
  "online-auction": "advanced",
  pastebin: "intermediate",
  "payment-system": "advanced",
  "price-tracking-service": "advanced",
  "proximity-service-yelp": "advanced",
  "quick-commerce-delivery": "advanced",
  "realtime-gaming-leaderboard": "advanced",
  "realtime-metrics-platform": "advanced",
  "ride-sharing": "advanced",
  "search-autocomplete": "intermediate",
  "social-graph-engine-tao": "advanced",
  "social-post-search": "advanced",
  "stock-exchange-matching-engine": "advanced",
  "ticketing-platform": "advanced",
  "typeahead-autocomplete": "advanced",
  "unique-id-generator": "advanced",
  "url-shortener": "intermediate",
  "video-recommendations": "advanced",
  "video-streaming": "advanced",
  "web-crawler": "advanced",
};

/** Level for a project folder; "intermediate" when the folder is not listed. */
export function projectLevel(
  section: "lld" | "hld",
  folder: string
): Difficulty {
  const map = section === "lld" ? LLD_PROJECT_LEVELS : HLD_PROJECT_LEVELS;
  return map[folder] ?? "intermediate";
}
