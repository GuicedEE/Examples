# Kotlin REST-client example

An ordinary Guiced `@Endpoint` field injects `RestClient<Void, Customer>`. Its lazy
`send()` operation returns a Mutiny `Uni`; the Kotlin service awaits it with upstream
`awaitSuspending()`. The REST resource returns `Future<Customer>` through `GuicedCoroutines`.

```kotlin
@field:Inject
@field:Named("kotlin-customers")
@field:Endpoint(url = "\${KOTLIN_CUSTOMER_BASE:http://127.0.0.1:8081}/customers/{name}")
lateinit var client: RestClient<Void, Customer>

suspend fun fetch(name: String): Customer =
    client.pathParam("name", name).send().awaitSuspending()
```

Field use-site targets make the annotations visible to the existing Java field scanner.
Jackson 3's Kotlin module deserializes the immutable DTO, including its default `language`.

## Build and run

Use the JDK 25 / Maven 4 setup and locally installed Guiced 2.6.0 dependencies described
in [the Kotlin parent README](../../Kotlin/README.md). From the examples root:

```powershell
.\mvnw.cmd -B -ntp -pl RestClient/Kotlin,RestClient/Kotlin/JLink -am verify
$env:KOTLIN_CUSTOMER_BASE = 'http://127.0.0.1:8081'
$env:HTTP_PORT = '8080'
$env:HTTPS_ENABLED = 'false'
$env:VERTX_CLUSTER_ENABLED = 'false'
$env:TELEMETRY_ENABLED = 'false'
.\RestClient\Kotlin\target\jlink-image\bin\kotlin-restclient-example.bat
```

The upstream server should return JSON such as `{"name":"Ada"}` for `/customers/Ada`.
`GET http://127.0.0.1:8080/kotlin/customers/Ada` returns
`{"name":"Ada","language":"Kotlin"}`. The alternative Maven jlink launcher is
`RestClient/Kotlin/JLink/target/maven-jlink/default/bin/example.bat`.
Use `./mvnw` and launchers without `.bat` on Linux/macOS.

The JUnit test boots an ephemeral upstream server and the real Guiced REST runtime.
It verifies concurrent requests, path substitution, JSON defaults, a 503 response, explicit
coroutine cancellation, and a successful subsequent request. Both launchers accept
`--verify` to run the same local scenario and exit. No public API or external credentials
are needed for verification.

Cancellation stops the coroutine's Uni subscription; it does not promise to abort an
already issued network request. Returning a Future also does not automatically connect
an inbound HTTP disconnect to coroutine cancellation.
