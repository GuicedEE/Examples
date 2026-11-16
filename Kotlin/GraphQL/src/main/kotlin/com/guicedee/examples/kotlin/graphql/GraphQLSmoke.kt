package com.guicedee.examples.kotlin.graphql

import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.metricssupport.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.vertx.graphql.gateway.RemoteGraphQLSchemaProvider
import io.opentelemetry.api.trace.SpanKind
import io.vertx.core.json.JsonObject
import java.net.URI
import java.net.http.*
import java.time.Duration
import java.util.concurrent.TimeUnit

object GraphQLSmoke {
    @JvmStatic fun verify() {
        MetricsBoot.verify("com.guicedee.examples.kotlin.graphql", mapOf("GRAPHQL_WS_ENABLED" to "false")).use { fixture ->
            // The ordinary GraphQL app must work without resolving the optional gateway HTTP client.
            check(runCatching { Class.forName("io.vertx.ext.web.client.HttpResponse") }.isFailure)
            val gateway = IGuiceContext.get(RemoteGraphQLSchemaProvider::class.java)
            check(gateway.typeDefinitions.types().isEmpty())
            fun request(query: String, variables: JsonObject = JsonObject()): HttpRequest =
                HttpRequest.newBuilder(URI.create(fixture.base + "/graphql")).timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json").header("traceparent", Verification.TRACE)
                    .POST(HttpRequest.BodyPublishers.ofString(JsonObject().put("query", query).put("variables", variables).encode())).build()
            fun execute(query: String, variables: JsonObject = JsonObject()): JsonObject {
                val response = fixture.http.send(request(query, variables), HttpResponse.BodyHandlers.ofString())
                check(response.statusCode() == 200) { response.body() }
                return JsonObject(response.body())
            }
            val catalog = IGuiceContext.get(Catalog::class.java)
            val query = "{ books { id title author { id name } } }"
            fun assertBooks(body: JsonObject, name: String) {
                check(!body.containsKey("errors")) { body.encode() }
                val books = body.getJsonObject("data").getJsonArray("books")
                check(books.size() == 2)
                repeat(2) { check(books.getJsonObject(it).getJsonObject("author").getString("name") == name) }
            }
            assertBooks(execute(query), "Ada")
            check(catalog.batches.get() == 1 && catalog.loadedKeys.get() == 1) { "DataLoader did not batch/cache duplicate author keys" }
            val renamed = execute("mutation Rename(\$name: String!) { renameAuthor(name: \$name) { id name } }",
                JsonObject().put("name", "Grace-private"))
            check(renamed.getJsonObject("data").getJsonObject("renameAuthor").getString("name") == "Grace-private")
            assertBooks(execute(query), "Grace-private") // A previous request's cache must not hide the mutation.
            check(catalog.batches.get() == 2 && catalog.loadedKeys.get() == 2)
            val before = catalog.registries.get()
            val concurrent = List(2) { fixture.http.sendAsync(request(query), HttpResponse.BodyHandlers.ofString()) }
            concurrent.forEach { pending ->
                val response = pending.get(15, TimeUnit.SECONDS)
                check(response.statusCode() == 200)
                assertBooks(JsonObject(response.body()), "Grace-private")
            }
            check(catalog.registries.get() == before + 2 && catalog.batches.get() == 4)
            val failed = execute("{ books { id } failure }")
            check(failed.getJsonArray("errors").size() == 1)
            check(failed.getJsonObject("data").getJsonArray("books").size() == 2)
            check(failed.getJsonObject("data").getValue("failure") == null)
            val invalid = execute("{ fieldDoesNotExist }")
            check(invalid.getJsonArray("errors").size() > 0)
            val metrics = IGuiceContext.get(OperationMetrics::class.java)
            check(metrics.count(Operation.QUERY, "succeeded") == 5L && metrics.count(Operation.QUERY, "failed") == 1L)
            check(metrics.count(Operation.MUTATION, "succeeded") == 1L && metrics.count(Operation.BATCH, "succeeded") == 4L)
            val scrape = fixture.request("/metrics")
            check(scrape.statusCode() == 200 && scrape.body().contains("kotlin_graphql_query_failed"))
            check(!scrape.body().contains("Grace-private") && !scrape.body().contains(query))
            check(fixture.assertSpan("graphql.books", SpanKind.INTERNAL).traceId == "11111111111111111111111111111111")
            fixture.assertSafeTelemetry("Grace-private", query)
            MetricsVerification.check(fixture)
        }
        println("KOTLIN_GRAPHQL_OK: queries, mutation, async fetchers, request-local batching, errors and completion metrics")
    }
}
