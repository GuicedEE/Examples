# Health examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Expose MicroProfile liveness and readiness checks |

For a disposable readiness fixture, set `HEALTH_EXAMPLE_READY_FILE` to a file
path in a temporary directory before starting the example. Start with the file
absent and check that `/health/ready` returns HTTP 503 and `/health/live`
returns HTTP 200. Create the file and check that `/health/ready` returns HTTP
200. Remove it and verify that readiness returns to HTTP 503.
