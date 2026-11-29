# GuicedEE Native Image examples

These examples build standalone executables with GraalVM Native Image and the optional
`guiced.net:native-image` adapter.

| Example | What it demonstrates |
| --- | --- |
| [Inject](Inject) | Guice bindings, a post-startup hook, and a Guice interceptor prepared at image build time |
| [REST](Rest) | A Jakarta REST resource discovered through `IGuiceDiscovery`, served by Vert.x |

## Native builds of the jlink applications

Use Maven 4 with `JAVA_HOME` set to a GraalVM JDK 25 installation that includes `native-image`.
Install your platform's native C toolchain and make the matching GuicedEE artifacts, including
`guiced.net:native-image`, available in your Maven repository. For local snapshot development,
install the corresponding framework modules from the same checkout before building the examples.
[GraalVM Native Image prerequisites](https://docs.oracle.com/en/graalvm/jdk/25/docs/reference-manual/native-image/)

Use Python 3.9+ to list the Java and Kotlin jlink launchers and build a native executable
from the same application JAR. Run these commands from the examples root.

```sh
python3 NativeImage/build.py --list
python3 NativeImage/build.py Health/BasicJLink
./Health/BasicJLink/target/native-image/health-basic-example
```

```sh
curl --fail http://localhost:8080/health/live
```

The build reads the entry module, main class, and application artifact from the selected
jlink module. It writes the executable and any accompanying native libraries to that
module’s `target/native-image/` directory. Keep those libraries beside the executable.
Use the original example’s runtime settings and service prerequisites. Database, messaging,
and SMTP examples use their configured external services. Set `METRICS_PROMETHEUS_ENABLED=true`
when scraping the Metrics example. If the Cerial device uses a different path, set
`CERIAL_PORT_1_DEVICE` to that path.

To pass options to GraalVM, repeat `--native-option` with an equals sign.

```sh
python3 NativeImage/build.py Health/BasicJLink --native-option=-Ob --native-option=--parallelism=4
```

The builder uses its own temporary module path and generates an `IGuiceDiscovery` provider
from the selected application JAR. Its hosted `GuiceNativeConfiguration` registers reflective
access, resources, and the interceptor methods used by the examples. Native startup uses SPI
discovery, and creates the Guice injector and application services at run time.

## Standalone Inject and REST examples

Build the two small examples from the examples root with the Maven profile.

```sh
mvn -B -ntp -f NativeImage/pom.xml -Pnative package
```

Add `-pl Inject` or `-pl Rest` to build one executable.

```sh
./NativeImage/Inject/target/inject-native-example
```

The program prints `[PostStartup] GuicedEE injector is ready!` and
`[intercepted] Hello, World!`, then shuts down.

```sh
./NativeImage/Rest/target/rest-native-example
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
to GuicedEE. Its native configuration registers the resource for reflective construction and
invocation. The Inject example uses the same method matcher for its runtime interceptor binding and
its build-time `GuiceNativeConfiguration`.

The `native` Maven profile invokes `native-image` on the module path. The Guice injector, startup
hook, and HTTP server are created when the executable runs.
