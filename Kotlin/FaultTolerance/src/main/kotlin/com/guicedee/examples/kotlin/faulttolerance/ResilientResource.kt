package com.guicedee.examples.kotlin.faulttolerance

import com.google.inject.Inject
import com.google.inject.Singleton
import com.google.inject.name.Named
import com.guicedee.examples.kotlin.metricssupport.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.rest.client.RestClient
import com.guicedee.rest.client.annotations.Endpoint
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.smallrye.mutiny.Uni
import io.smallrye.mutiny.coroutines.awaitSuspending
import io.vertx.core.Future
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType
import kotlinx.coroutines.*
import org.eclipse.microprofile.faulttolerance.Retry
import org.eclipse.microprofile.faulttolerance.Timeout
import java.time.temporal.ChronoUnit
import java.util.concurrent.atomic.AtomicInteger

data class UpstreamReply(val message: String)

/** Open class and methods are required for Guice interception; annotations stay on ordinary Uni methods. */
@Singleton
open class ResilientService @Inject constructor(private val runtime: GuicedCoroutines,
    private val metrics: OperationMetrics, private val work: Work) {
    @field:Inject @field:Named("kotlin-resilience")
    @field:Endpoint(url = "\${KOTLIN_RESILIENCE_BASE:http://127.0.0.1:8081}/{mode}")
    lateinit var client: RestClient<Void, UpstreamReply>
    val cleaned = AtomicInteger()

    @Retry(maxRetries = 2, delay = 20, jitter = 0, maxDuration = 5000)
    open fun retry(mode: String): Uni<UpstreamReply> = attempt(mode)

    @Timeout(value = 150, unit = ChronoUnit.MILLIS)
    open fun timeout(): Uni<UpstreamReply> = attempt("slow")

    private fun attempt(mode: String): Uni<UpstreamReply> = Uni.createFrom().deferred {
        val parent = Context.current()
        val call = runtime.start {
            metrics.measure(Operation.ATTEMPT) {
                Tracing.span("rest.attempt", SpanKind.INTERNAL, parent) {
                    try {
                        val result = client.pathParam("mode", mode).send().awaitSuspending()
                        work.process("response")
                        result
                    } finally { withContext(NonCancellable) { delay(20); cleaned.incrementAndGet() } }
                }
            }
        }
        Uni.createFrom().completionStage(call.future.toCompletionStage())
            .onCancellation().invoke { call.cancel("REST attempt subscription cancelled") }
    }
}

@Path("/kotlin/resilience") @Produces(MediaType.APPLICATION_JSON)
class ResilientResource @Inject constructor(private val runtime: GuicedCoroutines,
    private val service: ResilientService) {
    @GET @Path("/retry")
    fun retry(): Future<UpstreamReply> = runtime.future { service.retry("flaky").awaitSuspending() }

    @GET @Path("/timeout")
    fun timeout(): Future<UpstreamReply> = runtime.future { service.timeout().awaitSuspending() }
}
