# Kotlin RabbitMQ

Guiced discovers `@RabbitConnectionOptions`, starts the named Vert.x RabbitMQ connection
and injects it into a Kotlin service. The example uses completion-bearing raw APIs because
`QueuePublisher.publish(): void` and `QueueConsumer.consume(): void` cannot communicate
the completion of suspending work to the framework.

Configure `RABBITMQ_KOTLIN_RABBIT_HOST`, `RABBITMQ_KOTLIN_RABBIT_PORT`,
`RABBITMQ_KOTLIN_RABBIT_USER` and `RABBITMQ_KOTLIN_RABBIT_PASSWORD`.
`example.rabbit.queue` defaults to `kotlin-jobs`. Start
`RabbitMQ/Kotlin/target/jlink-image/bin/kotlin-rabbitmq-example.bat`:

- `POST /kotlin/rabbitmq` with a text/plain body publishes a persistent message and awaits a broker confirm.
- `POST /kotlin/rabbitmq/next` acquires one delivery, processes it and then acknowledges it.

The example declares a durable queue and binds it to the declared `kotlin-jobs` direct exchange. Publisher
confirms are channel-wide, so a mutex serializes publish/confirm pairs. Confirms acknowledge
broker acceptance, not consumer completion. Demand-driven `basicGet` uses manual acknowledgement:
failed or cancelled processing nacks with requeue. Acquisition and acknowledgement cleanup
finish before cancellation releases ownership. The client closes after managed coroutines drain.

Delivery is at least once; processing must be idempotent. Repeatedly failing messages remain
available for explicit retry. A production background consumer should add a bounded retry and
dead-letter policy rather than retry poison messages indefinitely.

Verification uses the official RabbitMQ management image pinned by digest, tests confirms,
trace headers, success, failure, retry, cancellation and shutdown. The image script checks
the broker independently after shutdown: the pending record is ready again, with no remaining
unacknowledged delivery. Local fixture credentials are for the disposable container only.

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
.\mvnw.cmd -B -ntp -pl RabbitMQ/Kotlin,RabbitMQ/Kotlin/JLink -am verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-check'
python Kotlin/scripts/verify-messaging.py --examples rabbitmq --moditect-directory jlink-image-check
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
