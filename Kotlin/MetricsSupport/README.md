# Metrics for suspending Kotlin examples

Shared by JWT, FaultTolerance and GraphQL. This library builds on `Support` for Config,
Health and Telemetry, and adds the injectable GuicedEE Metrics registry and `/metrics`.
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

GuicedEE's current `@Timed` interceptor measures synchronous method invocation. Applying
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
