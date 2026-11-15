package com.guicedee.examples.kotlin.restclient

import com.guicedee.client.IGuiceContext
import com.guicedee.client.scopes.CallScoper
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.rest.client.RestClientException
import io.vertx.core.Future
import io.vertx.core.Vertx
import io.vertx.core.json.JsonObject
import kotlinx.coroutines.*
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** A local upstream HTTP server makes the example verification independent of external APIs. */
object RestClientSmoke {
    @JvmStatic fun verify() {
        CallScoper() // Register GuicedEE context locals before creating the fixture runtime.
        val upstream = Vertx.vertx()
        val slowReceived = CompletableFuture<Void>()
        val context = IGuiceContext.instance()
        val previous = mutableMapOf<String, String?>()
        try {
            val server = await(upstream.createHttpServer().requestHandler { request ->
                when (val name = request.path().substringAfterLast('/')) {
                    "fail" -> request.response().setStatusCode(503).end("upstream unavailable")
                    "slow" -> slowReceived.complete(null) // Deliberately pending until fixture teardown.
                    else -> request.response().putHeader("Content-Type", "application/json")
                        .end(JsonObject().put("name", name).encode())
                }
            }.listen(0, "127.0.0.1"))
            mapOf("HTTP_HOST" to "127.0.0.1", "HTTP_PORT" to "0", "HTTPS_ENABLED" to "false",
                "VERTX_CLUSTER_ENABLED" to "false", "TELEMETRY_ENABLED" to "false",
                "KOTLIN_CUSTOMER_BASE" to "http://127.0.0.1:${server.actualPort()}")
                .forEach { (key, value) -> previous[key] = System.setProperty(key, value) }
            IGuiceContext.registerModule("com.guicedee.examples.kotlin.restclient")
            context.config.setClasspathScanning(true).setAnnotationScanning(true).setMethodInfo(true).setFieldInfo(true)
            context.inject()
            await(context.loadingFinished)
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build().use { http ->
                val requests = listOf("Ada", "Grace").map { name ->
                    val request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:${ServerCapture.server.actualPort()}/kotlin/customers/$name"))
                        .timeout(Duration.ofSeconds(10)).GET().build()
                    name to http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                }
                requests.forEach { (name, pending) ->
                    val response = pending.get(15, TimeUnit.SECONDS)
                    check(response.statusCode() == 200) { response.body() }
                    val body = JsonObject(response.body())
                    check(body.getString("name") == name && body.getString("language") == "Kotlin")
                }
            }
            val runtime = IGuiceContext.get(GuicedCoroutines::class.java)
            val service = IGuiceContext.get(CustomerService::class.java)
            val failed = runtime.future { service.fetch("fail") }
            val error = runCatching { await(failed) }.exceptionOrNull() ?: error("Expected HTTP failure")
            val clientError = generateSequence(error) { it.cause }.filterIsInstance<RestClientException>().firstOrNull()
            check(clientError?.statusCode == 503) { "HTTP status was not propagated: $error" }
            val cleaned = AtomicBoolean()
            val cancelled = runtime.start {
                try { service.fetch("slow") }
                finally { withContext(NonCancellable) { delay(20); cleaned.set(true) } }
            }
            cancelled.future.onFailure { slowReceived.completeExceptionally(it) }
            slowReceived.get(10, TimeUnit.SECONDS)
            cancelled.cancel()
            val cancellation = runCatching { await(cancelled.future) }.exceptionOrNull()
            check(generateSequence(cancellation) { it.cause }.any { it is CancellationException })
            check(cleaned.get())
            check(await(runtime.future { service.fetch("Linus") }).name == "Linus")
        } finally {
            try { context.destroy() } finally {
                await(upstream.close())
                previous.forEach { (key, value) -> if (value == null) System.clearProperty(key) else System.setProperty(key, value) }
            }
        }
        println("KOTLIN_RESTCLIENT_OK: concurrent HTTP, DTO defaults, failure and cancellation")
    }

    private fun <T> await(value: Future<T>): T = value.toCompletionStage().toCompletableFuture().get(60, TimeUnit.SECONDS)
}
