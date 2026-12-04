# Message Queue Architecture Evolution

Message queues moved from smart brokers that route and delete on acknowledgement, to partitioned commit logs that consumers read by offset, to segmented logs that roll old data into cheap tiered storage. This unit pairs the theory with one small simulator of all three generations in Java and Python.

## 📚 Read in this order

- [THEORY.md](./THEORY.md): the three generations and when each fits.
- [INTERVIEW-QA.md](./INTERVIEW-QA.md): interview questions with short answers.
- [RabbitMQ exchange routing](./diagrams/rabbitmq-exchange-routing.mmd), [Kafka partition logs](./diagrams/kafka-partition-logs.mmd) and [Pulsar tiered storage](./diagrams/pulsar-tiered-storage.mmd): one diagram per generation.

## 🧪 Code versions

Each version folder compiles and runs on its own, in `java/` and in `python/`. Tests for v2 and v3 are named `MessageQueueEvolutionSimulatorV2Test` and `MessageQueueEvolutionSimulatorV3Test` in Java, and `test_simulator_v2.py` and `test_simulator_v3.py` in Python.

| Version | Folder | What it adds |
|---------|--------|--------------|
| v1 | `v1-basic` | The three generations side by side: topic routing with acknowledgement, a partitioned log with consumer offsets and replay, and segments that roll into tiered storage. |
| v2 | `v2-extended` | Keyed partitioning: `publish_kafka_keyed` (`publishKafkaKeyed` in Java) picks the partition from a hash of the key, so messages with the same key stay in one partition and keep their order. Python and Java use the same hash, so they pick the same partition. |
| v3 | `v3-optimized` | Batch polling on top of keyed partitioning: `poll_kafka_batch` (`pollKafkaBatch`) reads up to a given number of messages from a consumer group's offset and moves the offset once, instead of one read and one commit per message. |
