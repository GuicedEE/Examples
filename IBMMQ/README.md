# IBM MQ examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Send and receive messages with a running IBM MQ broker |

Run either launcher with `--verify` against a disposable IBM MQ queue manager configured for the example. The launcher waits up to 15 seconds for the published order and checks its correlation ID and payload. It prints `IBM_MQ_ROUND_TRIP_OK` and shuts down after the check.
