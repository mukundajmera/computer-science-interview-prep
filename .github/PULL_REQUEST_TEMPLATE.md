Agent backlog: AT-NNN

<!-- Replace AT-NNN with the task id. Human changes with no task id: replace the first line with a short title for the change. -->

## Summary

What changed and why, in a few sentences. State any interpretation of the task you had to make.

## Files changed

- `path/to/file`: what changed

## Checks run

Paste real command output, not a description of it. Include the positive test count where tests apply.

```text
$ command
output
```

## Review rounds

- Own review round 1: what you looked at and what you fixed.
- Own review round 2: what you looked at and what you fixed.
- Independent reviews: reviewer, verdict, how each comment was handled.

## Not done / follow-ups

Anything the task asked for that is not in this PR, and anything found along the way that belongs in another task.

## Checklist

- [ ] One task, one branch, one PR, off the latest `main`
- [ ] Only the files the task allows are changed
- [ ] The PR body follows this template and the checks show real output
- [ ] Original prose only, no copied text, no secrets or credentials in any file
- [ ] Python is 3.8-safe and standard library only, with no new dependencies
- [ ] Repo Smoke and Portal Pages are green on the exact head commit
- [ ] Advisory (report-only) checks are not described as passing enforcement
