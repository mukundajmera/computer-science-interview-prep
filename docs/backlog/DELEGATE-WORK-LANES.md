# Delegate-work lanes

Measured on 13 Dec 2026 on the Windows laptop. Quotas and free models change often, so re-probe before relying on a row.

## Lane map

Priority set by the owner: AGY, premium AGY and the free lane first, Gemini API keys on the Linux laptop second.

"Edits repo" means the worker can write files itself. The others return text that someone else applies.

| Lane | How to run it unattended | Edits repo | Checked today | Best use |
|---|---|---|---|---|
| AGY (hydrogen medium) | `agy --print "<brief>" --model gemini-4-hydrogen-medium --mode accept-edits` | Yes | Re-checked 12 audit findings in 131s | Audit re-checks, content and code fixes |
| AGY premium (hydrogen xhigh) | Same, with `gemini-4-hydrogen-xhigh` | Yes | Same brief in 415s | Hard fixes, review of medium work |
| Free lane | `pwsh submit.ps1 -Lane free -Task code-gen -BriefFile brief.md` | No | Full review pipeline ran in 2.5 min; draft rejected | Small text or single-function work |
| Gemini API | `pwsh submit.ps1 -Lane premium -Provider gemini -BriefFile brief.md` | No (repo mode goes to other workers) | Text answer in 57s from gemini-3.8-flash | Text review, drafting |
| Copilot CLI | `copilot -p "<brief>" --allow-tool write` | Yes | Same re-check in 110s | Second parallel worker |
| Cheap lane | `pwsh submit.ps1 -Lane cheap -BriefFile brief.md` | No | Finished in 46s | Short text work |
| Codex CLI | `codex exec` | Yes | Refused: usage limit until 1 Jan 2027 | Unavailable |
| Qwen Code | `qwen -p` | Yes | Refused: weekly credits used, about 3 days | Unavailable for now |
| Jules | `pwsh submit.ps1 -Lane jules -Repo <owner/name> -BriefFile brief.md` | Yes, through a pull request | Login works; no job run | Larger isolated repo tasks |
| KodeBox GPU | `claude-local` | Yes | Tunnel closed, not started | Only inside the owner's GPU window |

Notes:

- AGY in headless mode denies shell commands unless an allow rule exists. Tell it in the brief not to run any, and run the tests yourself.
- AGY takes its `--print-timeout` as a hard stop. Give premium runs at least 850s.
- The Copilot, AGY medium and AGY xhigh re-checks each returned 12 of 12 findings as fixed. That is three workers agreeing, not a manual verification.

## Free lane

The local gateway lists about 1,166 models. A list entry does not mean the model answers.

Simple probe of 98 candidates that cannot bill:

| Provider | Result |
|---|---|
| Gemini (gateway) | 4 of 8 answered |
| OpenRouter `:free` | 8 of 11 answered |
| NVIDIA | 4 of 18 answered; 8 are shut down |
| Cloudflare AI | 2 of 9 answered |
| Cloudflare Playground (`cfp/`) | Failed until its browser was installed, then GLM 5.2, Kimi K2.6 and K2.7, and DeepSeek V4 Pro answered |
| Groq | 403 on every model |
| DuckDuckGo | Blocked by an anti-abuse challenge |
| OpenCode | Free limit reached or unavailable |
| Auggie, Codex app server, ZCode, uncloseai | Not set up or registration closed |

Cheaperinference, Devin and Moonshot entries were not called because they may bill.

Code benchmark (one function, 12 hidden checks):

- Passed: `gemini-3.1-flash-lite`, `gemini-3.7-flash`, `gemini-3.8-flash`, `openrouter/meta/muse-ember-1.1:free`.
- Failed: the large reasoning models tried, including GLM 5.2 and DeepSeek V4 Pro on `cfp/` (wrong code) and NVIDIA Nemotron Ultra (timeout).

So model size was a poor guide here. This is one task, not a ranking.

The fixed roster (`free-roster.json`) still led with blocked or retired models, so no reviewer finished and jobs ended unreviewed. The passing models above now lead the code chains and the reviewer list.

Live jobs on the same small coding task:

| Roster | Outcome | Time |
|---|---|---|
| Old order | Ended unreviewed: one review finished | |
| New models first | Ended unreviewed: one review finished; the strong reviewers returned nothing or timed out | 13 min |
| Plus GLM 4.7 Flash, Qwen 2.5 Coder and Laguna XS as reviewers | All three reviews ran; the reviewers rejected the draft with blockers | 2.5 min |

The last run shows the pipeline now works from author to verdict. It did not produce a passing result, and the reviewers' blockers were not checked by hand. Use the free lane for small drafts that something else will test.

## Setup changes made

- Installed Chromium for the gateway's bundled Playwright, which fixed the `cfp/` models.
- Updated `free-roster.json` in the local delegate-work skill (backup kept beside it). Its tests now read a frozen roster, so editing the live roster no longer changes what they check. 36 of 37 pass; the remaining `probe` test failed the same way before the change.

## Linux laptop

It answers ping but refuses SSH, so nothing was tested on it. To open it, run this once on that laptop:

```bash
sudo apt install -y openssh-server && sudo systemctl enable --now ssh
```

After that, copy the two Gemini keys into its environment and run the Gemini API lane there.

## Plan and time estimate

The Phase 1 audit has 97 reports and 1,017 findings. Many were fixed by later pull requests, but there is no closed list.

1. Re-check every report with AGY medium and Copilot in parallel, one report per job.
2. Collect the findings that are still open.
3. Fix them in batches by section with AGY, review hard ones with premium AGY, and run tests and CI for each batch.

The re-check took about 2 minutes for one 12-finding report. For 97 reports that is about 3.5 hours with one worker, or about 2 hours with two. This comes from a single report and ignores quota limits, so treat it as a rough guide. Fix time depends on how many findings are still open, which step 1 will show.
