# Guiced Native Image examples

Each runnable example has a Native Image build target. The shared builder uses
GraalVM Native Image and the `guiced.net:native-image` adapter to produce an executable.

The [coverage ledger](COVERAGE.md) maps each build target to its launch class, fixture, expected result and packaging.

| Example | What it demonstrates |
| --- | --- |
| [Inject](../../Inject/NativeImage) | Guice bindings, singleton reuse, a post-startup hook, and a Guice interceptor prepared at image build time |
| [REST](../../Rest/NativeImage) | A Jakarta REST resource discovered through `IGuiceDiscovery`, served by Vert.x |

## Build an example

Use Maven 4 with `JAVA_HOME` set to a GraalVM JDK 25 installation that includes `native-image`.
Install your platform's native C toolchain and make the matching Guiced artifacts, including
`guiced.net:native-image`, available in your Maven repository. For local snapshot development,
install the corresponding framework modules from the same checkout before building the examples.
[GraalVM Native Image prerequisites](https://docs.oracle.com/en/graalvm/jdk/25/docs/reference-manual/native-image/)

Use Python 3.9+ to list the native build targets and build an executable from the
example's application JAR. Run these commands from the examples root.

```sh
python3 tools/native-image/build.py --list
python3 tools/native-image/build.py Health/Basic
./Health/Basic/target/native-image/health-basic-example
```

```sh
curl --fail http://localhost:8080/health/live
```

Select an application by its `Service/Example` path. The builder reads the entry point
from its adjacent `JLink/pom.xml` and writes the executable and any accompanying
libraries under the application's `target/native-image/`. Keep those libraries beside
the executable. Older commands that pass `Service/Example/JLink` still write to that
jlink module's `target/native-image/`.

Use the original example’s runtime settings and service prerequisites. Database, messaging,
and SMTP examples use their configured external services. Set `METRICS_PROMETHEUS_ENABLED=true`
when scraping the Metrics example. If the Cerial device uses a different path, set
`CERIAL_PORT_1_DEVICE` to that path.

To pass options to GraalVM, repeat `--native-option` with an equals sign.

```sh
python3 tools/native-image/build.py Health/Basic --native-option=-Ob --native-option=--parallelism=4
```

The builder uses its own temporary module path and generates an `IGuiceDiscovery` provider
from the selected application JAR. Its hosted `GuiceNativeConfiguration` registers reflective
access, resources, and the interceptor methods used by the examples. Native startup uses SPI
discovery, and creates the Guice injector and application services at run time.

## Additional capabilities

| Build target | What to try |
| --- | --- |
| `Persistence/Redis` | Start Redis on port 6379, or set `REDIS_HOST` and `REDIS_PORT`. The executable writes a greeting with a short expiry, reads it back, and exits. |
| `Vertx/Grpc` | Run the executable on a free local port. It installs a Greeter through the Guiced gRPC service SPI, calls it with the injected client, prints the reply, and exits. Set `GRPC_EXAMPLE_PORT` to override 50051. |
| `Representations/Formats` | Run the executable to round-trip a contact through JSON, XML, and an Excel workbook. |
| [OpenAPI/DocumentMerge](../../OpenAPI/DocumentMerge/README.md) | Fetch and merge two loopback OpenAPI documents into the local document. |
| [RestClient/ReusableUrls](../../RestClient/ReusableUrls/README.md) | Resolve a registered base URL and call two relative endpoints. |
| [ServiceDiscovery/Consul](../../ServiceDiscovery/Consul/README.md) | Register an HTTP service with Consul, discover it by name, and look up its URL in the Guiced service registry. |

Authentication examples use the configuration in their `package-info.java` files.
The htpasswd, htdigest, and property-file demos include sample credentials in
`src/main/resources`. Set `EXAMPLE_JWT_SECRET` for the Java JWT, ABAC, and Vert.x
Auth demos. For local testing, generate a value with `openssl rand -hex 32`.
LDAP and OAuth2 need their configured identity services.

## Standalone Inject and REST examples

Build the two small examples from the examples root with the Maven profile.

```sh
mvn -B -ntp -Pnative -pl Inject/NativeImage,Rest/NativeImage -am package
```

Select just `Inject/NativeImage` or `Rest/NativeImage` with `-pl` to build one executable.

```sh
./Inject/NativeImage/target/inject-native-example
```

The program prints `[PostStartup] Guiced injector is ready!`,
`[scope] Greeter singleton reused`, and `[intercepted] Hello, World!` before it shuts down.

```sh
./Rest/NativeImage/target/rest-native-example
```

Send a request from a second terminal.

```sh
curl --fail http://127.0.0.1:8080/hello/World
```

The endpoint returns `Hello, World!`. Set `HTTP_PORT` to use a different port.
Stop the server with Ctrl+C.

## Discovery and metadata

Both examples use `@GuiceOptions(discoveryMode = SPI)` and register their providers in
`module-info.java` and `META-INF/services`. The REST discovery provider supplies the resource class
to Guiced. Its native configuration registers the resource for reflective construction and
invocation. The Inject example uses the same method matcher for its runtime interceptor binding and
its build-time `GuiceNativeConfiguration`.

The `native` Maven profile invokes `native-image` on the module path. The Guice injector, startup
hook, and HTTP server are created when the executable runs.

## Shared build inputs and per-example evidence

Family builds can use the same pinned framework repository and GraalVM installation.
Use a clean Examples checkout and a separate evidence directory per target. With the
candidate artifacts installed, the following example records the resolved application,
SDK and dependency JAR hashes, generated source hashes, native arguments and executable hash.

```sh
mkdir -p evidence/inject
python3 -B tools/native-image/check-inventory.py
python3 -B tools/native-image/build.py Inject/NativeImage \
  --inputs-file evidence/inject/inputs.json \
  --native-option=--exact-reachability-metadata=com.guicedee.examples \
  --native-option=--verbose > evidence/inject/build.log 2>&1
tar -C Inject/NativeImage/target/native-image -czf evidence/inject/linux-x86_64.tar.gz .
```

Repeat with `Rest/NativeImage` in its own directory for the HTTP control. Publish
the archive, inputs, build log and workload result together. The archive preserves
executable permissions and accompanying libraries. The manifest uses `${BUILD_DIR}`
for the temporary build directory and `${EXAMPLES}` for the checkout root. Run each
fixture with its own temporary directory and runtime configuration. Record the
observed response or output, process exit and fixture cleanup with that target.
