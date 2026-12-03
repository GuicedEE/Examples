# MCP HTTP example

This example starts an MCP server on an ephemeral loopback port, initializes
an HTTP session, and calls the built-in `echo` tool. It also checks that the
server rejects an echo request with missing arguments, deletes the session,
and stops the server before printing `MCP_HTTP_OK`.

The example is opt-in while the server is a snapshot. Install
`com.guicedee:mcp:0.1.0-SNAPSHOT` locally from the
[GuicedEE MCP source](https://github.com/GuicedEE/mcp/tree/a2dfd36bd39be0b2e86608b8cdb3a06a548c04bf).
Then build the linked launcher and run it from the Examples root.

```sh
mvn -B -Pmcp-example -pl MCP/HTTP/JLink -am package
./MCP/HTTP/JLink/target/maven-jlink/default/bin/example
MAVEN_ARGS=-Pmcp-example python3 tools/native-image/build.py MCP/HTTP
./MCP/HTTP/target/native-image/mcp-http-example
```
