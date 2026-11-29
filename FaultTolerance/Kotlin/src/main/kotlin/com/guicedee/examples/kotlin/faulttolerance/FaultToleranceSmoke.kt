package com.guicedee.examples.kotlin.faulttolerance

import com.guicedee.client.IGuiceContext
import com.guicedee.client.scopes.CallScoper
import com.guicedee.examples.kotlin.metricssupport.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.rest.client.RestClientException
import io.smallrye.mutiny.coroutines.awaitSuspending
import io.vertx.core.Vertx
import kotlinx.coroutines.*
import org.eclipse.microprofile.faulttolerance.exceptions.TimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

object FaultToleranceSmoke {
    @JvmStatic fun verify() {
        CallScoper()
        val upstream = Vertx.vertx()
        val counts = ConcurrentHashMap<String, AtomicInteger>()
        try {
            val server = ExampleBoot.await(upstream.createHttpServer().requestHandler { request ->
                val mode = request.path().removePrefix("/")
                val count = counts.computeIfAbsent(mode) { AtomicInteger() }.incrementAndGet()
                when {
                    mode == "slow" -> Unit // Await timeout/cancellation; connection closes during fixture teardown.
                    mode == "fail" || mode == "flaky" && count % 3 != 0 ->
                        request.response().setStatusCode(503).end("upstream unavailable")
                    else -> request.response().putHeader("Content-Type", "application/json").end("{\"message\":\"recovered\"}")
                }
            }.listen(0, "127.0.0.1"))
            MetricsBoot.verify("com.guicedee.examples.kotlin.faulttolerance",
                mapOf("KOTLIN_RESILIENCE_BASE" to "http://127.0.0.1:${server.actualPort()}")).use { fixture ->
                val service = IGuiceContext.get(ResilientService::class.java)
                val metrics = IGuiceContext.get(OperationMetrics::class.java)
                val response = fixture.request("/kotlin/resilience/retry", traceparent = Verification.TRACE)
                check(response.statusCode() == 200 && response.body().contains("recovered")) { response.body() }
                check(counts["flaky"]!!.get() == 3)
                check(metrics.count(Operation.ATTEMPT, "failed") == 2L)
                check(metrics.count(Operation.ATTEMPT, "succeeded") == 1L)

                // The same cold Uni retries independently for every subscription.
                val repeated = service.retry("flaky")
                repeat(2) { check(ExampleBoot.await(fixture.runtime.future { repeated.awaitSuspending() }).message == "recovered") }
                check(counts["flaky"]!!.get() == 9)
                val exhausted = runCatching { ExampleBoot.await(fixture.runtime.future { service.retry("fail").awaitSuspending() }) }.exceptionOrNull()
                check(generateSequence(exhausted) { it.cause }.any { it is RestClientException && it.statusCode == 503 })
                check(counts["fail"]!!.get() == 3)

                val before = service.cleaned.get()
                val timeout = runCatching { ExampleBoot.await(fixture.runtime.future { service.timeout().awaitSuspending() }) }.exceptionOrNull()
                check(generateSequence(timeout) { it.cause }.any { it is TimeoutException }) { "Wrong timeout result: $timeout" }
                ExampleBoot.await(fixture.runtime.future { withTimeout(5000) { while (metrics.active(Operation.ATTEMPT) != 0) delay(10) } })
                check(service.cleaned.get() == before + 1 && metrics.count(Operation.ATTEMPT, "cancelled") == 1L)

                val cancelled = fixture.runtime.start { service.retry("slow").awaitSuspending() }
                ExampleBoot.await(fixture.runtime.future { withTimeout(5000) { while ((counts["slow"]?.get() ?: 0) != 2) delay(10) } })
                cancelled.cancel()
                check(runCatching { ExampleBoot.await(cancelled.future) }.isFailure)
                ExampleBoot.await(fixture.runtime.future {
                    withTimeout(5000) { while (metrics.active(Operation.ATTEMPT) != 0) delay(10) }
                    delay(100) // Beyond the retry delay: cancellation must not schedule another attempt.
                })
                check(counts["slow"]!!.get() == 2 && metrics.count(Operation.ATTEMPT, "cancelled") == 2L)
                check(fixture.request("/kotlin/resilience/retry").statusCode() == 200)
                check(fixture.request("/metrics").body().contains("kotlin_rest_attempt_cancelled"))
                check(service.cleaned.get().toLong() == metrics.count(Operation.ATTEMPT, "started"))
                MetricsVerification.check(fixture)
            }
        } finally { ExampleBoot.await(upstream.close()) }
        println("KOTLIN_FAULTTOLERANCE_OK: real REST retries, resubscription, exhaustion, timeout, cancellation and completion metrics")
    }
}
