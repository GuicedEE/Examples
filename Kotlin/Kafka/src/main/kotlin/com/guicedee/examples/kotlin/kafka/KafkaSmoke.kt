package com.guicedee.examples.kotlin.kafka

import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.support.*
import io.opentelemetry.api.trace.SpanKind
import io.vertx.kotlin.coroutines.coAwait
import kotlinx.coroutines.*
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

object KafkaSmoke {
    @JvmStatic fun verify() {
        Verification("com.guicedee.examples.kotlin.kafka", mapOf("example.kafka.topic" to "kotlin-${UUID.randomUUID()}" )).use { test ->
            val events = IGuiceContext.get(Events::class.java)
            val secret = "private-${UUID.randomUUID()}"
            val published = test.request("/kotlin/kafka", secret, Verification.TRACE)
            check(published.statusCode() == 200 && published.body() == "0") { published.body() }
            val received = test.request("/kotlin/kafka/next", "")
            check(received.statusCode() == 200 && received.body() == "Verified Kotlin: $secret") { received.body() }
            val produced = test.assertSpan("kafka.publish", SpanKind.PRODUCER)
            val consumed = test.assertSpan("kafka.process", SpanKind.CONSUMER)
            check(produced.traceId == "11111111111111111111111111111111" && consumed.parentSpanId == produced.spanId)
            fun offset() = ExampleBoot.await(test.runtime.future { events.consumer.committed(events.partition).coAwait().offset })
            check(offset() == 1L)
            ExampleBoot.await(test.runtime.future { events.publish("retry") })
            check(runCatching { ExampleBoot.await(test.runtime.future { events.receive { error("private processing failure") } }) }.isFailure)
            check(offset() == 1L) { "Failed work was committed" }
            check(ExampleBoot.await(test.runtime.future { events.receive() }) == "Verified Kotlin: retry")
            check(offset() == 2L)
            ExampleBoot.await(test.runtime.future { events.publish("cancel") })
            val entered = CompletableFuture<Void>()
            val pending = test.runtime.start { events.receive { entered.complete(null); awaitCancellation() } }
            entered.get(10, TimeUnit.SECONDS)
            pending.cancel()
            check(runCatching { ExampleBoot.await(pending.future) }.isFailure && offset() == 2L)
            check(ExampleBoot.await(test.runtime.future { events.receive() }) == "Verified Kotlin: cancel")
            check(offset() == 3L)
            test.assertSpan("kafka.process", SpanKind.CONSUMER, true)
            test.assertSafeTelemetry(secret, "private processing failure")
            test.checkLifecycle()
            ExampleBoot.await(test.runtime.future { events.publish("shutdown") })
            val shutdownEntered = CompletableFuture<Void>()
            val shutdown = test.runtime.start { events.receive { shutdownEntered.complete(null); awaitCancellation() } }
            shutdownEntered.get(10, TimeUnit.SECONDS)
            test.destroy()
            check(shutdown.future.failed() && shutdown.future.cause() is CancellationException)
            println("KAFKA_VERIFIED_TOPIC=${events.topic}") // External verification can inspect the committed group offset.
        }
        println("KOTLIN_KAFKA_OK: real broker, trace headers, exact offsets, retry, cancellation and shutdown")
    }
}
