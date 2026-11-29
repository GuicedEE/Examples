# Kotlin integration validation

Validated locally on 2026-11-15 using Windows, JDK 25, Maven 4.0.0-rc-7, Guiced 2.6.0
development artifacts, Kotlin 2.4.21, coroutines 1.11.0 and Mutiny 3.3.1.

| Check | Result |
| --- | --- |
| Complete Kotlin examples reactor | All 16 projects pass `verify` |
| Example JUnit scenarios | 8 passed (Support plus seven applications); no failures, errors or skips |
| REST-client | Real local HTTP upstream, concurrent requests, Kotlin DTO defaults, 503 propagation, cancellation and recovery |
| Persistence | Real PostgreSQL 17 with SCRAM; concurrent HTTP writes/reads, commit, rollback, explicit cancellation and shutdown cleanup |
| Database state after shutdown | Independent JDBC and psql checks see exactly the two successful writes |
| Module-path runtime checks | All seven applications pass |
| Generated launchers | All seven Moditect and all seven Maven jlink launchers pass |
| Old shutdown-order regression | Temporary old-priority runtime is rejected by the persistence cleanup assertion |
| MailClient | Real Mailpit SMTP acceptance and content inspection, invalid recipient, trace parentage, cancellation and SMTP use during shutdown cleanup |
| Kafka | Real Apache Kafka 4.2.2; trace headers, exact offsets, failed work retry, cancellation and an uncommitted shutdown record |
| RabbitMQ | Real RabbitMQ 4.4.0 image pinned by digest; confirms, trace headers, ack/nack, retry, cancellation and shutdown requeue |
| WebSockets | Two real clients; overlapping messages, scoped state, separate traces, processing failure, disconnect cancellation and shutdown |
| Config / Health | Injected system-property overrides; HTTP readiness UP/DOWN/UP while liveness remains UP |
| Telemetry local suite | 18 tests pass, including the W3C propagation regression and existing workspace tests |
| Guice provider multibinding | 2 new regression tests and 8 existing scope tests pass |
| Kafka shutdown | 2 focused tests pass: wait for closure, close shared clients once, and report failures after other closes finish |

The Kotlin lifecycle hook now drains jobs before persistence closes. The transaction example
retains the cleanup wait while cancelling its child work, so the enclosing Future completes
after rollback/session close. The PostgreSQL module explicitly resolves SCRAM. Hibernate's
JPMS wrapper includes the identity-generation export and handles absent optional `orm.xml`
resources correctly inside linked images.

The static creator validator confirms the main/test package split and test module declarations.
Its local-file warnings for wrapper, Java level, BOM import and JUnit version refer to
configuration inherited from `Kotlin/` and the examples parent. The effective Maven model
and dependency tree confirm Java 25, Guiced 2.6.0, JUnit 6.1.3 and Mockito 5.24.0.

For the four new applications, the validator cannot follow the Java bootstrap's delegation
to Kotlin `ExampleBoot`, or find lifecycle implementations in Kotlin sources. `Support` is
a library without a main. Their bootstrap, SPI discovery and reflection access are exercised
by the actual modular and linked-image runs; these static-tool limitations are not reported
as a clean validator pass.

The new runtime checks found and fixed platform defects required by these examples:
the telemetry SDK now configures the W3C trace-context propagator; Guice avoids binding its
provider collection alias to itself; Kafka and Testcontainers wrappers expose the APIs used
by their modular consumers; RabbitMQ registers each connection once across its consumer and
publisher discovery passes; Kafka shutdown waits for clients before Vert.x executors stop.

The messaging verification script passes 30 checks. It independently reads Kafka group
offsets (committed 3, log end 4, lag 1) and RabbitMQ queue state (one ready, zero unacknowledged)
after each application stops. It also rejects executor-rejection errors and failed shutdown
hooks even when the JVM exit code is zero. RabbitMQ readiness waits for its startup log before
using CLI probes, avoiding an Erlang cookie ownership race during container initialization.

Reproduce from the examples root on a prepared checkout with a fresh image-directory suffix.

```powershell
.\mvnw.cmd -B -ntp verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-check'
python Kotlin/scripts/verify-runtime.py --moditect-image Kotlin/Coroutines/target/jlink-image-check
python Kotlin/scripts/verify-integrations.py --moditect-directory jlink-image-check --check-shutdown-regression
python Kotlin/scripts/verify-messaging.py --moditect-directory jlink-image-check
```

Docker must be available. The integration script creates and removes only its own disposable
PostgreSQL container; the JUnit test independently owns its Testcontainers database.
Machine-readable results and detailed logs are retained under `Kotlin/target/runtime-verification-*`
and `Kotlin/target/integration-verification-*`, plus `Kotlin/target/messaging-verification-*`.

Latest successful local result directories:

- `Kotlin/target/messaging-verification-20261115-214534-490350`: 30 checks.
- `Kotlin/target/integration-verification-20261115-214153-365550`: 16 checks, including the expected old-shutdown-order failure.
- `Kotlin/target/runtime-verification-20261115-214153-327781`: 6 checks.

The broader telemetry suite needs local-only startup settings in this checkout:
`-DVERTX_CLUSTER_ENABLED=false -DVERTX_EVENTBUS_CLUSTER_PUBLIC_PORT=0 -DHTTP_PORT=0 -DHTTPS_ENABLED=false`.
The explicit public event-bus port avoids an older scanned annotation's `-1` default, which
Vert.x 5.2 rejects. No unrelated Vert.x source or test configuration was changed for that run.

These are local results, with Central publication deferred.
