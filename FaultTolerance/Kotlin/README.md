# Kotlin Fault Tolerance with REST Client

An injected `ResilientService` exposes ordinary `Uni<UpstreamReply>` methods with `@Retry`
and `@Timeout`. The class and intercepted methods are `open` for Guice AOP. Each cold Uni
subscription starts managed coroutine work and awaits an injected Guiced REST client;
REST endpoints continue to return `Future<UpstreamReply>`.

`GET /kotlin/resilience/retry` retries a failed GET twice, with nonblocking delay.
`GET /kotlin/resilience/timeout` imposes a 150 ms deadline. Cancellation of the subscription
explicitly cancels its `CoroutineCall`; suspending cleanup finishes before the operation
timer stops. A timeout reports its result at the deadline, so application cleanup can finish
after the caller receives the timeout. Cancellation does not promise to undo a remote
side effect or abort every underlying network operation.

This example covers the module's asynchronous Retry and Timeout support. The current
CircuitBreaker, Fallback and Bulkhead interceptors have synchronous invocation semantics;
they are not demonstrated as async completion policies. Annotations are not placed on
`suspend` methods. Retries use an idempotent GET; retrying writes requires an application
idempotency strategy.

Build from the examples root:

```powershell
.\mvnw.cmd -B -ntp verify -pl FaultTolerance/Kotlin,FaultTolerance/Kotlin/JLink -am '-Dmaven.test.failure.ignore=false' '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-ft'
.\FaultTolerance\Kotlin\target\jlink-image-ft\bin\kotlin-faulttolerance-example.bat --verify
.\FaultTolerance\Kotlin\JLink\target\maven-jlink\default\bin\example.bat --verify
```

For service startup use the [shared local settings](../../Metrics/Kotlin/README.md) and set
`KOTLIN_RESILIENCE_BASE` to an upstream base URL. Its `/flaky` and `/slow` GET routes should
return JSON such as `{"message":"ready"}`. Verification supplies a real loopback HTTP
fixture with controlled 503 responses and pending requests; Docker is not needed.

The scenario checks retry counts, independent resubscriptions, exhausted 503 propagation,
deadline cancellation, cleanup, no retry after cancellation and recovery. It also checks
Config/Health and [Metrics](../../Metrics/Kotlin/README.md), including one observation for
each attempt and shared failure/cancellation/shutdown checks. The fixture closes all of
its pending connections during teardown.
