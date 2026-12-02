# System Design: Recommendation System with Feature Store

This document details the complete design of the GenAI-powered Recommendation System, including feature store mechanics, latency budgeting, and training-serving skew mitigation.

## 1. High-Level Architecture

The architecture separates the online serving path (low latency, high availability) from the offline training and feature engineering paths (high throughput, batch processing).

### Data Flow

1.  **Event Ingestion**: User interactions (clicks, views, purchases) flow through an API Gateway to an Event Stream (Kafka).
2.  **Real-Time Processing**: Stream processing jobs (Flink) consume events, compute real-time features (e.g., rolling window counts), and update the Online Feature Store (Redis).
3.  **Batch Processing**: Raw events are dumped to a Data Lake. Batch jobs (Spark) periodically compute complex historical features and update both the Offline Feature Store and the Online Feature Store (for slow-moving features).
4.  **Inference**: 
    *   Client requests recommendations.
    *   Recommendation Service calls Retrieval (Two-Tower via Vector DB) to get ~1000 candidates.
    *   Recommendation Service fetches real-time features for the user and candidates from the Online Feature Store.
    *   Candidates are scored by the Ranker (DLRM).
    *   Top 10 candidates are sent to the LLM Reranker.
    *   Final results returned to client.

## 2. Feature Store Deep Dive

The Feature Store is the critical component bridging training and serving.

### 2.1 The Training-Serving Skew Problem

Skew is the difference in performance between offline evaluation and online serving, often caused by inconsistent feature calculation.

*   **Example of Skew**: A feature `user_click_rate_30d` might be calculated exactly at midnight for offline training, but updated continuously via streaming for online serving. If the model relies heavily on intraday fluctuations, offline metrics will look great but online performance will suffer because the online feature behaves differently than the offline feature did during training.

### 2.2 Point-in-Time Joins (Offline Store)

To train a ranking model, we need labels (did the user click? 1 or 0) and features. The features must represent the state of the world *exactly at the moment the recommendation was made*.

*   We join a table of historical user-item interactions (labels) with the feature logs.
*   We use an `AS OF` join (Point-in-Time join). For a click at `T=10:05`, we fetch the feature value that was valid at `T <= 10:05`. Looking at `T=10:06` is data leakage.

### 2.3 Feature Freshness Table

| Feature Category | Update Frequency | Compute Engine | Storage Destination | Examples |
|---|---|---|---|---|
| User Demographics | Daily | Spark (Batch) | Offline & Online | Age bracket, region, account age |
| Long-term Item Stats | Daily/Hourly | Spark (Batch) | Offline & Online | 30-day click-through rate, total sales |
| **Real-time Session Context** | Seconds/Ms | Flink (Streaming)| Online | Last 5 items viewed, active session duration |


## Extended Technical Analysis

Several design details deserve more depth than the data-flow list gives them:

- **Training-serving skew**: the same feature definitions must drive both the Spark batch jobs and the Flink streaming jobs; the feature store exists so neither side reimplements the other.
- **Embedding refresh**: item embeddings go stale as catalog and taste shift, so the two-tower tower outputs are regenerated on a schedule and versioned alongside the index they serve.
- **Index sizing**: the vector database holds one embedding per item, so catalog growth is what forces sharding and quantization decisions, not request volume.
- **Join point**: the ranker reads online features for the user and each candidate at request time, which makes the online store's read latency part of the p99 budget.

## 📊 Diagrams

- [Architecture](./diagrams/architecture.mmd) - shows the recommendation service calling two-tower retrieval backed by a vector database, the deep ranking model and the LLM reranker.
- [Data flow](./diagrams/data_flow.mmd) - shows user events entering the event stream, with Flink updating the online feature store and the data lake feeding Spark batch jobs.
- [Request sequence](./diagrams/sequence.mmd) - shows a recommendation request moving through the API gateway, recommendation service, retrieval, ranking, the online feature store and the LLM reranker.
