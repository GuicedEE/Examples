# Kotlin WebSockets

`EchoReceiver` implements Guiced's existing `IWebSocketMessageReceiver` SPI and returns
`Uni<Void>`. It is registered through both JPMS `provides` and `META-INF/services`.
The receiver starts managed coroutine work and exposes its Future through a cold Uni.

Start `WebSockets/Kotlin/target/jlink-image/bin/kotlin-websockets-example.bat`, connect to its
WebSocket listener, and send:

```json
{"action":"kotlin.echo","data":{"text":"Hello"}}
```

The response is `{"text":"Kotlin WebSockets: Hello"}` by default. Actions `kotlin.fail`
and `kotlin.wait` demonstrate failure and pending work for cancellation. This is an unauthenticated
local demonstration; protect application actions using your actual authentication policy.

The handshake's W3C trace headers provide the remote parent. Each message gets its own
consumer span, and call-scoped state survives suspension. The receiver tracks active calls
per socket. A socket end cancels all its pending calls using `endHandler`, preserving the
framework's separate `closeHandler` and group cleanup. Cancelling a Uni subscription also
cancels its coroutine. Application shutdown cancels managed work before Vert.x closes.

Verification connects two real JDK WebSocket clients, overlaps their work, checks response
and trace isolation, exercises failure, disconnects one client while work is suspended,
proves the other remains usable, and shuts down with another message pending. No Docker is
needed for this example; select it with `--examples websockets` in the verification script.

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
.\mvnw.cmd -B -ntp -pl WebSockets/Kotlin,WebSockets/Kotlin/JLink -am verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-check'
python Kotlin/scripts/verify-messaging.py --examples websockets --moditect-directory jlink-image-check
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
