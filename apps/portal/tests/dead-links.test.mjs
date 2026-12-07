import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../../..");
// External URLs the 2026-12-05 audit fetched and got HTTP 404 for (docs/audit/site-audit-2026-12-05/evidence/links.csv).
const DEAD = [
  "https://aws.amazon.com/solutions/case-studies/amazon-retail/",
  "https://eng.uber.com/h3/",
  "https://eng.uber.com/intro-to-ringpop/",
  "https://eng.uber.com/schemaless-part-one/",
  "https://eng.uber.com/tech-talks-uber-dispatch-system/",
  "https://engineering.atspotify.com/2015/09/08/discover-weekly-how-spotify-is-using-deep-learning-to-recommend-music/",
  "https://engineering.atspotify.com/2020/03/02/how-we-improved-developer-productivity-for-our-devops-teams/",
  "https://engineering.atspotify.com/2021/08/system-design-at-spotify/",
  "https://engineering.atspotify.com/2023/04/how-we-think-about-reliability-at-spotify/",
  "https://engineering.linkedin.com/blog/2018/06/scaling-linkedin-feed-with-machine-learning",
  "https://engineering.linkedin.com/blog/2022/venice",
  "https://engineering.linkedin.com/distributed-systems/log-what-every-software-engineer-should-know-about-real-time-datas-unifying",
  "https://techcrunch.com/2010/09/07/justin-bieber-twitter/",
  "https://www.infoq.com/articles/twitter-heron/",
  "https://www.infoq.com/presentations/instagram-scale/",
  "https://www.infoq.com/presentations/spotify-backend/",
  "https://www.infoq.com/presentations/uber-real-time-market-platform/",
  "https://youtube-eng.googleblog.com/2015/01/youtube-now-defaults-to-html5-video.html",
  "https://zookeeper.apache.org/doc/current/zookeeperProgrammers.html"
];
const SKIP = new Set([".git", "node_modules", "out", ".next", "audit", "backlog"]);

function* markdown(dir) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (SKIP.has(e.name)) continue;
    const p = path.join(dir, e.name);
    if (e.isDirectory()) yield* markdown(p);
    else if (e.name.endsWith(".md")) yield p;
  }
}

test("no content page links to a URL the audit found dead (404)", () => {
  const hits = [];
  for (const file of markdown(root)) {
    const text = fs.readFileSync(file, "utf8");
    for (const url of DEAD) if (text.includes(url) || text.includes(url.replace(/\/$/, ""))) hits.push(path.relative(root, file) + " -> " + url);
  }
  assert.deepEqual(hits, []);
});
