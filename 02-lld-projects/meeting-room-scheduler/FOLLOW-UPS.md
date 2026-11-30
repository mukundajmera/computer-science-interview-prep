# Meeting Room Scheduler - Follow-Up Questions

## Follow-up questions
1. **Recurring Meetings**: How would you support daily/weekly recurring meetings?
   - *Approach*: Implement RRULE (RFC 5545). Expand recurring instances dynamically or generate them up to a time horizon (e.g., 1 year) to detect conflicts early.
   - *Expected direction:* expansion to a horizon turns a hard recurrence problem back into the same interval-overlap checks the system already has; name the horizon as the trade-off knob.

2. **Multi-Room Video Conferencing**: How to book linked rooms across different offices simultaneously?
   - *Approach*: Requires distributed transactions or two-phase commit (2PC) logic. If one room fails to book, roll back the other rooms.
   - *Expected direction:* the atomicity unit grows from one room's lock to a cross-room transaction; the fallback is book-then-compensate with a short confirmation window.

3. **Auto-Release on No-Show**: If attendees do not check in within 10 minutes, release the room.
   - *Approach*: A background scheduler or delay queue (e.g., Redis expiring keys or a PriorityQueue) that checks the room's sensor status.
   - *Expected direction:* the release is just a cancellation triggered by a timer; the booking path does not change, only a new actor calls cancel.

4. **Room Cleaning Buffer Time**: Require a 15-minute buffer after meetings for cleaning.
   - *Approach*: When booking `[start, end)`, artificially extend the blocked interval in the room's calendar to `[start, end + 15m)`.
   - *Expected direction:* the buffer belongs to the room's blocked time, not the meeting's duration; reports still show the real meeting length.

5. **How would you handle booking priority or preemption?**
   - *Approach*: Add a priority or role to the booking request. A higher-priority request can bump a lower-priority meeting, which triggers a cancellation plus rebooking flow and notifies the displaced attendees through the same listener mechanism.
   - *Expected direction:* preemption is cancellation plus notification with a reason; the hard part is the policy of who may preempt, not the mechanism.

6. **How do you find a slot when everyone is busy?**
   - *Approach*: Compute each attendee's busy intervals, merge them, invert to gaps, and intersect the gaps across attendees. Offer the earliest gap of sufficient length, or rank suggestions by how few people must move.
   - *Expected direction:* this is the merge-intervals primitive the query API already describes, run per attendee and intersected.

## Interviewer probes to prepare
- "How does your system perform if there are 10,000 rooms and users book frequently?"
  - *Direction:* the per-room lock model scales with concurrent bookings on distinct rooms; the bottleneck is the strategy's scan. Index rooms by capacity bucket and amenity set so best-fit touches a small candidate list.
- "What if we have cross-region latency?"
  - *Direction:* bookings are per-office in practice; partition room state by region and keep cross-region operations to the multi-room case, which already needed transactional semantics.

7. **How do you prevent a room-hoarding user from booking everything?**
   - *Approach*: Quotas per user or team (max concurrent active bookings, max hours per week), enforced at booking time in the scheduler before the strategy runs.
   - *Expected direction:* quota checks are a pre-booking policy gate, separate from availability; conflating them makes both harder to reason about.

## Probes Worth Volunteering
- Half-open intervals are the whole correctness story: `[start, end)` makes 10:00-11:00 and 11:00-12:00 legal neighbors with zero special cases.
- Notification after commit: listeners fire once the booking is durable, so a failed booking never emails anyone.

## Questions to Ask Back
- "Are meetings ever cross-office?" If yes, the multi-room transaction belongs in the base design, not an extension.
- "Do rooms have amenities that are hard constraints or preferences?" Hard constraints filter in the strategy; preferences rank.
- "Is no-show release in scope?" It adds a timer infrastructure that changes the component list.

## Mid vs Senior vs Staff
- **Mid** probes features: recurrence, buffers, auto-release.
- **Senior** probes consistency: multi-room atomicity, preemption policy, partial-failure rollback.
- **Staff** probes scale and placement: strategy indexing at 10,000 rooms, regional partitioning, and which operations must stay synchronous.

## Beginner vs Staff
A beginner bolts each feature onto the booking method. A Staff candidate shows each feature arriving through an existing seam: the interval model absorbs buffers, the strategy seam absorbs priority, the observer seam absorbs every new notification need.
