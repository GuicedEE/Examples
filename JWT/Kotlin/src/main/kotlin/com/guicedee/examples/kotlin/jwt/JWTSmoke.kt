package com.guicedee.examples.kotlin.jwt

import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.metricssupport.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.microprofile.jwt.MicroProfileJwtContext
import io.opentelemetry.api.trace.SpanKind
import io.vertx.core.json.JsonObject
import java.net.URI
import java.net.http.*
import java.nio.file.Files
import java.security.*
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.concurrent.TimeUnit

object JWTSmoke {
    @JvmStatic fun verify() {
        val generator = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val keys = generator.generateKeyPair()
        val publicKey = Files.createTempFile("kotlin-jwt-verification-", ".pem")
        Files.writeString(publicKey, "-----BEGIN PUBLIC KEY-----\n" +
            Base64.getMimeEncoder(64, byteArrayOf(10)).encodeToString(keys.public.encoded) + "\n-----END PUBLIC KEY-----\n")
        try {
            MetricsBoot.verify("com.guicedee.examples.kotlin.jwt", mapOf("EXAMPLE_JWT_PUBLIC_KEY" to publicKey.toString())).use { fixture ->
                fun request(token: String?): HttpRequest = HttpRequest.newBuilder(URI.create(fixture.base + "/kotlin/profile"))
                    .timeout(Duration.ofSeconds(10)).header("traceparent", Verification.TRACE)
                    .apply { if (token != null) header("Authorization", "Bearer $token") }.GET().build()
                fun status(token: String?) = fixture.http.send(request(token), HttpResponse.BodyHandlers.ofString()).statusCode()
                val alice = token(keys.private, "alice-private")
                val bob = token(keys.private, "bob-private")
                check(status(null) == 401)
                check(status("not-a-jwt") == 401)
                check(status(token(generator.generateKeyPair().private, "forged")) == 401)
                check(status(token(keys.private, "expired", expires = -120)) == 401)
                check(status(token(keys.private, "issuer", issuer = "wrong")) == 401)
                check(status(token(keys.private, "audience", audience = "wrong")) == 401)
                check(status(token(keys.private, "writer", groups = listOf("writer"))) == 403)
                val responses = listOf("alice-private" to alice, "bob-private" to bob).map { (subject, jwt) ->
                    subject to fixture.http.sendAsync(request(jwt), HttpResponse.BodyHandlers.ofString())
                }
                responses.forEach { (subject, pending) ->
                    val response = pending.get(15, TimeUnit.SECONDS)
                    check(response.statusCode() == 200) { "Profile failed: ${response.statusCode()} ${response.body()}" }
                    val profile = JsonObject(response.body())
                    check(profile.getString("subject") == subject && profile.getJsonArray("groups").contains("reader"))
                    check(profile.getString("greeting") == "Verified Kotlin: $subject")
                }
                check(status(null) == 401)
                check(MicroProfileJwtContext.getCurrent() == null)
                check(ExampleBoot.await(fixture.runtime.future { MicroProfileJwtContext.getCurrent() == null }))

                val specResponse = fixture.request("/openapi.json")
                check(specResponse.statusCode() == 200) { specResponse.body() }
                val spec = JsonObject(specResponse.body())
                val get = spec.getJsonObject("paths").getJsonObject("/kotlin/profile").getJsonObject("get")
                check(get.getString("summary") == "Read your profile")
                check(get.getJsonArray("security").getJsonObject(0).containsKey("bearerAuth"))
                val responseSchema = get.getJsonObject("responses").getJsonObject("200")
                    .getJsonObject("content").getJsonObject("application/json").getJsonObject("schema")
                check(responseSchema.getString("\$ref").endsWith("/Profile"))
                val schemas = spec.getJsonObject("components").getJsonObject("schemas")
                check(schemas.getJsonObject("Profile").getJsonObject("properties").containsKey("subject"))
                check(spec.getJsonObject("components").getJsonObject("securitySchemes")
                    .getJsonObject("bearerAuth").getString("scheme") == "bearer")
                check(fixture.request("/openapi.yaml").statusCode() == 200)
                val swagger = fixture.request("/swagger/")
                check(swagger.statusCode() == 200 && swagger.body().contains("swagger", ignoreCase = true))
                listOf("swagger-ui-bundle.js", "swagger-ui.css").forEach { asset ->
                    val response = fixture.request("/swagger/$asset")
                    check(response.statusCode() == 200 && response.body().length > 1000) { "Missing Swagger asset $asset" }
                }

                val metrics = IGuiceContext.get(OperationMetrics::class.java)
                check(metrics.count(Operation.PROFILE, "succeeded") == 2L)
                check(metrics.active(Operation.PROFILE) == 0)
                val scrape = fixture.request("/metrics")
                check(scrape.statusCode() == 200 && scrape.body().contains("kotlin_jwt_profile_succeeded"))
                listOf(alice, bob, "alice-private", "bob-private").forEach { check(!scrape.body().contains(it)) }
                val span = fixture.assertSpan("jwt.profile", SpanKind.INTERNAL)
                check(span.traceId == "11111111111111111111111111111111")
                fixture.assertSafeTelemetry(alice, bob, "alice-private", "bob-private")
                MetricsVerification.check(fixture)
            }
        } finally { Files.deleteIfExists(publicKey) }
        println("KOTLIN_JWT_OK: signed JWT, rejection, roles, isolated claims, OpenAPI, Swagger UI and completion metrics")
    }

    private fun token(key: PrivateKey, subject: String, groups: List<String> = listOf("reader"),
                      expires: Long = 300, issuer: String = "kotlin-example", audience: String = "kotlin-api"): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        fun encode(text: String) = encoder.encodeToString(text.toByteArray(Charsets.UTF_8))
        val now = Instant.now().epochSecond
        val claims = JsonObject().put("sub", subject).put("groups", groups).put("iss", issuer)
            .put("aud", listOf(audience)).put("iat", now - 300).put("exp", now + expires)
        val unsigned = encode("{\"alg\":\"RS256\",\"typ\":\"JWT\"}") + "." + encode(claims.encode())
        val signature = Signature.getInstance("SHA256withRSA").apply { initSign(key); update(unsigned.toByteArray(Charsets.US_ASCII)) }.sign()
        return unsigned + "." + encoder.encodeToString(signature)
    }
}
