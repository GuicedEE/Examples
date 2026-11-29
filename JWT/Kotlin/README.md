# Kotlin JWT, OpenAPI and Swagger UI

`GET /kotlin/profile` returns the verified caller's subject, groups and greeting as a Kotlin
DTO through `Future<Profile>`. Vert.x's JWT handler verifies the signature, issuer, audience
and expiry before REST dispatch. `@RolesAllowed("reader")` enforces the role. Inside the
managed coroutine, the verified user is bridged to MicroProfile JWT; a call-scoped Kotlin
object receives `@field:Claim` and `JsonWebToken`. The previous JWT context is restored in
`finally`, after suspension, so overlapping requests retain separate identities.

Swagger v3 annotations on the resource document the DTO and bearer security scheme.
`/openapi.json`, `/openapi.yaml` and `/swagger/` are served by Guiced's existing modules.
Kotlin packages are opened for Guice, REST and Jackson 3. There is no direct annotated
`suspend` endpoint dispatch and no token issuance endpoint.

Build from the examples root with JDK 25 and the Maven 4 wrapper:

```powershell
.\mvnw.cmd -B -ntp verify -pl JWT/Kotlin,JWT/Kotlin/JLink -am '-Dmaven.test.failure.ignore=false' '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-jwt'
.\JWT\Kotlin\target\jlink-image-jwt\bin\kotlin-jwt-example.bat --verify
.\JWT\Kotlin\JLink\target\maven-jlink\default\bin\example.bat --verify
```

For normal service startup, use the [shared local settings](../../Metrics/Kotlin/README.md)
and set `EXAMPLE_JWT_PUBLIC_KEY` to the path of your RSA public PEM file. Supply an RS256
token with issuer `kotlin-example`, audience `kotlin-api` and `groups: ["reader"]`.
The corresponding `VERTX_AUTH_JWT_*` settings can override the annotation configuration.
Private signing keys stay outside the service. The verification fixture generates a fresh
RSA pair, writes only its public key to a temporary file, and deletes that file afterwards.

The JUnit scenario and both launchers exercise genuine signature verification; missing,
malformed, forged, expired, wrong-issuer and wrong-audience rejection; role denial; two
overlapping identities; cleanup; generated response/security schemas and Swagger UI.
They also verify Config/Health, W3C trace parentage and [completion Metrics](../../Metrics/Kotlin/README.md).
Metrics and spans are checked for token/subject leakage. Ordinary Future responses do not
automatically cancel work on HTTP disconnect; explicit cancellation and shutdown are tested.
