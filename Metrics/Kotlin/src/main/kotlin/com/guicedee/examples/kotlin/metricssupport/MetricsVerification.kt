package com.guicedee.examples.kotlin.metricssupport

import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.support.*
import kotlinx.coroutines.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

object MetricsVerification {
    @JvmStatic fun verify() {
        val metrics = OperationMetrics(com.codahale.metrics.MetricRegistry())
        runBlocking {
            val entered = CompletableDeferred<Unit>()
            val job = launch {
                metrics.measure(Operation.VERIFY) {
                    try { entered.complete(Unit); awaitCancellation() }
                    finally { withContext(NonCancellable) { delay(35) } }
                }
            }
            entered.await()
            val timer = metrics.registry.timer(OperationMetrics.name(Operation.VERIFY, "duration"))
            check(metrics.active(Operation.VERIFY) == 1 && timer.count == 0L)
            job.cancelAndJoin()
            check(metrics.active(Operation.VERIFY) == 0 && timer.count == 1L)
            check(timer.snapshot.max >= TimeUnit.MILLISECONDS.toNanos(35))
            check(metrics.count(Operation.VERIFY, "cancelled") == 1L)
        }
    }
    /** Run in each live application and each image, using its actual injectable registry and HTTP exporter. */
    fun check(fixture: Verification) {
        val metrics = IGuiceContext.get(OperationMetrics::class.java)
        val operation = Operation.VERIFY
        ExampleBoot.await(fixture.runtime.future { metrics.measure(operation) { delay(35); "ok" } })
        check(runCatching { ExampleBoot.await(fixture.runtime.future {
            metrics.measure(operation) { delay(10); error("Expected verification failure") }
        }) }.isFailure)
        val entered = CompletableFuture<Void>()
        val cleaned = CompletableFuture<Void>()
        val cancelled = fixture.runtime.start {
            metrics.measure(operation) {
                try { entered.complete(null); awaitCancellation() }
                finally { withContext(NonCancellable) { delay(25); cleaned.complete(null) } }
            }
        }
        entered.get(10, TimeUnit.SECONDS)
        val timer = metrics.registry.timer(OperationMetrics.name(operation, "duration"))
        check(metrics.active(operation) == 1 && timer.count == 2L) { "Measured completion before suspension finished" }
        check(fixture.request("/metrics").let { it.statusCode() == 200 && it.body().contains("kotlin_verification_active") })
        cancelled.cancel()
        check(runCatching { ExampleBoot.await(cancelled.future) }.isFailure)
        cleaned.get(10, TimeUnit.SECONDS)
        check(metrics.count(operation, "started") == 3L)
        listOf("succeeded", "failed", "cancelled").forEach { check(metrics.count(operation, it) == 1L) }
        check(metrics.active(operation) == 0 && timer.count == 3L)
        check(timer.snapshot.max >= TimeUnit.MILLISECONDS.toNanos(25)) { "Timer omitted suspended time" }
        fixture.checkLifecycle()

        // Drain also records cancellation only after application cleanup has finished.
        val stopping = CompletableFuture<Void>()
        // Vert.x clears the registry on close; retain the observation to inspect the final drain.
        val cancellationCounter = metrics.registry.counter(OperationMetrics.name(operation, "cancelled"))
        val pending = fixture.runtime.start { metrics.measure(operation) {
            try { stopping.complete(null); awaitCancellation() }
            finally { withContext(NonCancellable) { delay(20) } }
        } }
        stopping.get(10, TimeUnit.SECONDS)
        fixture.destroy()
        check(pending.future.isComplete && pending.future.failed())
        check(metrics.active(operation) == 0 && timer.count == 4L)
        check(cancellationCounter.count == 2L) { "Shutdown cancellation count: ${cancellationCounter.count}" }
    }
}
