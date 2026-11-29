# Merge OpenAPI documents from registered services

This example registers two loopback HTTP services with `openApiPath` metadata. The Guiced
OpenAPI startup hook fetches their OpenAPI 3.1 documents and merges them with the local
Jakarta REST resource. The example prints the merged document and exits.

Look for the local `/summary` operation, the peer operations `/demo-catalog/products` and
`/demo-inventory/stock`, and two namespaced schemas derived from the peers' shared schema
name `Item`.

From the examples root, build and run the jlink launcher with JDK 25 and Maven 4.

```sh
./mvnw -B -ntp -pl OpenAPI/DocumentMerge/JLink -am package
./OpenAPI/DocumentMerge/JLink/target/maven-jlink/default/bin/example
```

With GraalVM and the [Native Image prerequisites](../../tools/native-image/README.md), build
and run the same example as a native executable.

```sh
python3 tools/native-image/build.py OpenAPI/DocumentMerge
./OpenAPI/DocumentMerge/target/native-image/openapi-document-merge-example
```
