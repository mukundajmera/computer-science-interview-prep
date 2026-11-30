# Problem Statement

Design a robust Notification Dispatcher. The system should manage multiple notification channels (Email, SMS, Push, Slack) and handle sending messages to users based on user preferences.

The exercise is a reliability problem wearing a routing problem's clothes: the interesting work is what happens when providers misbehave, queues fill, and users change their minds.

## Requirements

1. **Multi-channel Support:** The system should support sending notifications via Email, SMS, Push, and Slack.
2. **User Preference Matrix:** Users should be able to specify their preferred channel(s) for different types of notifications.
3. **Channel Rate Limits:** The system should respect rate limits for each channel to avoid being blocked by external providers.
4. **Priority Queues:** Notifications should be assigned priorities (e.g., HIGH, MEDIUM, LOW) and processed accordingly.
5. **Retry with Exponential Backoff:** Failed notifications should be retried using exponential backoff to handle transient failures.

## Acceptance criteria
1. Same event/recipient/channel idempotency key produces at most one recorded delivery intent; routing/preference/unsubscribe priorities are explicit.
2. Fake provider timeout/unknown outcome, retry, permanent failure, duplicate callback and bounded queue overflow preserve intent state without promising external exactly-once delivery.
3. Version-specific APIs and deterministic fixture inputs/expected outputs are fixed before implementation; no production/security promise is inferred.

## Clarifications Worth Asking Up Front
- What does "sent" mean when a provider times out: unknown outcome, retried, or failed? The acceptance criteria say the intent must survive the ambiguity.
- Does an unsubscribe win over an in-flight retry? Routing, preference, and unsubscribe priorities must be explicit.
- What happens when the queue is full: block, drop, or reject? Overflow records a failed intent rather than silently losing the notification.

## End-to-End Scenario
An ORDER update for user `u1` arrives with an idempotency key. The dispatcher records the intent once; a duplicate submission with the same key returns the existing intent instead of enqueueing twice.

The preference matrix routes ORDER notifications for `u1` to Push. The push provider rate-limits the first attempt, so the notification moves to the retry queue with a backoff delay, and a later attempt succeeds.

A provider callback then arrives twice reporting success; the second callback is a no-op because the intent is already terminal.

## Explicitly Out of Scope
- External exactly-once delivery: providers can retry and callbacks can duplicate, so the system promises at-most-one recorded intent, not at-most-one provider call.
- Real provider integrations: channels are fake/simulated so timeout, unknown outcome, and permanent failure are injectable.
- Durability across process restarts: the intent store and queues are in-memory proof sketches.

## Version Scope
- **v1**: synchronous dispatch to a channel picked directly.
- **v2**: priority queue and per-channel rate limiting.
- **v3**: user preference matrix, delayed retry queue with exponential backoff, idempotency and intent tracking per the acceptance criteria.

## How to Frame It in the Interview
Open with the intent store: one recorded delivery intent per (event, recipient, channel) key is the backbone every other component serves.

Then walk the pipeline in order: idempotency check, preference routing, priority queue, rate limiter, channel, retry engine. Each stage has exactly one reason to exist.

## Assumptions to State
- Providers are simulated; failure modes (timeout, unknown, permanent, duplicate callback) are injectable so tests are deterministic.
- Queues are bounded in concept; overflow is a recorded outcome, not a crash.
- Priority is a scheduling hint, not a guarantee: a flood of HIGH items can starve LOW ones, and saying so is a feature.

## Constraints Carried Through the Design
- One idempotency key produces at most one recorded intent, regardless of retries or duplicate submissions.
- Intent state must survive every simulated provider behavior without promising what providers cannot guarantee.
- Deterministic fixtures pin each version's inputs and expected outputs before any code exists.
