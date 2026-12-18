# GuicedEE WebAssembly examples

WebAssembly is a core GuicedEE capability. Choose the browser for interactive UI and Wasmtime for standalone WASI commands. The two targets use different binaries and host APIs.

Try the [Angular action](https://jwebmp.com/examples/webassembly/angular.html) or [Bootstrap example](https://jwebmp.com/examples/webassembly/bootstrap.html) before building. The Angular button starts at 1 and doubles the value on each click.

## 1. Get the source

Use Linux x86-64, JDK 25 and Python 3.12 or later. The browser build also needs Node.js 24 and npm. The project includes the Maven wrapper. The commands below use the revision verified with the pinned Guiced 2.7 snapshot dependencies. See the [support matrix](https://github.com/GuicedEE/WebAssembly/blob/main/docs/browser-candidate-2.7.0-snapshot.md) for exact inputs and results.

```sh
git clone https://github.com/GuicedEE/WebAssembly.git
cd WebAssembly
git checkout c8c0dfb34dc5b628182d0cbe9f863d08b448a0a0
```

Choose either path below. Start each path in the repository root.

## 2A. Build and run in a browser

1. Compile the Java entry point with TeaVM and run the browser checks.

   ```sh
   ./browser/build.sh
   (cd browser && npm ci && npx --no-install playwright install --with-deps chromium firefox && npm test)
   ```

2. Stage the page, host imports, Wasm GC binary and matching JavaScript loader together. Serve the directory as the site root.

   ```sh
   mkdir -p target/browser-demo
   cp -R browser/fixture/. target/browser-demo/
   cp browser/target/bundle/fixture.wasm browser/target/bundle/fixture.wasm-runtime.js target/browser-demo/
   python3 -m http.server 8080 --bind 127.0.0.1 --directory target/browser-demo
   ```

3. Open [the local page](http://127.0.0.1:8080/). The page calls the Java export `twice(21)` and displays **Result 42**. In the browser console, `window.probe.exports.twice(13)` returns **26**.
4. To deploy this example, publish the contents of `target/browser-demo` at the web root. Serve `.wasm` as `application/wasm`. If loading fails, check the binary, loader and host imports in the network panel. This static example needs no backend. The [full browser suite](https://github.com/GuicedEE/WebAssembly/tree/main/browser) also exercises network services.

## 2B. Build and run a WASI command

1. From the repository root on Linux, set the stack limit used by the verified build. The runner downloads and checks Wasmtime and wasi-sdk. Use `WASMTIME` and `WASI_SDK_PATH` to select existing tools.

   ```sh
   ulimit -s 32768
   python3 scripts/run_probe.py guice-minimal
   python3 scripts/run_probe.py guice
   ```

2. Look for `WASI_GUICE_OK constructor provider singleton scope interceptor` in the execution log. Review `target/evidence/guice/result.json` and the compiled command in `target/c/guice/guice.wasm`.
3. For deployment, transfer the command module to a compatible Wasmtime host. With Wasmtime 50.0.1 on PATH, run the following from the build root or adjust the path on the destination host.

   ```sh
   wasmtime run -W exceptions=y -W timeout=30s target/c/guice/guice.wasm
   ```

The example registers the intercepted method at build time. Register additional methods before compiling. Browser code can use Fetch or WebSockets to call JVM services for persistence, messaging and discovery. See the [WASI HTTP examples](https://github.com/GuicedEE/WebAssembly/tree/main/http) for standalone HTTP workloads.
