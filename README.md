# Guiced Examples

Open a service folder to find its runnable examples. Each example has its own Maven
module. Maven jlink launchers live in a `JLink/` subdirectory of the application
they package. Dedicated GraalVM demos with their own source live in `NativeImage/`
under the service.

## Prerequisites

- **JDK 25+**
- **Maven 4** (or use the Maven wrapper)
- The examples' Maven settings automatically enable the public Guiced release and snapshot repositories.

## Startup and discovery

Executable Guiced examples use `com.guicedee.guicedinjection.GuiceApplication.run(Runnable)`:

```java
GuiceApplication.run(() -> {
    IGuiceContext.registerModule("your.jpms.module");
    IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
});
```

The module name matches `module-info.java`. Preparation enables annotation, method, and field
discovery before injection. The runner waits for asynchronous startup to complete; failed startup
runs cleanup and exits the process unsuccessfully. Service lookup and demonstration code run after
the runner returns. The JWT bridge demonstration creates and closes its own Vert.x instance.

The Java 25 baseline uses ClassGraph 6.0.0 from the Guiced BOM. Scanner sources are explicit;
the runtime enables classpath and non-system modules. Consumers use `ClassLoading` for runtime
classes and `getAll...` / `getDirect...` metadata queries as appropriate. Live scan JSON caching
is no longer available. The examples do not pin an older ClassGraph artifact.

The CDI example declares `com.guicedee:cdi` and `requires com.guicedee.cdi` for Jakarta
injection and scopes. The other Guice examples use `com.google.inject` injection annotations
so their fields do not depend on an undeclared CDI bridge.

SPIs are registered in both `module-info.java` and `META-INF/services` so discovery works on
the module path and classpath. Programmatic configuration uses `Environment.getSystemPropertyOrEnvironment`,
including `.env.local` / `.env` precedence and placeholder resolution.

In-process tests bootstrap the context directly, enable scanning, await `getLoadingFinished()`,
and destroy it after the test. They do not invoke the process-owning `main()` entry point.

## Building

All modules inherit the examples parent, which aligns Java 25 compilation and ClassGraph 6
through the Guiced BOM. It also manages the current CDI, Kafka, IBM MQ, and mail-client coordinates
and copies runtime dependencies into `target/libs/${guiced.version}` for the Moditect images.

Compile the whole reactor and run the REST integration tests:

```bash
mvn -B -ntp test
```

Install example JARs without recreating their Moditect images:

```bash
mvn -B -ntp install -Dmoditect.skip=true
```

To build an individual example:

```bash
cd Rest/Basic
mvn -B -ntp package
```

Moditect creates a new runtime image during `package`; use `-Dmoditect.skip=true` for incremental JAR builds when an image already exists.

To validate all runtime images without replacing existing Moditect images, choose a fresh suffix:

```powershell
mvn -B -ntp -fae package '-Dexamples.runtimeImageDirectory=${project.build.directory}/jlink-validation-<suffix>' '-Dexamples.runtimeDependencyDirectory=${project.build.directory}/libs-validation-<suffix>'
```

The moditect jlink image is output to `target/jlink-image/`. Run with:

```bash
target/jlink-image/bin/<launcher-name>
```

## Examples

| Area | Services |
| --- | --- |
| Core and runtime | [Dependency injection](Inject/README.md), [CDI](CDI/README.md), [Configuration](Config/README.md), [Kotlin coroutines](Kotlin/README.md), [Vert.x](Vertx/README.md), [Fault Tolerance](FaultTolerance/README.md), [Service discovery](ServiceDiscovery/README.md), [Representations](Representations/README.md) |
| Web and APIs | [Web](Web/README.md), [REST server](Rest/README.md), [REST client](RestClient/README.md), [OpenAPI](OpenAPI/README.md), [GraphQL](GraphQL/README.md), [SOAP web services](WebServices/README.md), [WebSockets](WebSockets/README.md) |
| Security | [Authentication and authorization](Auth/README.md), [MicroProfile JWT](JWT/README.md) |
| Data and messaging | [Persistence](Persistence/README.md), [Hazelcast](Hazelcast/README.md), [Kafka](Kafka/README.md), [RabbitMQ](RabbitMQ/README.md), [IBM MQ](IBMMQ/README.md), [Mail client](MailClient/README.md), [Cerial](Cerial/README.md) |
| Observability | [Health](Health/README.md), [Metrics](Metrics/README.md), [Telemetry](Telemetry/README.md) |

Find Kotlin examples in the service folders or browse the [Kotlin index](Kotlin/README.md).

## WebAssembly

Follow the [WebAssembly examples](WebAssembly/README.md) to build a Java browser client
or a standalone Guice command for Wasmtime. The [WebAssembly repository](https://github.com/GuicedEE/WebAssembly)
owns the runtime, compiler integration and executable examples.

## GraalVM Native Image

Use the [Native Image builder](tools/native-image/README.md) with any runnable
Java or Kotlin example. Run `python3 tools/native-image/build.py --list` to list
application paths, then pass one path to build it.

```sh
python3 tools/native-image/build.py RestClient/ReusableUrls
./RestClient/ReusableUrls/target/native-image/restclient-reusable-urls-example
```

The [Consul service discovery example](ServiceDiscovery/Consul/README.md) uses Consul to register
and resolve a live HTTP service. The native guide also shows the runnable Redis, gRPC,
and JSON, XML, and Excel examples.

## jlink runtime images

Moditect builds a runtime image in the application's `target/jlink-image/` when its
POM configures that build. Every runnable application also has a `JLink/` module.
Most use the Maven jlink plugin to link the application into the image. The Oracle,
Cassandra, IBM MQ, and gRPC modules link the JDK and package the application and
dependency JARs alongside it because some dependencies use automatic JPMS modules. Both layouts
provide the same launcher path and a ZIP under the jlink module's `target/`.

Build a Maven jlink module and its reactor dependencies from the examples root.

```sh
./mvnw -B -ntp -pl Rest/Basic/JLink -am package
./Rest/Basic/JLink/target/maven-jlink/default/bin/example
```

On Windows, use `mvnw.cmd` and run the corresponding `example.bat` launcher.
