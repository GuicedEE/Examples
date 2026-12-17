# Kotlin MailClient

An injected named `MailService` sends SMTP mail from a suspending Kotlin service. The REST
resource retains its `Future<String>` boundary. `coAwait()` observes actual send completion;
`accepted` means SMTP acceptance, not delivery to a person's inbox.

Run a local Mailpit server (no external email delivery):

```powershell
docker run --rm -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit:v1.33.1
```

Start `MailClient/Kotlin/target/jlink-image/bin/kotlin-mailclient-example.bat` and send a text/plain
`POST /kotlin/mail?to=ada@example.test`. Mailpit displays accepted messages on port 8025.
Configure SMTP via `MAIL_KOTLIN_MAIL_HOSTNAME`, `MAIL_KOTLIN_MAIL_PORT`, and the other
MailClient connection overrides. The demonstration disables SMTP authentication and TLS
for localhost; configure both for a real server.

Verification uses Mailpit's API (`KOTLIN_MAILPIT_API`) to inspect received content. It checks
configuration overrides, live readiness changes, parent/child spans, invalid-recipient
failure, cancellation and a final SMTP send during coroutine shutdown cleanup. The named
mail client stays open until that cleanup completes.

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
.\mvnw.cmd -B -ntp -pl MailClient/Kotlin,MailClient/Kotlin/JLink -am verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-check'
python Kotlin/scripts/verify-messaging.py --examples mailclient --moditect-directory jlink-image-check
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
