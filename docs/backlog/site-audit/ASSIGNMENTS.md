# Assignments

| Task group | Round A (owner) | Round B (verifier) | Phase 2 |
|---|---|---|---|
| P1-THEORY, P1-LLD, P1-HLD, P1-CASESTUDIES, P1-RESOURCES, P1-X01, P1-X03, P1-X05, P1-X07 | AGY CLI | Copilot CLI | Instinct |
| P1-PATTERNS, P1-HLDCONCEPTS, P1-GENAI, P1-CODING, P1-QUIZZES, P1-X04 | Copilot CLI | AGY CLI | Instinct |
| P1-INTERVIEW, P1-REVEAL, P1-FLASHCARDS, P1-CORE | AGY CLI (odd numbers), Copilot CLI (even numbers) | the other CLI | Instinct |
| P1-X02 (link crawl), P1-X06 (render sample) | Copilot CLI on the laptop (needs network and a browser) | AGY CLI reviews the evidence | Instinct reviews the report only |

Notes
- AGY CLI edits files only. The Remote Control session on the laptop runs any shell, network or browser step and pastes results back.
- Where a CLI cannot open a browser, use the Gemini API through delegate-work for text analysis of fetched HTML, and mark browser-only checks under `Not checked` if they were not done.
- Round C is Claude. Instinct tasks (phase 2) run in Gemini Neon task mode with repo files only.
- Run at most 4 tasks in parallel on the laptop to stay inside CLI quotas.
