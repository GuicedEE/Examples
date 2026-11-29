package com.guicedee.examples.kotlin.mailclient

import com.guicedee.client.Environment
import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.support.*
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import kotlinx.coroutines.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

object MailClientSmoke {
    @JvmStatic fun verify() {
        Verification("com.guicedee.examples.kotlin.mailclient").use { test ->
            val api = Environment.getProperty("KOTLIN_MAILPIT_API", "http://127.0.0.1:8025")
            val before = Verification.jsonGet(test.http, "$api/api/v1/messages").getInteger("total")
            val unique = java.util.UUID.randomUUID().toString()
            for (recipient in listOf("ada@example.test", "grace@example.test")) {
                val response = test.request("/kotlin/mail?to=$recipient", "private-$unique", Verification.TRACE)
                check(response.statusCode() == 200 && response.body() == "accepted") { response.body() }
            }
            val sent = Verification.jsonGet(test.http, "$api/api/v1/messages")
            check(sent.getInteger("total") == before + 2) { "Mailpit did not receive both SMTP messages: $sent" }
            val id = sent.getJsonArray("messages").getJsonObject(0).getString("ID")
            val message = Verification.jsonGet(test.http, "$api/api/v1/message/$id")
            check(message.getString("Text").contains("Verified Kotlin: private-$unique"))
            val span = test.assertSpan("mail.send", SpanKind.CLIENT)
            check(span.traceId == "11111111111111111111111111111111")
            check(test.spans().any { it.spanId == span.parentSpanId && it.name == "mail.request" })
            val service = IGuiceContext.get(Notifications::class.java)
            check(runCatching { ExampleBoot.await(test.runtime.future { service.send("invalid-address", "private-$unique") }) }.isFailure)
            test.assertSpan("mail.send", SpanKind.CLIENT, true)
            test.assertSafeTelemetry("private-$unique", "ada@example.test", "grace@example.test")
            test.checkLifecycle()
            val entered = CompletableFuture<Void>()
            val cleaned = CompletableFuture<Void>()
            val active = test.runtime.start {
                try { entered.complete(null); awaitCancellation() }
                finally { withContext(NonCancellable) { service.send("cleanup@example.test", "shutdown-$unique"); cleaned.complete(null) } }
            }
            entered.get(10, TimeUnit.SECONDS)
            test.destroy()
            check(cleaned.isDone && !cleaned.isCompletedExceptionally && active.future.failed())
            check(Verification.jsonGet(test.http, "$api/api/v1/messages").getInteger("total") == before + 3)
        }
        println("KOTLIN_MAILCLIENT_OK: SMTP acceptance, failure, Config, Health, tracing and shutdown cleanup")
    }
}
