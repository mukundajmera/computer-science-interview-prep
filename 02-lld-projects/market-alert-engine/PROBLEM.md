# Market Alert Engine - Problem Statement

## Problem Definition
Design and implement a Stock Market & Options Alert Notification Engine. Users should be able to create alerts on stock and options based on real-time market data. The engine ingests a stream of market ticks and evaluates them against user-defined rules, notifying users when conditions are met.

## Requirements

### Capabilities
- **Real-time market tick ingestion**: Ability to process continuous streams of market data (`Tick(company, price, volume, timestamp)`).
- **Rule Engine**: Support for user-defined rules.
- **Composite Boolean Expressions**: Conditions can be combined using logical AND, OR, and NOT operations.
- **Price/Volume Threshold Monitors**: Monitor specific price levels or trading volumes (e.g., Apple > $100, Google < $40).
- **Stateful Alert Cooldown Throttling**: Prevent notification floods by suppressing alerts for the same rule/stock combination within a configured cooldown window.
- **Multi-channel Sinks**: Route triggered alerts to various notification channels (e.g., Console, Email, SMS).

### Input Format
A continuous stream of JSON-like data or object instances representing a market tick:
```json
{
  "company": "AAPL",
  "price": 134.22,
  "volume": 100,
  "timestamp": 1612134522
}
```

### Output
Triggered alerts forwarded to designated sinks.

### Worked example
The numbers are illustrative. A rule watches symbol ABC with the condition "price greater than 100" and a cooldown of 60,000 ms. Ticks at (timestamp, price) of (1,000, 99), (2,000, 101), (3,000, 105) and (62,000, 102) give one alert at 2,000, no alert at 3,000 because the gap is 1,000 ms, and a second alert at 62,000 because the gap is 60,000 ms. The tick at 1,000 never matches the condition, so it does not touch the cooldown entry.

### Out of scope
- Persisting rules or alert history across restarts.
- Real market data feeds, authentication and delivery guarantees for external channels.
- Choosing thresholds. The engine only evaluates the rules it is given.

### Clarifications
- The tick field in the code is `symbol`. Where the statement above says `company`, read it as the same key.
- The supported comparison operators in the code are GREATER_THAN, LESS_THAN and EQUAL.

### Edge cases to test
- Two rules on the same symbol with different cooldowns must not share a cooldown entry, because the key combines the rule id and the symbol.
- A tick for a symbol with no rules must be ignored without error.
- A tick that arrives exactly one cooldown after the last alert must fire, since the code compares with a greater-or-equal check in Python v1 and Java v1.

## Version Roadmap

| Version | Scope |
|---------|-------|
| v1-basic | Single condition type, direct dispatch, no throttling |
| v2-extended | Composite AND/OR/NOT condition trees and multiple sinks per rule |
| v3-optimized | Symbol-indexed rule store plus a stateful cooldown map, safe under concurrent ticks |

Scope per version follows "Version Progression" in [CODE-WALKTHROUGH.md](./CODE-WALKTHROUGH.md).
