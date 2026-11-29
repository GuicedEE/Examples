package com.guicedee.examples.kotlin.websockets

import com.guicedee.examples.kotlin.support.*
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.vertx.core.json.JsonObject
import java.net.URI
import java.net.http.WebSocket
import java.util.concurrent.*

object WebSocketsSmoke {
    class Listener : WebSocket.Listener {
        val messages = LinkedBlockingQueue<String>()
        val closed = CompletableFuture<Void>()
        private val text = StringBuilder()
        override fun onOpen(webSocket: WebSocket) { webSocket.request(1) }
        override fun onText(webSocket: WebSocket, data: CharSequence, last: Boolean): CompletionStage<*>? {
            text.append(data)
            if (last) { messages.add(text.toString()); text.setLength(0) }
            webSocket.request(1)
            return null
        }
        override fun onClose(webSocket: WebSocket, statusCode: Int, reason: String): CompletionStage<*>? { closed.complete(null); return null }
        override fun onError(webSocket: WebSocket, error: Throwable) { closed.completeExceptionally(error) }
        fun next(): String = messages.poll(10, TimeUnit.SECONDS) ?: error("No WebSocket response")
    }
    @JvmStatic fun verify() {
        Verification("com.guicedee.examples.kotlin.websockets").use { test ->
            fun connect(listener: Listener, trace: String): WebSocket = test.http.newWebSocketBuilder()
                .header("traceparent", trace).buildAsync(URI.create(test.base.replace("http:", "ws:") + "/"), listener).get(10, TimeUnit.SECONDS)
            val a = Listener(); val b = Listener()
            val one = connect(a, Verification.TRACE)
            val two = connect(b, "00-33333333333333333333333333333333-4444444444444444-01")
            try {
                one.sendText("{\"action\":\"kotlin.echo\",\"data\":{\"text\":\"private-ada\"}}", true).join()
                two.sendText("{\"action\":\"kotlin.echo\",\"data\":{\"text\":\"private-grace\"}}", true).join()
                check(JsonObject(a.next()).getString("text") == "Verified Kotlin: private-ada")
                check(JsonObject(b.next()).getString("text") == "Verified Kotlin: private-grace")
                fun waitForSpans(count: Int) {
                    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
                    while (test.spans().count { it.name == "websocket.process" } < count) {
                        check(System.nanoTime() < deadline) { "WebSocket spans did not finish" }; Thread.sleep(10)
                    }
                }
                waitForSpans(2)
                val successes = test.spans().filter { it.name == "websocket.process" }
                check(successes.map { it.traceId }.toSet() == setOf("11111111111111111111111111111111", "33333333333333333333333333333333"))
                check(successes.map { it.parentSpanId }.toSet() == setOf("2222222222222222", "4444444444444444"))
                one.sendText("{\"action\":\"kotlin.fail\"}", true).join()
                check(JsonObject(a.next()).getString("error") == "processing failed")
                waitForSpans(3)
                test.assertSpan("websocket.process", SpanKind.CONSUMER, true)
                one.sendText("{\"action\":\"kotlin.wait\"}", true).join()
                check(JsonObject(a.next()).getString("state") == "waiting")
                one.sendClose(WebSocket.NORMAL_CLOSURE, "done").get(10, TimeUnit.SECONDS)
                a.closed.get(10, TimeUnit.SECONDS)
                waitForSpans(4) // Disconnect must cancel the suspended operation and end its span.
                check(test.spans().count { it.name == "websocket.process" && it.status.statusCode == StatusCode.ERROR } == 2)
                two.sendText("{\"action\":\"kotlin.echo\",\"data\":{\"text\":\"still connected\"}}", true).join()
                check(JsonObject(b.next()).getString("text") == "Verified Kotlin: still connected")
                waitForSpans(5)
                test.assertSafeTelemetry("private-ada", "private-grace")
                test.checkLifecycle()
                two.sendText("{\"action\":\"kotlin.wait\"}", true).join()
                check(JsonObject(b.next()).getString("state") == "waiting")
                test.destroy()
                b.closed.get(10, TimeUnit.SECONDS)
                waitForSpans(6)
            } finally { one.abort(); two.abort() }
        }
        println("KOTLIN_WEBSOCKETS_OK: two clients, scope isolation, tracing, failure, disconnect cancellation and shutdown")
    }
}
