# Reuse a base URL across REST clients

The package-level `@Endpoint(url = "registry:example-catalog")` supplies a base URL for two
named clients. The fields declare only `/products` and `/availability`. The example registers
the catalog once, calls both endpoints, and closes the Guiced context.

The default run starts a catalog fixture on an ephemeral loopback port and prints
`Products: Notebook` and `Availability: In stock`. At shutdown the example unregisters
the service and verifies that looking it up by name reports it missing.
Set `CATALOG_API_URL` to an absolute HTTP
base URL, such as `http://localhost:9000/api`, to call a different catalog that serves those
two relative paths.

From the examples root, build and run the jlink launcher with JDK 25 and Maven 4.

```sh
./mvnw -B -ntp -pl RestClient/ReusableUrls/JLink -am package
./RestClient/ReusableUrls/JLink/target/maven-jlink/default/bin/example
```

With GraalVM and the [Native Image prerequisites](../../tools/native-image/README.md), build
and run the same example as a native executable.

```sh
python3 tools/native-image/build.py RestClient/ReusableUrls
./RestClient/ReusableUrls/target/native-image/restclient-reusable-urls-example
```
