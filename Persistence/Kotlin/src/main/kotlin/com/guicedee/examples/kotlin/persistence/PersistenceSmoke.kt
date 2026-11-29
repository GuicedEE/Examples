package com.guicedee.examples.kotlin.persistence

import com.guicedee.client.IGuiceContext
import com.guicedee.kotlin.CoroutineCall
import com.guicedee.kotlin.GuicedCoroutines
import io.vertx.core.Future
import io.vertx.core.json.JsonObject
import kotlinx.coroutines.CancellationException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

object PersistenceSmoke {
    /** Uses the configured database. Tests and the verification script supply a disposable one. */
    @JvmStatic fun verify(): String {
        val previous = mutableMapOf<String, String?>()
        mapOf("HTTP_HOST" to "127.0.0.1", "HTTP_PORT" to "0", "HTTPS_ENABLED" to "false",
            "VERTX_CLUSTER_ENABLED" to "false", "TELEMETRY_ENABLED" to "false")
            .forEach { (key, value) -> previous[key] = System.setProperty(key, value) }
        val prefix = UUID.randomUUID().toString()
        val context = IGuiceContext.instance()
        var stopping: CoroutineCall<Unit>? = null
        val shutdownCleaned = AtomicBoolean()
        var repository: NoteRepository? = null
        try {
            IGuiceContext.registerModule("com.guicedee.examples.kotlin.persistence")
            context.config.setClasspathScanning(true).setAnnotationScanning(true).setMethodInfo(true).setFieldInfo(true)
            context.inject()
            await(context.loadingFinished)
            val runtime = IGuiceContext.get(GuicedCoroutines::class.java)
            val notes = IGuiceContext.get(NoteRepository::class.java)
            repository = notes
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build().use { http ->
                val base = "http://127.0.0.1:${ServerCapture.server.actualPort()}/kotlin/notes"
                val pending = listOf("Ada", "Grace").map { name ->
                    val text = "$prefix-$name"
                    text to http.sendAsync(HttpRequest.newBuilder(URI.create(base)).timeout(Duration.ofSeconds(15))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(JsonObject().put("text", text).encode())).build(), HttpResponse.BodyHandlers.ofString())
                }
                pending.forEach { (text, result) ->
                    val response = result.get(20, TimeUnit.SECONDS)
                    check(response.statusCode() == 200) { response.body() }
                    val body = JsonObject(response.body())
                    check(body.getString("text") == text)
                    val fetched = http.send(HttpRequest.newBuilder(URI.create("$base/${body.getLong("id")}"))
                        .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString())
                    check(fetched.statusCode() == 200 && JsonObject(fetched.body()).getString("text") == text)
                    check(await(runtime.future { notes.count(text) }) == 1L)
                }
            }
            val rollback = runtime.future { notes.rollback("$prefix-rollback") }
            val failure = runCatching { await(rollback) }.exceptionOrNull() ?: error("Expected transaction failure")
            check(generateSequence(failure) { it.cause }.any { it is IllegalArgumentException && it.message == "demonstrated rollback" })
            check(await(runtime.future { notes.count("$prefix-rollback") }) == 0L)

            val inserted = CompletableFuture<Void>()
            val cleaned = AtomicBoolean()
            val cancelled = runtime.start { notes.pendingWrite("$prefix-cancel", inserted, cleaned) }
            cancelled.future.onFailure { inserted.completeExceptionally(it) }
            inserted.get(15, TimeUnit.SECONDS)
            cancelled.cancel()
            assertCancelled(cancelled.future)
            check(cleaned.get())
            check(await(runtime.future { notes.count("$prefix-cancel") }) == 0L) { "Cancellation did not await rollback" }

            val shutdownInserted = CompletableFuture<Void>()
            stopping = runtime.start { notes.pendingWrite("$prefix-shutdown", shutdownInserted, shutdownCleaned) }
            stopping.future.onFailure { shutdownInserted.completeExceptionally(it) }
            shutdownInserted.get(15, TimeUnit.SECONDS)
        } finally {
            try {
                context.destroy()
                stopping?.let {
                    check(shutdownCleaned.get()) { "Shutdown closed persistence before coroutine cleanup" }
                    check(it.future.isComplete) { "Shutdown left a pending coroutine" }
                    assertCancelled(it.future)
                }
                repository?.let { check(!it.factory.isOpen) { "Persistence was not closed" } }
            } finally {
                previous.forEach { (key, value) -> if (value == null) System.clearProperty(key) else System.setProperty(key, value) }
            }
        }
        println("KOTLIN_PERSISTENCE_OK: HTTP, commit, rollback, cancellation and shutdown; prefix=$prefix")
        return prefix
    }

    private fun assertCancelled(future: Future<*>) {
        // A completed context-bound Future must be inspected directly after Vert.x has closed;
        // attaching a new CompletionStage callback then would dispatch onto a terminated executor.
        val failure = if (future.isComplete) future.cause() else runCatching { await(future) }.exceptionOrNull()
        check(generateSequence(failure) { it.cause }.any { it is CancellationException }) { "Expected cancellation: $failure" }
    }
    private fun <T> await(value: Future<T>): T = value.toCompletionStage().toCompletableFuture().get(60, TimeUnit.SECONDS)
}
