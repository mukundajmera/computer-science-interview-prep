# Live Video Streaming Pipeline - Follow-Up Questions

Grouped by the level at which a strong answer becomes expected, with the direction a good answer takes. Anchored to [DESIGN.md](./DESIGN.md) and [PROBLEM.md](./PROBLEM.md). (Scenario: 50K concurrent streamers at ~6 Mbps = 300 Gbps ingest; 10M concurrent viewers at ~3 Mbps = 30 Tbps egress; <3s glass-to-glass via LL-HLS/CMAF partial chunks.)

## Mid level

1. **Why is the egress problem 100x the ingest problem?**
   - **Expected direction:** 50K streamers x 6 Mbps = 300 Gbps in; 10M viewers x 3 Mbps = 30 Tbps out. A 1:200 streamer-to-viewer ratio means the architecture is a broadcast tree: transcode once per stream, replicate everywhere. This is why the CDN layer, not the transcoder fleet, owns most of the design.
   - **Probe:** "Why can't we just use TCP for ingest?" (Head-of-line blocking: one lost packet stalls every frame behind it, growing glass-to-glass latency unboundedly - the exact failure live streaming cannot tolerate. SRT/RIST-class UDP-based transport retransmits selectively with latency bounds.)

2. **How does LL-HLS get under 3 seconds when classic HLS sits at 20-30s?**
   - **Expected direction:** Classic HLS waits for full multi-second segments before they exist. LL-HLS publishes CMAF partial chunks (fractions of a segment) via HTTP chunked transfer, so the CDN can serve video that is still being written; blocking playlist reloads let players ask "tell me when the next partial exists" instead of polling.

3. **Walk me through exactly how an HTTP Chunked Transfer works when serving a CMAF partial chunk.**
   - **Expected direction:** The origin (or shield) holds the response open with `Transfer-Encoding: chunked` and flushes each partial chunk to the edge as the packager produces it; the edge in turn flushes downstream. The player starts rendering before the full segment completes - that pipeline of open responses IS the latency win.

## Senior level

1. **Transcoder Node Failure:** What happens if the GPU node transcoding the 1080p rendition of a massive e-sports final dies mid-stream?
   - **Expected direction:** The ingest layer detects the dead transcoder (heartbeat/output stall), reassigns the rendition to a standby node, and - critically - the `ingest_epoch` fencing token increments so frames from any zombie process are rejected. Viewers on other renditions see nothing; viewers on 1080p drop to a lower rendition (ABR) for the seconds the failover takes. The stream itself never dies because the source ingest is independent of any one transcoder.

2. **Flash Crowds:** A streamer gets raided, and viewer count jumps from 1,000 to 500,000 in 10 seconds. How does your caching layer handle this without overwhelming the origin before caches are warm?
   - **Expected direction:** The Origin Shield tier collapses simultaneous edge requests: 10K edge PoPs each ask the shield once per chunk, not once per viewer, so the origin sees O(PoPs) requests, not O(viewers). Token-bucket rate limiting on the join endpoint protects the control plane while the data plane scales through cache fills; manifests and chunks are immutable and cacheable, so the crowd makes caches HOTTER, not weaker.

3. **You mentioned Origin Shield. What happens if the Tier 1 Shield goes down? Where do the Edge PoPs route their traffic?**
   - **Expected direction:** Edges fail over to a secondary shield region; if all shields are lost, they route directly to origin - which is exactly the thundering-herd scenario the shield exists to prevent, so shield health is a page-worthy metric and origins keep enough headroom to survive a shieldless window degraded but alive.

4. **Global Ingest:** A creator in South Africa wants to stream, but your primary ingest servers are in Virginia. How do you handle ingest routing?
   - **Expected direction:** Regional ingest PoPs close to creators, then reliable private-backbone transport to the transcoding region. Ingest over the public internet across continents means packet loss and jitter before the stream ever reaches you; the fix is to terminate the creator's connection nearby and own the long haul yourself.

## Staff level

1. **VOD Archival:** The live stream just ended. How do you efficiently convert it into a permanent Video-On-Demand asset?
   - **Expected direction:** The live pipeline already wrote CMAF chunks to object storage as they were packaged - the VOD is mostly a repackaging job: concatenate manifests, rebuild a seekable index, apply DRM if needed, and flip the asset state. No re-transcode unless the archival ladder differs from the live one. The decision to persist live chunks during broadcast is what makes this cheap.

2. **Co-streaming (Guest Stars):** How would you modify the architecture to allow a streamer to invite 3 viewers on screen with them in real-time?
   - **Expected direction:** Requires WebRTC bridging into the RTMP/SRT ingest pipeline: guests join a WebRTC SFU session (sub-second, bidirectional), the SFU composites or forwards their feeds into the streamer's ingest path as additional sources, and the normal transcode/CDN pipeline broadcasts the result. The guests are the only ones who need real-time both ways; the audience stays on LL-HLS.

3. **Interactive Video (Twitch Plays):** If viewers can click the video to control a game, the <3s latency of LL-HLS is too slow. How do you design for sub-second latency?
   - **Expected direction:** Requires transitioning to a massive WebRTC egress network, accepting the high cost: WebRTC gives sub-second bidirectional media but does not ride commodity CDNs, so egress cost per viewer multiplies. The architecture becomes an SFU tree with regional mixing; reserve it for the interactive tier and keep LL-HLS for passive scale.

4. **What is `ingest_epoch` really protecting against, and when does it fire?**
   - **Expected direction:** A zombie socket: the creator's connection drops, the platform fails over to a new ingest session, but the old TCP/SRT socket recovers and keeps sending frames. Without fencing, two producers feed one broadcast. The monotonically incremented epoch lets transcoders and packagers reject any frame from the stale session - correctness through a token, not through hoping the old socket dies.

## Variants and extensions

- **Co-streaming (Guest Stars):** How would you modify the architecture to allow a streamer to invite 3 viewers on screen with them in real-time? (Hint: Requires WebRTC bridging into the RTMP/SRT ingest pipeline).
- **Interactive Video (Twitch Plays):** If viewers can click the video to control a game, the <3s latency of LL-HLS is too slow. How do you design for sub-second latency? (Hint: Requires transitioning to a massive WebRTC egress network, accepting the high cost).

## Interviewer probes to prepare

- "Walk me through exactly how an HTTP Chunked Transfer works when serving a CMAF partial chunk."
- "You mentioned Origin Shield. What happens if the Tier 1 Shield goes down? Where do the Edge PoPs route their traffic?"
- "Why can't we just use TCP for ingest?"

## Cross-links
* [Problem Statement](PROBLEM.md)
* [Design Document](DESIGN.md)

## Beginner vs Staff

### Beginner
- Says "use a CDN" and stops.
### Staff
- Separates control plane from media plane, explains the request-collapsing math behind the shield tier, and knows which parts can ride commodity HTTP and which cannot.
