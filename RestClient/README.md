# REST client examples

| Example | What it demonstrates |
| --- | --- |
| [Basic](Basic/) · [jlink](Basic/JLink/) | Call an HTTP endpoint with an annotation-driven client |
| [Kotlin](Kotlin/README.md) · [jlink](Kotlin/JLink/) | Await a REST client call in a coroutine and verify it against a local HTTP server |
| [ReusableUrls](ReusableUrls/README.md) · [jlink](ReusableUrls/JLink/) | Resolve one registry-backed base URL for two named clients |

Run Basic with `--verify` to start a loopback fixture. It checks the decoded
post and the handling of a 503 response, then prints `REST_CLIENT_BASIC_OK`.

```sh
python3 tools/native-image/build.py RestClient/Basic
./RestClient/Basic/target/native-image/restclient-basic-example --verify
```
