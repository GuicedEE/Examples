# Kotlin integration validation

Validated locally on 2026-11-15 using Windows, JDK 25, Maven 4.0.0-rc-7, GuicedEE 2.6.0
development artifacts, Kotlin 2.4.21, coroutines 1.11.0 and Mutiny 3.3.1.

| Check | Result |
| --- | --- |
| Complete Kotlin examples reactor | All 7 projects pass `verify` |
| Basic, REST-client and persistence JUnit scenarios | 3 passed; no failures, errors or skips |
| REST-client | Real local HTTP upstream, concurrent requests, Kotlin DTO defaults, 503 propagation, cancellation and recovery |
| Persistence | Real PostgreSQL 17 with SCRAM; concurrent HTTP writes/reads, commit, rollback, explicit cancellation and shutdown cleanup |
| Database state after shutdown | Independent JDBC and psql checks see exactly the two successful writes |
| Module-path runtime checks | All three applications pass |
| Generated launchers | All three Moditect and all three Maven jlink launchers pass |
| Old shutdown-order regression | Temporary old-priority runtime is rejected by the persistence cleanup assertion |
| Upstream Kotlin runtime suite | 10 core and 5 Mutiny tests pass |
| Hibernate scanner suite | 8 tests pass, including absent and present `jrt:` resources |

The Kotlin lifecycle hook now drains jobs before persistence closes. The transaction example
retains the cleanup wait while cancelling its child work, so the enclosing Future completes
after rollback/session close. The PostgreSQL module explicitly resolves SCRAM. Hibernate's
JPMS wrapper includes the identity-generation export and handles absent optional `orm.xml`
resources correctly inside linked images.

The static creator validator confirms the main/test package split, opens, and bootstrap.
Its local-file warnings for wrapper, Java level, BOM import and JUnit version refer to
configuration inherited from `Kotlin/` and the examples parent. The effective Maven model
and dependency tree confirm Java 25, GuicedEE 2.6.0, JUnit 6.1.3 and Mockito 5.24.0.

Reproduce on a prepared checkout with a fresh image-directory suffix:

```powershell
.\mvnw.cmd -B -ntp verify '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-check'
python scripts/verify-runtime.py --moditect-image Basic/target/jlink-image-check
python scripts/verify-integrations.py --moditect-directory jlink-image-check --check-shutdown-regression
```

Docker must be available. The integration script creates and removes only its own disposable
PostgreSQL container; the JUnit test independently owns its Testcontainers database.
Machine-readable results and detailed logs are retained under `target/runtime-verification-*`
and `target/integration-verification-*`. These are local results, with Central publication deferred.
