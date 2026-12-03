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

Check that repeated registry lookups return the same base URL and that an
unknown name returns HTTP 404.

```sh
curl --fail http://127.0.0.1:8080/registry/discovery-example
curl --fail http://127.0.0.1:8080/registry/discovery-example
curl -i http://127.0.0.1:8080/registry/unregistered-example
```

For node-address fallback, start the disposable Consul agent with
`consul agent -dev -advertise=127.0.0.1`. Register a second service with its
port but no service address. The resolver uses the agent node address and
the request reaches the same greeting endpoint.

```sh
curl --fail -X PUT -H 'Content-Type: application/json' \
  -d '{"Name":"discovery-node-address","Port":8080}' \
  http://127.0.0.1:8500/v1/agent/service/register
curl --fail http://127.0.0.1:8080/discover/node-address
curl --fail -X PUT http://127.0.0.1:8500/v1/agent/service/deregister/discovery-node-address
```

To see cloud runtime detection locally, start the example with
`CLOUD_RUNTIME_PREFERRED_PROVIDER=gcp-cloud-run K_SERVICE=discovery-example K_REVISION=discovery-example-local`. The startup
log identifies the Cloud Run provider and the detected service and revision.
Rerun with the same settings plus `CLOUD_RUNTIME_ENABLED=false` and check the
startup log for `Cloud runtime detection disabled via CLOUD_RUNTIME_ENABLED=false`.
