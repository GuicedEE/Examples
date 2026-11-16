# Kotlin coroutines with GuicedEE

This example uses [GuicedEE Kotlin](https://github.com/GuicedEE/Kotlin), a thin integration
over [Vert.x Kotlin coroutines](https://vertx.io/docs/vertx-lang-kotlin-coroutines/kotlin/).
Guice injects an ordinary Kotlin service with a suspending method. REST resources and
event-bus consumers expose the existing `Future<T>` contracts:

```kotlin
@GET
@Path("/{name}")
fun hello(@PathParam("name") name: String): Future<Greeting> =
    coroutines.future { service.greet(name) }
```

`GreetingService.greet` suspends with `delay` and checks that its call-scoped state survives
resumption without crossing concurrent requests. The same coroutine block can await a
Vert.x `Future` using the upstream `io.vertx.kotlin.coroutines.coAwait` extension.
The resource and consumer entry points themselves are ordinary methods; direct annotated
`suspend` dispatch is not part of this integration. Blocking work must use an appropriate
worker facility, rather than block the Vert.x event loop.

| Module | Purpose |
| --- | --- |
| `Basic` | HTTP resource, event-bus consumer, integration test, and Moditect runtime image |
| `BasicJLink` | The same application packaged with the standard Maven jlink plugin |
| [`RestClient`](RestClient/README.md) / `RestClientJLink` | Await an injected REST client's Uni; verify against a local HTTP server |
| [`Persistence`](Persistence/README.md) / `PersistenceJLink` | Hibernate Reactive transactions, cancellation and shutdown; verify against PostgreSQL |
| [`MailClient`](MailClient/README.md) / `MailClientJLink` | SMTP acceptance with Mailpit |
| [`Kafka`](Kafka/README.md) / `KafkaJLink` | Trace headers, exact offsets and retry with Apache Kafka |
| [`RabbitMQ`](RabbitMQ/README.md) / `RabbitMQJLink` | Publisher confirms, manual acknowledgement and requeue |
| [`WebSockets`](WebSockets/README.md) / `WebSocketsJLink` | Two clients, message scopes and disconnect cancellation |
| [`JWT`](JWT/README.md) / `JWTJLink` | Signed JWT verification, scoped claims, roles, OpenAPI and Swagger UI |
| [`FaultTolerance`](FaultTolerance/README.md) / `FaultToleranceJLink` | Asynchronous REST-client retry, timeout and cancellation |
| [`GraphQL`](GraphQL/README.md) / `GraphQLJLink` | Future data fetchers, mutations, request-local DataLoaders and errors |
| [`MetricsSupport`](MetricsSupport/README.md) | Completion-aware Metrics across JWT, Fault Tolerance and GraphQL |
| [`Support`](Support/README.md) | Shared Config, Health, coroutine tracing and verification |

## Prerequisites and build

Use JDK 25+, Docker for PostgreSQL, Mailpit, Kafka and RabbitMQ integration tests, and the included Maven 4 wrapper. These examples target the GuicedEE **2.6.0
development line**. Until those artifacts are published, install the matching GuicedEE
parent, BOMs and runtime dependencies into your local Maven repository first. In a prepared
DevSuite checkout, install the new Kotlin integration with:

```powershell
cd GuicedEE/kotlin
.\mvnw.cmd -B -ntp install
```

Then build the example reactor from `GuicedEE/examples/Kotlin`:

```powershell
.\mvnw.cmd -B -ntp verify
python scripts/verify-runtime.py
python scripts/verify-integrations.py --check-shutdown-regression
python scripts/verify-messaging.py
python scripts/verify-apis.py
```

On Linux/macOS use `./mvnw` and `python3`. Example artifact versions retain the repository's
`2.5.0` baseline; their GuicedEE dependencies use `2.6.0`. Publication is disabled for
these example modules. No Maven Central publication is needed for local development.

The feature parent imports the GuicedEE, test, Kotlin and coroutine BOMs, enforces Maven 4
and JDK 25, and compiles Kotlin before Java. `Basic` has separate main/test JPMS modules,
opens for Guice, Vert.x, REST and Jackson 3 Kotlin reflection, and dual SPI registration
in `module-info.java` and `META-INF/services`.

Moditect requires a fresh image directory. For an incremental build that keeps the existing
Moditect image, use `'-Dmoditect.skip=true'`; that image will still contain the earlier code.
To rebuild both images after changing source, choose a fresh Moditect destination:

```powershell
.\mvnw.cmd -B -ntp verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-next'
python scripts/verify-runtime.py --moditect-image Basic/target/jlink-image-next
python scripts/verify-integrations.py --moditect-directory jlink-image-next --check-shutdown-regression
python scripts/verify-messaging.py --moditect-directory jlink-image-next
python scripts/verify-apis.py --moditect-directory jlink-image-next
```

## Run the service

```powershell
$env:HTTP_HOST = '127.0.0.1'
$env:HTTP_PORT = '8080'
$env:HTTPS_ENABLED = 'false'
$env:VERTX_CLUSTER_ENABLED = 'false'
$env:TELEMETRY_ENABLED = 'false'
.\Basic\target\jlink-image\bin\kotlin-basic-example.bat
```

The equivalent Maven jlink launcher is
`.\BasicJLink\target\maven-jlink\default\bin\example.bat`. On Linux/macOS, export the
same settings and use the launcher without `.bat`.

Request `GET http://127.0.0.1:8080/kotlin/hello/Ada`:

```json
{"message":"Hello, Ada","language":"Kotlin"}
```

An event-bus request to `kotlin.hello` with the body `"Linus"` replies with `"Hello, Linus"`.
It uses a string reply so this example needs no custom event-bus codec for `Greeting`.

## Verification

`mvnw verify` runs the JUnit integration test against actual GuicedEE discovery, HTTP and
event-bus dispatch. It sends concurrent HTTP requests, checks their JSON and call-scope
isolation, then verifies that lifecycle shutdown waits for suspended coroutine cancellation
cleanup before Vert.x closes. Tests bootstrap and destroy the context directly.

`python scripts/verify-runtime.py` validates the complete generated module path and runs
the same checks on the module path and through **both generated launchers**. Results and
logs are written beneath `target/runtime-verification-*/`. Each launcher also accepts
`--verify` to run this check on an ephemeral localhost port and exit.

Both images contain the application and its resolved runtime modules, with service binding.
The Maven jlink example uses ZIP compression (`2`), because constant-string-sharing
compression (`1`) fails on this Kotlin application with the tested JDK 25. The existing
Maven plugin version is retained.

`Future` completion remains the boundary for REST and event-bus replies. Coroutine
cancellation is explicit through `GuicedCoroutines.start`, or managed during shutdown;
an HTTP disconnect does not automatically cancel an ordinary Vert.x `Future`.

The REST-client and persistence examples opt into `com.guicedee:kotlin-mutiny`. Its JPMS
wrapper preserves upstream coroutine adapters while excluding Mutiny's split-package
language conveniences and their dependent `multiSuspend` builder. See the integration
READMEs for annotation targets, entity conventions, transaction ownership, and validation.
