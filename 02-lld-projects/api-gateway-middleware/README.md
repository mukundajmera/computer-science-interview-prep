# API Gateway & Middleware Pipeline

Filter-chain (Chain of Responsibility) middleware behind a routing gateway: authentication, rate limiting, circuit breaking and logging run as composable filters around a backend handler.

## Versions

| Version | Folder | What it adds |
| --- | --- | --- |
| v1-basic | `java/v1-basic/`, `python/v1-basic/` | Global filters plus per-route filters, executed in the order they were registered. |
| v2-extended | `java/v2-extended/`, `python/v2-extended/` | Route-scoped pipelines ordered by an explicit integer: global and route filters are merged and sorted once when the route is registered, with global-before-route on a tie and registration order kept inside one list. |
| v3-optimized | planned | Not built in this unit yet. |
