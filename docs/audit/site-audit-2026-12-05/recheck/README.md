# Site audit recheck ledger

This directory is the working record for the 2026-12-05 site audit recheck. `FINDINGS-LEDGER.csv` is the canonical row set; `slices/<key>.csv` files are the editable verdicts for the 57 exact-once work slices. The initial run contains 1,017 indexed findings, the additional `P1-GENAI-03-F23` finding, and 26 Phase 2 findings.

## Verdict workflow

Start with `python3 -B scripts/audit/ledger.py rows --slice <key>`. Recheck each row against repository source or a current measurement, then record the verdict and evidence:

```sh
python3 -B scripts/audit/ledger.py set --slice <key> --id <finding-id> --status closed --evidence 'path/to/file.py:42'
python3 -B scripts/audit/ledger.py set --slice <key> --id <finding-id> --status open --evidence 'path/to/file.py:42; issue remains' --fix-location portal
```

A closed finding requires evidence. An open finding requires a `portal` or `content` fix location so later fix work can be routed without re-reading the reports. `blocked-owner` and `not-reproducible` preserve their explanation in the evidence field.

Check counts and consistency with `python3 -B scripts/audit/ledger.py validate`. `rows --count` gives a slice count; `rows --status unknown --count` identifies unfinished verdicts. `select-open --section <section|all> [--fix-location portal|content]` reads the live slice CSV files and emits open ids in index-rank order. Use it for fix selection, not `STATUS.csv`: the merged file is a snapshot and may become stale as slice verdicts change.

After all unknown verdicts are resolved, `merge --out docs/audit/site-audit-2026-12-05/recheck/STATUS.csv` creates a consolidated snapshot. It refuses to merge while any finding remains unknown.
