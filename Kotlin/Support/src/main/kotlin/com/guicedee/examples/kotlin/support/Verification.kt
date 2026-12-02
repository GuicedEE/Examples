package com.guicedee.examples.kotlin.support

import com.guicedee.client.IGuiceContext
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.telemetry.GuicedTelemetry
import com.guicedee.telemetry.implementations.OpenTelemetrySDKConfigurator
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.trace.data.SpanData
import io.vertx.core.MultiMap
import io.vertx.core.json.JsonObject
import kotlinx.coroutines.*
import java.net.URI
import java.net.ConnectException
import java.net.http.*
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Shared executable verification, also called by each module's JUnit test and jlink launcher. */
class Verification(module: String, extra: Map<String, String> = emptyMap()) : AutoCloseable {
    private val previous = mutableMapOf<String, String?>()
    private var destroyed = false
    val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
    val runtime: GuicedCoroutines get() = IGuiceContext.get(GuicedCoroutines::class.java)
    val base: String get() = "http://127.0.0.1:${ServerCapture.server.actualPort()}"

    init {
        (mapOf("HTTP_HOST" to "127.0.0.1", "HTTP_PORT" to "0", "HTTPS_ENABLED" to "false",
            "VERTX_CLUSTER_ENABLED" to "false", "TELEMETRY_ENABLED" to "true",
            "TELEMETRY_USE_IN_MEMORY" to "true", "TELEMETRY_EXPORT_LOGS" to "false",
            "example.label" to "Verified Kotlin", "example.work.delay.ms" to "35") + extra)
            .forEach { (key, value) -> previous[key] = System.setProperty(key, value) }
        try {
            ExampleBoot.prepare(module)
            IGuiceContext.instance().inject()
            ExampleBoot.await(IGuiceContext.instance().loadingFinished)
            check(IGuiceContext.get(Settings::class.java).label == "Verified Kotlin")
            check(IGuiceContext.get(Settings::class.java).workDelay == 35L)
            waitForListener()
            checkHealth()
        } catch (error: Throwable) { close(); throw error }
    }

    private fun waitForListener() {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (System.nanoTime() < deadline) {
            if ((ServerCapture.server?.actualPort() ?: 0) > 0) {
                try {
                    check(request("/health/live").statusCode() == 200)
                    return
                } catch (_: ConnectException) {
                    // The asynchronous HTTP bind can finish after Guice startup.
                }
            }
            Thread.sleep(25)
        }
        error("The HTTP listener did not start")
    }

    fun request(path: String, body: String? = null, traceparent: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(15))
        if (traceparent != null) builder.header("traceparent", traceparent)
        if (body == null) builder.GET() else builder.header("Content-Type", "text/plain").POST(HttpRequest.BodyPublishers.ofString(body))
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }

    fun checkHealth() {
        check(request("/health/live").statusCode() == 200)
        val ready = request("/health/ready")
        check(ready.statusCode() == 200 && ready.body().contains("Verified Kotlin")) { ready.body() }
        val state = IGuiceContext.get(ReadinessState::class.java)
        state.initialized.set(false)
        check(request("/health/ready").statusCode() == 503) { "Readiness did not become DOWN" }
        check(request("/health/live").statusCode() == 200) { "Liveness must not track readiness" }
        state.initialized.set(true)
        check(request("/health/ready").statusCode() == 200)
    }

    fun spans(): List<SpanData> = OpenTelemetrySDKConfigurator.getInMemorySpanExporter().finishedSpanItems

    fun assertSpan(name: String, kind: SpanKind, failed: Boolean = false): SpanData {
        val span = spans().lastOrNull { it.name == name && (it.status.statusCode == StatusCode.ERROR) == failed }
            ?: error("Missing completed span $name (failed=$failed); spans=${spans().map { it.name }}")
        check(span.kind == kind && span.hasEnded())
        return span
    }

    fun assertSafeTelemetry(vararg forbidden: String) {
        spans().forEach { span ->
            val exported = span.attributes.toString() + span.events.toString() + span.status.description
            forbidden.forEach { check(!exported.contains(it)) { "Sensitive value leaked into telemetry" } }
        }
    }

    /** Covers a live span before completion, failure, explicit cancellation and shutdown cleanup. */
    fun checkLifecycle() {
        val entered = CompletableFuture<Void>()
        val cleaned = CompletableFuture<Void>()
        val call = runtime.start {
            Tracing.span("example.cancel", SpanKind.INTERNAL, Context.root()) {
                try { entered.complete(null); awaitCancellation() }
                finally { withContext(NonCancellable) { delay(20); cleaned.complete(null) } }
            }
        }
        entered.get(10, TimeUnit.SECONDS)
        check(spans().none { it.name == "example.cancel" }) { "Span ended before coroutine completion" }
        call.cancel()
        check(runCatching { ExampleBoot.await(call.future) }.isFailure)
        cleaned.get(10, TimeUnit.SECONDS)
        assertSpan("example.cancel", SpanKind.INTERNAL, true)
        check(!GuicedTelemetry.currentSpan().spanContext.isValid) { "Trace leaked to the verification caller" }
    }

    fun destroy() {
        if (!destroyed) { destroyed = true; IGuiceContext.instance().destroy() }
    }
    override fun close() {
        try { destroy() } finally {
            http.close()
            previous.forEach { (key, value) -> if (value == null) System.clearProperty(key) else System.setProperty(key, value) }
        }
    }

    companion object {
        const val TRACE = "00-11111111111111111111111111111111-2222222222222222-01"
        fun parent(): Context = GuicedTelemetry.extract(MultiMap.caseInsensitiveMultiMap().add("traceparent", TRACE))
        fun jsonGet(http: HttpClient, url: String): JsonObject {
            val response = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString())
            check(response.statusCode() == 200) { response.body() }
            return JsonObject(response.body())
        }
    }
}
