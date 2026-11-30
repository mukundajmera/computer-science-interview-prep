# Multi-Tenant Chat Assistant Platform — Comparison

## System Comparison

| System | Similarity | Key difference |
|---|---|---|
| Single-Tenant Chat App | Core chat and LLM interaction | Strict isolation and configurable policies per tenant |
| API Gateway | Routing, auth, rate limiting | Deep inspection of GenAI payload, prompt assembly, output filtering |
| Multi-tenant SaaS (e.g. CRM) | Data isolation, tiered billing | Real-time streaming nature, heavy reliance on third-party LLMs |
| Workflow Orchestration | Executing ordered steps | Dynamic natural language flow vs rigid state machine |

## Migration and reuse
- **Identity and Access Management:** Reuse existing OAuth/SAML integrations for tenant login.
- **Data Isolation:** PostgreSQL Row Level Security (RLS) patterns can be reused from traditional multi-tenant SaaS.
- **Analytics Pipeline:** The ClickHouse/Redis combo for tracking billing can be reused across other API consumption models.
- **Model Gateway:** A well-abstracted Model Router can be spun out as an internal LLM Gateway for other GenAI projects within the company.
## How to use the comparison

- The table answers "what do we already know how to build?" Each row is a familiar system whose patterns transfer, plus the one delta that breaks the transfer.
- The reuse list answers "what do we not have to rebuild?" Each entry is an existing company capability with its adaptation cost.
- In an interview, walk the table first to show the problem decomposes into known pieces, then spend the time on the Key difference column, which is where the actual design work lives.

## Decision guidance

- Start from the multi-tenant SaaS row for isolation and billing posture, then layer the API Gateway row for traffic management; neither covers GenAI payload inspection, which is the platform's real addition.
- The workflow orchestration row is the trap: a chat flow looks like a state machine until natural-language branching makes it unmaintainable; the design should orchestrate LLM calls, not script conversations.
- Reuse decisions are build-vs-buy calls: RLS patterns and OAuth/SAML integrations are reuse-first; the Model Router is build-once-then-share.

## What the table does not settle

- Streaming behavior: none of the sibling systems stream tokens to users, so SSE/WebSocket posture, backpressure, and cancellation need their own design.
- Cost attribution: per-tenant billing exists in SaaS, but token-based usage metering with model-specific pricing is new surface area.
- Safety and output filtering: no sibling row covers it; it is net-new design, not reuse.

## Common pairing mistakes

- Treating the platform as "SaaS + an LLM SDK": the streaming, metering, and payload-inspection deltas are the system, not details.
- Reusing a rigid workflow engine for conversation flows, then fighting it when prompts evolve faster than the flow definitions.
- Spinning out the Model Router too early, before the platform's own routing requirements have settled.

## Cross-links

- [Problem statement](./PROBLEM.md)
- [Design](./DESIGN.md)
- [Follow-ups](./FOLLOW-UPS.md)

## Scenario walkthrough

| Requirement | Closest sibling | The delta that matters |
|---|---|---|
| Tenant signup and login | Multi-tenant SaaS | None; pure reuse |
| Per-tenant rate limits | API Gateway | Limits must count tokens, not just requests |
| Live chat responses | None fully | Streaming token delivery with cancellation |
| Per-tenant model choice | Model Gateway row | Routing must respect tenant policy and data residency |
| Monthly invoicing | Multi-tenant SaaS | Metering tokens per model, not seats |

## One-line summary

Reuse the boring 80 percent (identity, isolation, billing plumbing) and spend design energy on the 20 percent no sibling has: streaming, token metering, and GenAI payload inspection.
