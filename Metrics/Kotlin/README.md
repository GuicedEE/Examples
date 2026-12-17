# Metrics for suspending Kotlin examples

The standalone demo uses the metrics module shared by JWT, Fault Tolerance, and GraphQL.
The module builds on [Kotlin support](../../Kotlin/Support/README.md) for Config,
Health and Telemetry, and adds the injectable Guiced Metrics registry and `/metrics`.
`MetricsBoot` registers the shared modules for scanning; dual-registered lifecycle hooks
mark the application ready after startup and clear readiness during shutdown.

`OperationMetrics.measure(Operation.QUERY) { ... }` wraps suspending work. It counts
started, succeeded, failed and cancelled operations, exposes an active gauge, and records
duration through the body's `finally` cleanup. A finite operation enum prevents metric
names from containing request subjects, tokens, GraphQL text or arbitrary URLs.

Metrics use the shared Dropwizard registry provided by `com.guicedee:metrics` and are
exported by its Prometheus handler. Duration snapshots are **nanoseconds**, matching the
current exporter; the `duration_count` series counts completed observations. These are
application-operation metrics: authentication rejection before resource dispatch is not
a successful profile invocation, and each REST retry is a separate attempt.

Guiced's current `@Timed` interceptor measures synchronous method invocation. Applying
it to a method returning a Future/Uni does not time asynchronous completion. The explicit
suspending wrapper is deliberate; it also avoids intercepting compiled `suspend` methods.

Every application's executable verification checks real registry values and the HTTP scrape,
an active observation before completion, elapsed suspension time, failure, explicit
cancellation and shutdown cleanup. Existing examples continue to use `Support` directly.

For local application runs, set `HTTP_HOST=127.0.0.1`, `HTTP_PORT=8080`,
`HTTPS_ENABLED=false`, `VERTX_CLUSTER_ENABLED=false`, `VERTX_EVENTBUS_CLUSTER_PUBLIC_PORT=0` and, if no collector is running,
`TELEMETRY_ENABLED=false`. The examples use the same deployment configuration conventions
as the other Kotlin modules. `/health/live`, `/health/ready` and `/metrics` are available.
Readiness here means initialized and administratively enabled, not remote-dependency polling.

## Run the standalone demo

The launcher measures an operation that suspends, prints the completed timer observation,
and exits. Run the following commands from the examples root.

```sh
./mvnw -B -ntp -pl Metrics/Kotlin/JLink -am package
./Metrics/Kotlin/JLink/target/maven-jlink/default/bin/example
```

With the [Native Image prerequisites](../../tools/native-image/README.md), build and run
the same entry point as a native executable.

```sh
python3 tools/native-image/build.py Metrics/Kotlin
./Metrics/Kotlin/target/native-image/kotlin-metrics-support
```
