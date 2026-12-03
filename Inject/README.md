# Dependency injection examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Bootstrap Guice, bind services, and exercise lifecycle hooks |
| [NativeImage](NativeImage/) · [jlink](NativeImage/JLink/) | Register Guice bindings and an interceptor for GraalVM Native Image |

The [Native Image guide](../tools/native-image/README.md#standalone-inject-and-rest-examples) has the build and run commands for the standalone native demo.

To exercise JVM discovery, set `GUICEDEE_DISCOVERY_MODE=scan` and pass `--scan-probe` to the linked launcher. It prints `[discovery] JVM ClassGraph scan completed` before the singleton and interceptor results. The native executable rejects the probe and reports that raw ClassGraph discovery is unavailable in SPI-only mode. Omit the probe and use the default discovery mode for the native demonstration.
