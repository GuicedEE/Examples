package com.guicedee.examples.kotlin.rabbitmq

import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.support.*
import io.opentelemetry.api.trace.SpanKind
import io.vertx.kotlin.coroutines.coAwait
import kotlinx.coroutines.*
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

object RabbitMQSmoke {
    @JvmStatic fun verify() {
        Verification("com.guicedee.examples.kotlin.rabbitmq", mapOf("example.rabbit.queue" to "kotlin-${UUID.randomUUID()}")).use { test ->
            val jobs = IGuiceContext.get(Jobs::class.java)
            val secret = "private-${UUID.randomUUID()}"
            val published = test.request("/kotlin/rabbitmq", secret, Verification.TRACE)
            check(published.statusCode() == 200 && published.body() == "confirmed") { published.body() }
            val received = test.request("/kotlin/rabbitmq/next", "")
            check(received.statusCode() == 200 && received.body() == "Verified Kotlin: $secret") { received.body() }
            val produced = test.assertSpan("rabbitmq.publish", SpanKind.PRODUCER)
            val consumed = test.assertSpan("rabbitmq.process", SpanKind.CONSUMER)
            check(produced.traceId == "11111111111111111111111111111111" && consumed.parentSpanId == produced.spanId)
            fun size() = ExampleBoot.await(test.runtime.future { jobs.client.messageCount(jobs.queue).coAwait() })
            fun awaitRequeue() = ExampleBoot.await(test.runtime.future {
                withTimeout(5_000) {
                    while (jobs.client.messageCount(jobs.queue).coAwait() != 1L) delay(25)
                }
            })
            check(size() == 0L)
            ExampleBoot.await(test.runtime.future { jobs.publish("retry") })
            check(runCatching { ExampleBoot.await(test.runtime.future { jobs.receive { error("private processing failure") } }) }.isFailure)
            awaitRequeue()
            check(ExampleBoot.await(test.runtime.future { jobs.receive() }) == "Verified Kotlin: retry")
            check(size() == 0L)
            ExampleBoot.await(test.runtime.future { jobs.publish("cancel") })
            val entered = CompletableFuture<Void>()
            val pending = test.runtime.start { jobs.receive { entered.complete(null); awaitCancellation() } }
            entered.get(10, TimeUnit.SECONDS)
            pending.cancel()
            check(runCatching { ExampleBoot.await(pending.future) }.isFailure)
            awaitRequeue()
            check(ExampleBoot.await(test.runtime.future { jobs.receive() }) == "Verified Kotlin: cancel")
            test.assertSpan("rabbitmq.process", SpanKind.CONSUMER, true)
            test.assertSafeTelemetry(secret, "private processing failure")
            test.checkLifecycle()
            ExampleBoot.await(test.runtime.future { jobs.publish("shutdown") })
            val shutdownEntered = CompletableFuture<Void>()
            val shutdown = test.runtime.start { jobs.receive { shutdownEntered.complete(null); awaitCancellation() } }
            shutdownEntered.get(10, TimeUnit.SECONDS)
            test.destroy()
            check(shutdown.future.failed() && shutdown.future.cause() is CancellationException)
            println("RABBITMQ_VERIFIED_QUEUE=${jobs.queue}")
        }
        println("KOTLIN_RABBITMQ_OK: confirms, trace headers, manual ack/nack, retry, cancellation and shutdown")
    }
}
