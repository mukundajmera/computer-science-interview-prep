
# Instagram Core LLD

## Problem Statement

Photo/video posting and feed composition for follow-graph timelines.

### Scope and users

The unit models the write path (create, delete and privacy changes for posts) and the read path (a feed for one user) of a photo and video app. Three kinds of user matter. A regular author has few followers. A celebrity author has so many followers that pushing each post to every follower is too slow. A viewer reads a feed page by page. Image processing, ranking by interest, comments and likes are not modelled in v2 and v3.

### Example scenarios

1. Ana follows Ben (a regular author). Ben posts twice. Ana opens her feed and sees both posts, newest first.
2. Ana follows Cy, whose follower count has reached the celebrity threshold. Cy's posts are not copied into Ana's list. They are merged in when Ana reads.
3. Ana unfollows Ben. Ben's posts must stop appearing in Ana's feed on the next read.

---

## Functional Requirements

1. Support core operations with clear request/response contracts.
2. Validate mutations and reject invalid transitions.
3. Provide read views for latest state and recent activity.

### Detail on each requirement

- Posting stores the media bytes through `MediaStorageGateway` (v2) and records a post with an author, a media key, a caption and a timestamp.
- A post can be deleted, and a deleted post must not appear in any feed.
- A user can follow and unfollow another user, and can mark their own account private. A private author's posts reach only that author and their followers.
- A feed read takes a user, an optional cursor and a limit. The cursor has the form `timestamp_postId`, and the page holds the posts strictly older than it.
- In v3 a post write carries an idempotency key and a region, and a repeated key within its window is refused.

## Non-Functional Requirements

1. Deterministic behavior for repeated requests (idempotency support in v3).
2. Thread-safe structure for concurrent access in scaled versions.
3. Extensible interfaces for alternate persistence/backing stores.

### Targets and constraints

- Feed pages must be stable: the same state and cursor give the same page, with no duplicate between pages.
- Fan-out cost should follow the follower count only for authors below the celebrity threshold (10 by default in the Python v2 `FollowGraphService`).
- A failed fan-out must not leave a half-published post. The v2 and v3 services roll the post back.
- Standard library only. Storage is in memory behind an interface, so a real store can replace it later.

### Out of scope

Ranking by interest, notifications, comments, likes in v2 and v3, hashtag search, media transcoding and cross-process coordination.

## Core Types

- `MediaPostService`
- `FollowGraphService`
- `FeedComposer`
- `MediaStorageGateway`

## Version Roadmap

- `v1-basic`: in-memory baseline.
- `v2-extended`: abstraction boundaries and richer query flows.
- `v3-optimized`: distributed-friendly interfaces and idempotency hooks.
