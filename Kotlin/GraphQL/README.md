# Kotlin GraphQL with request-local DataLoaders

`BookSchema` contributes SDL and wiring through GuicedEE's existing schema SPI. Suspending
query and mutation work returns ordinary Vert.x Futures through `GuicedCoroutines`; the
module's `VertxFutureAdapter` handles them. `AuthorLoaders` creates a fresh DataLoader for
each HTTP request, with asynchronous batched loading and duplicate-key caching.

The catalog is deliberately in memory. `Persistence/` remains the separate Hibernate
Reactive transaction example. This example exercises GraphQL dispatch, mutation visibility
and batching without a database prerequisite. It does not add subscriptions or a Flow-to-
Publisher adapter. See the [Vert.x GraphQL documentation](https://vertx.io/docs/vertx-web-graphql/java/)
for those transport contracts.

POST JSON to `/graphql`:

```json
{"query":"{ books { id title author { id name } } }"}
```

```json
{"query":"mutation Rename($name: String!) { renameAuthor(name: $name) { id name } }","variables":{"name":"Grace"}}
```

The nullable `failure` query field demonstrates an asynchronous resolver error with partial
data: `{ books { id } failure }`. It reports an error without discarding successful siblings.
The service is a local demonstration, with no authentication on its GraphQL mutation.

Build from `Kotlin/`:

```powershell
.\mvnw.cmd -B -ntp verify -pl GraphQL,GraphQLJLink -am '-Dmaven.test.failure.ignore=false' '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-image-graphql'
.\GraphQL\target\jlink-image-graphql\bin\kotlin-graphql-example.bat --verify
.\GraphQLJLink\target\maven-jlink\default\bin\example.bat --verify
```

For service startup use the [shared local settings](../MetricsSupport/README.md) and set
`GRAPHQL_WS_ENABLED=false` for this HTTP-only example. GraphiQL remains disabled by default.
The main and test JPMS modules are separate, and both schema/DataLoader providers have
`provides` and `META-INF/services` registrations.

Verification uses real HTTP requests, checks Future resolution, one batch for repeated
author keys, a mutation followed by a fresh cache, overlapping requests, partial resolver
errors and schema validation errors. It also checks Config/Health, W3C parentage and
[completion Metrics](../MetricsSupport/README.md), with no query text or author values
in application metric names or span attributes.
