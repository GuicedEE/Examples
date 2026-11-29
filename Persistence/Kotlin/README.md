# Kotlin Hibernate Reactive example

This application uses Guiced's `DatabaseModule`, the injected Hibernate Reactive
`Mutiny.SessionFactory`, and PostgreSQL. Kotlin REST endpoints keep their `Future<T>`
return type. Repository functions suspend while the database works.

`Note` is an open, mutable JPA entity with a no-argument constructor and an identity-generated
ID. Request/response DTOs are immutable data classes. The JPMS descriptor opens the entity
package to Hibernate and the DTOs to Jackson 3 and Kotlin reflection. The database module
is registered through both JPMS and `META-INF/services`.
The descriptor explicitly requires `com.ongres.scram.client` so PostgreSQL SCRAM authentication
also works on the module path and inside linked runtime images.

## Transaction and cancellation ownership

The repository's transaction helper keeps database work attached to the calling coroutine:

```kotlin
suspend fun <T> transaction(work: suspend (Mutiny.Session) -> T): T = coroutineScope {
    val owner = this
    withContext(NonCancellable) {
        factory.withTransaction<T> { session, _ ->
            uni(owner) { work(session) }
        }.awaitSuspending()
    }
}
```

Cancellation reaches the `owner` and its child doing the database work. The enclosing
Hibernate operation stays awaited until rollback and session close complete. This avoids
completing the outward Future while asynchronous transaction cleanup is still running.
`NonCancellable` protects that wait, not the transaction's work. Database operations must
remain on the owning Vert.x context and execute sequentially within a shared session.
Use separate sessions for independent concurrent operations.

Normal application shutdown drains coroutine work before persistence pools and Vert.x.
The configured coroutine shutdown timeout still bounds cleanup; an unresponsive database
can exceed it. The example's test verifies cleanup against a responsive real database.

## Build and run

Use JDK 25, the Maven 4 wrapper, and locally installed Guiced 2.6.0 dependencies,
including the updated Kotlin runtime and Hibernate JPMS wrapper. Docker is required for
the JUnit test; it creates and removes its own PostgreSQL 17 container. Docker absence
fails the prerequisite instead of silently skipping database coverage.

From the examples root:

```powershell
.\mvnw.cmd -B -ntp -pl Persistence/Kotlin,Persistence/Kotlin/JLink -am verify
$env:KOTLIN_DB_URL = 'jdbc:postgresql://127.0.0.1:5432/kotlin_example'
$env:KOTLIN_DB_USER = 'postgres'
$env:KOTLIN_DB_PASSWORD = 'postgres'
$env:HTTP_PORT = '8080'
$env:HTTPS_ENABLED = 'false'
$env:VERTX_CLUSTER_ENABLED = 'false'
$env:TELEMETRY_ENABLED = 'false'
.\Persistence\Kotlin\target\jlink-image\bin\kotlin-persistence-example.bat
```

Use your development database credentials. Hibernate updates the example's `kotlin_notes`
table on startup. `POST /kotlin/notes` with `{"text":"Hello from Kotlin"}` returns the saved
ID and text. `GET /kotlin/notes/{id}` loads it through a new transaction.
The alternative launcher is `Persistence/Kotlin/JLink/target/maven-jlink/default/bin/example.bat`.
Use `./mvnw` and launchers without `.bat` on Linux/macOS.

## Verification

The test exercises concurrent HTTP writes and reads, committed rows, rollback after a
flushed write fails, explicit cancellation of a flushed write, and shutdown with another
write still active. Cancellation cleanup executes a real query while the session is open.
An independent JDBC connection checks the committed row count after the application stops;
only the two successful HTTP writes may remain.

`--verify` runs this scenario against the configured database and inserts two uniquely named
example rows. Prefer `python Kotlin/scripts/verify-integrations.py --examples persistence --check-shutdown-regression`
from the examples root: it supplies a disposable database and runs the module path and both packaged
launchers. The regression option also runs a temporary runtime copy with the former shutdown
priority and requires the scenario to reject that order. Installed artifacts stay unchanged.
