# WebSockets examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Route messages by action in a runnable WebSocket application |
| [Kotlin](Kotlin/README.md) · [jlink](Kotlin/JLink/) | Use coroutines for scoped WebSocket messages and disconnect cancellation |
| [Client](Client/) · [jlink](Client/JLink/) | Connect to the echo server, send a message, and verify the reply |
| [Server](Server/) · [jlink](Server/JLink/) | Accept WebSocket upgrades on `/echo` and send text messages back to clients |

## Run the echo pair

Build both launchers from the examples root.

```sh
./mvnw -B -ntp -pl WebSockets/Server/JLink,WebSockets/Client/JLink -am package
./WebSockets/Server/JLink/target/maven-jlink/default/bin/example
```

With the server listening on `127.0.0.1:8081`, run the client in another terminal.

```sh
./WebSockets/Client/JLink/target/maven-jlink/default/bin/example
```

Both launchers accept a port as their first argument. The client prints `Hello WebSocket`
and exits. Stop the server with Ctrl+C.
