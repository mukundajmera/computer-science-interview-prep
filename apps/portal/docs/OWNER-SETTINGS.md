# Owner settings: branch protection and the Pages switch

Two things in this repository are owner-only switches in the GitHub UI: `main` has no branch protection, and the Pages deploy publishes only after the owner opts in. This runbook lists the exact settings, in order, and how to verify each one in the Actions tab. This file changes nothing by itself; every step is a click in the repository settings.

## 1. Protect `main`

Goal: no change reaches `main` unless the two required checks pass.

1. Go to **Settings > Branches** and choose **Add rule** (classic branch protection).
2. Set **Branch name pattern** to `main`.
3. Tick **Require status checks to pass before merging**.
4. In the status-check search box, add exactly these two checks:
   - `Stable validation` (the job in the `Repo Smoke` workflow)
   - `Build static portal` (the job in the `Portal Pages` workflow)

   If either name does not appear in the search box, open any recent pull request first so both workflows have run at least once; GitHub only offers checks it has seen.
5. Leave **Include administrators** unticked if you want the option to bypass the rule in an emergency; tick it to make the rule apply to everyone, yourself included. This is the optional admin bypass: with it unticked, admins can still merge a red pull request, with it ticked, nobody can.
6. Save the rule.

The same setup works as a ruleset under **Settings > Rules > Rulesets** if you prefer the newer UI: target the default branch and add the same two required status checks.

## 2. Turn on the Pages deploy

The full steps live in [DEPLOY.md](DEPLOY.md) section 1 ("Turn the deploy on"); this is the short version so the settings tour stays in one place:

1. **Settings > Pages**: set **Source** to **GitHub Actions**.
2. **Settings > Secrets and variables > Actions > Variables**: create the repository variable `ENABLE_GITHUB_PAGES_DEPLOYMENT` with the value `true`.

While the variable is unset, the `Portal Pages` workflow still builds the site and runs the export check on every push and pull request, but the deploy job is skipped and nothing is published.

## 3. Verify each step in the Actions tab

- Branch protection: open any open pull request. The merge box lists `Stable validation` and `Build static portal` as required, and merging stays blocked until both pass.
- Repo Smoke runs: each run shows a single job named `Stable validation`.
- Portal Pages runs: every run shows `Build static portal`. A run on `main` (push or manual dispatch from `main`) also shows `Deploy static portal` once the variable in section 2 is `true`; before that, the deploy job is skipped.
- A green `Deploy static portal` run prints the live site URL in the job summary under the `github-pages` environment.
- To re-check a step later: **Actions** tab, pick the workflow, open the newest run on `main`, and confirm the jobs above appear (or are skipped) as described.

## Not done

- No repository setting was changed by this task. This file is documentation only; the owner applies the steps above.
