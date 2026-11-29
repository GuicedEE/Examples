# Consul service discovery

This example publishes an HTTP endpoint through Guiced Web. Consul registers the
endpoint and checks its readiness. The built-in service registry holds the
application URL, and the Consul service resolver lets a Vert.x client call the
same endpoint by its logical service name.

Start a local development Consul agent with `consul agent -dev`. Run these
commands from the examples repository root.

```sh
python3 tools/native-image/build.py ServiceDiscovery/Consul
./ServiceDiscovery/Consul/target/native-image/service-discovery-example
```

In another terminal, check the registered URL, then call the service by name.
Allow a few seconds for the first Consul health check.

```sh
curl --fail http://127.0.0.1:8080/registry
curl --fail http://127.0.0.1:8080/discover
```

The second request returns `Hello from a Consul-discovered service!`.
To use another local HTTP port, set `HTTP_PORT`. For an agent on a different
port, set both `CONSUL_PORT` and `SERVICE_RESOLVER_EXAMPLE_CONSUL_PORT`.

To see cloud runtime detection locally, start the example with
`CLOUD_RUNTIME_PREFERRED_PROVIDER=gcp-cloud-run K_SERVICE=discovery-example K_REVISION=discovery-example-local`. The startup
log identifies the Cloud Run provider and the detected service and revision.
