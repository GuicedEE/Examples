# Kotlin Kafka

Guiced discovers `@KafkaConnectionOptions` and owns the named Vert.x producer, consumer
and admin client. Kotlin uses their existing Futures with `coAwait()`. Raw named keys are
resolved explicitly because the module registers raw, rather than parameterized, client keys.
The producer API accepts W3C headers; the simpler `KafkaTopicPublisher` does not expose them.

Configure `KAFKA_KOTLIN_KAFKA_BOOTSTRAP_SERVERS` (default `127.0.0.1:9092`) and optionally
`KAFKA_KOTLIN_KAFKA_GROUP_ID`. `example.kafka.topic` defaults to `kotlin-events`.
Start `Kafka/Kotlin/target/jlink-image/bin/kotlin-kafka-example.bat`:

- `POST /kotlin/kafka` with a text/plain body publishes to partition 0 and returns its offset.
- `POST /kotlin/kafka/next` processes one record and returns the configured greeting.

This is a **single-instance, single-partition, demand-driven example** using explicit
partition assignment. It does not implement group rebalancing or a production background
consumer pool. Auto-commit is disabled, a mutex allows one processing operation at a time,
and `max.poll.records=1` keeps acquisition bounded. A successful operation commits exactly
`record.offset + 1`. Failure or cancellation seeks back to the acquired record for retry.
Cleanup waits for outstanding poll/seek operations before releasing the consumer.

Delivery is at least once. Business effects must be idempotent; an ambiguous commit failure
or a crash can cause replay. Do not launch detached coroutine work from the legacy
`KafkaTopicConsumer.consume(): void` and expect offset handling to wait for it.

Verification uses Apache Kafka 4.2.2, checks producer/consumer trace parentage and exact
committed offsets through success, failure, retry and cancellation. A suspended shutdown
record remains uncommitted; the image verification script independently checks group offsets
using the broker CLI after the application has stopped.

## Config, Health and Telemetry

The shared [Support](../../Kotlin/Support/README.md) module supplies injected MicroProfile configuration, health checks,
and an explicit coroutine trace context. Each application supplies its own
`META-INF/microprofile-config.properties`. Override `example.label`, `example.enabled`
and `example.work.delay.ms` with system properties or `EXAMPLE_LABEL`, `EXAMPLE_ENABLED`
and `EXAMPLE_WORK_DELAY_MS`. The work delay is illustrative asynchronous work, not blocking sleep.

`GET /health/live` reports process liveness. `GET /health/ready` requires initialization and
`example.enabled=true`; it is **not** a continuous probe of the remote service. Never run
blocking broker probes from the synchronous health callback.

Telemetry uses `com.guicedee:telemetry`. By default it exports traces to the configured
OTLP collector (`OTEL_EXPORTER_OTLP_ENDPOINT`); log export is disabled. Use
`TELEMETRY_USE_IN_MEMORY=true` for a local demonstration without a collector. W3C context
travels in transport headers. An example-local `ThreadContextElement` restores the current
span on every coroutine resumption and removes it on suspension. This does not introduce
automatic interception of `suspend` methods. Spans end on success, failure or cancellation;
they contain operation metadata, not bodies, recipients, credentials or exception messages.

## Build and verify

From `GuicedEE/examples`, use the Maven 4 wrapper and JDK 25:

```powershell
.\mvnw.cmd -B -ntp -pl Kafka/Kotlin,Kafka/Kotlin/JLink -am verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-check'
python Kotlin/scripts/verify-messaging.py --examples kafka --moditect-directory jlink-image-check
```

The Guiced 2.6.0 development artifacts must already be installed locally, including the
telemetry propagation, Guice multibinder and Kafka/Testcontainers module fixes. Central
publication is deferred. The tests fail when required Docker services are unavailable;
they never turn missing integration coverage into a skipped success.

The script starts disposable local services, runs the selected example on its complete generated
module path, validates modules and executes both the Moditect and Maven jlink launchers.
It stops only containers it created. Results are written to `Kotlin/target/messaging-verification-*`.
The `--verify` launcher mode uses ephemeral HTTP ports and exits after verification.
Normal startup uses the existing `HTTP_HOST`, `HTTP_PORT` and `HTTPS_ENABLED` settings.
