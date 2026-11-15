package com.guicedee.examples.kotlin.websockets

import com.google.inject.Inject
import com.guicedee.client.IGuiceContext
import com.guicedee.client.services.lifecycle.*
import com.guicedee.client.services.websocket.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.CoroutineCall
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.telemetry.GuicedTelemetry
import io.opentelemetry.api.trace.SpanKind
import io.smallrye.mutiny.Uni
import io.vertx.core.http.ServerWebSocket
import io.vertx.core.json.JsonObject
import io.vertx.kotlin.coroutines.coAwait
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap

/** Uses the existing action receiver SPI and its Uni<Void> completion boundary. */
class EchoReceiver : IWebSocketMessageReceiver<Void, EchoReceiver> {
    @field:Inject lateinit var runtime: GuicedCoroutines
    @field:Inject lateinit var work: Work
    private val connections = ConcurrentHashMap<ServerWebSocket, MutableSet<CoroutineCall<*>>>()
    override fun messageNames(): Set<String> = setOf("kotlin.echo", "kotlin.wait", "kotlin.fail")

    override fun receiveMessage(message: WebSocketMessageReceiver<*>): Uni<Void> = Uni.createFrom().deferred {
        val socket = IGuiceContext.get(ServerWebSocket::class.java)
        val calls = connections.computeIfAbsent(socket) {
            val active = ConcurrentHashMap.newKeySet<CoroutineCall<*>>()
            // endHandler is separate from the framework's closeHandler; preserve its group cleanup.
            socket.endHandler {
                connections.remove(socket)?.forEach { it.cancel("WebSocket disconnected") }
            }
            active
        }
        val parent = GuicedTelemetry.extract(socket.headers())
        val call = runtime.start {
            Tracing.span("websocket.process", SpanKind.CONSUMER, parent,
                mapOf("network.protocol.name" to "websocket")) {
                try {
                    when (message.action) {
                        "kotlin.wait" -> {
                            socket.writeTextMessage("{\"state\":\"waiting\"}").coAwait()
                            awaitCancellation()
                        }
                        "kotlin.fail" -> error("Example processing failure")
                        else -> {
                            val text = message.data["text"] as? String ?: error("Missing text")
                            val response = work.process(text)
                            socket.writeTextMessage(JsonObject().put("text", response).encode()).coAwait()
                        }
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (failure: Throwable) {
                    socket.writeTextMessage("{\"error\":\"processing failed\"}").coAwait()
                    throw failure
                }
            }
        }
        calls.add(call)
        if (socket.isClosed) call.cancel("WebSocket already closed")
        call.future.onComplete { calls.remove(call) }
        Uni.createFrom().completionStage(call.future.toCompletionStage()).replaceWithVoid()
            .onCancellation().invoke { call.cancel("Message subscription cancelled") }
    }
}

class WebSocketsLifecycle : IGuicePostStartup<WebSocketsLifecycle>, IGuicePreDestroy<WebSocketsLifecycle> {
    @field:Inject lateinit var state: ReadinessState
    override fun postLoad(): List<Uni<Boolean>> = listOf(Uni.createFrom().item { state.initialized.set(true); true })
    override fun onDestroy() {
        state = IGuiceContext.get(ReadinessState::class.java)
        state.initialized.set(false)
    }
    override fun sortOrder(): Int = Int.MAX_VALUE - 1900
}
