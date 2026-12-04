# Payment System

## Problem Statement
Design low-level payment orchestration components for intent creation, confirmation, and reconciliation with progressive Java/Python versions.

## Requirements and constraints

### Functional requirements
1. Create payment intents with idempotency key support.
2. Execute state-machine transitions (`CREATED`, `AUTHORIZED`, `CAPTURED`, `FAILED`, `REFUNDED`).
3. Persist immutable transaction records for audit and reconciliation.
4. Process asynchronous gateway callbacks safely (duplicate/out-of-order tolerant).

### Non-functional requirements
- Deterministic tests with fake gateway adapter.
- No external network/payment dependencies.
- Thread-safe state updates in `v3`.
- Standard-library-only implementation.

### Users and scope

The user is a merchant backend service, not an end customer: it creates a payment intent with an idempotency key, confirms it against a gateway, and later reconciles asynchronous outcomes. The shipped code is single-process and in-memory in both languages, and every gateway is a deterministic fake. Out of scope in code: live network calls, real provider SDKs, persistence, and multi-service deployment.

### Concrete example scenarios

The fake gateways make outcomes deterministic by amount. In v3 (both languages, `CircuitBreakerGatewayClient`), amount 2000 is DECLINED, 3000 raises an ambiguous timeout, 4000 crashes, and anything else succeeds with reference `ref_<token>`. In v2 (both languages, `GatewayRouterStrategy` / `gateway_router_strategy.py`), 2000 declines and 3000 times out.

1. **Successful charge (v2/v3, both languages).** A request with idempotency key K and amount 1000 creates transaction `tx_1` in INITIATED, moves it to GATEWAY_PENDING, and completes it: COMPLETED with `ref_<token>` stored as the gateway reference. Re-sending K with the same payload replays the stored response with no new gateway call.
2. **Declined charge.** Amount 2000 moves the transaction to DECLINED, a terminal state; a later webhook for that transaction is ignored.
3. **Ambiguous timeout.** Amount 3000 raises a timeout in the gateway; the service answers PENDING and leaves the state GATEWAY_PENDING rather than failing the payment. Recovery is external: v3's `ReconciliationService.resolveTimeout` pushes a final status through `handleWebhook`, which applies it only if the transaction is not already terminal.

### State names in code versus docs

The functional requirements above name the target state machine. The shipped enums differ by version: v1 (both languages) defines CREATED, RUNNING, SUCCEEDED, FAILED, and v2/v3 (both languages) define INITIATED, GATEWAY_PENDING, COMPLETED, DECLINED, FAILED. AUTHORIZED, CAPTURED, and REFUNDED appear in no version; partial capture and refunds are follow-up design work, not existing behavior.

## Version roadmap
- **v1-basic:** intent + transaction domain core.
- **v2-extended:** gateway strategy adapter, retry and risk policy hooks.
- **v3-optimized:** concurrent processing queue, recovery checkpoints, reconciliation abstraction.

## Related content
- [HLD Payment System](../../04-hld-projects/payment-system/)
- [Workflow Orchestration and Sagas](../../03-hld-concepts/workflow-orchestration/THEORY.md)
