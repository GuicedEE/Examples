package com.guicedee.examples.kotlin.rabbitmq

import com.google.inject.Inject
import com.google.inject.Singleton
import com.google.inject.name.Named
import com.guicedee.client.IGuiceContext
import com.guicedee.client.services.lifecycle.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.telemetry.GuicedTelemetry
import com.guicedee.rabbit.RabbitConnectionOptions
import com.guicedee.rabbit.QueueExchange
import com.rabbitmq.client.AMQP
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.smallrye.mutiny.Uni
import io.vertx.core.Future
import io.vertx.core.MultiMap
import io.vertx.core.buffer.Buffer
import io.vertx.rabbitmq.RabbitMQClient
import io.vertx.rabbitmq.RabbitMQMessage
import io.vertx.kotlin.coroutines.coAwait
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.eclipse.microprofile.config.inject.ConfigProperty

@RabbitConnectionOptions(value = "kotlin-rabbit", host = "127.0.0.1", port = 5672,
    user = "guest", password = "guest", confirmPublishes = true)
@QueueExchange(value = "kotlin-jobs", durable = true)
class RabbitConfiguration

@Singleton
class Jobs @Inject constructor(@Named("kotlin-rabbit") val client: RabbitMQClient, private val work: Work) {
    @field:Inject @field:ConfigProperty(name = "example.rabbit.queue", defaultValue = "kotlin-jobs")
    lateinit var queue: String
    private val processing = Mutex()
    private val publishing = Mutex()

    suspend fun start() {
        // GuicedEE owns and starts this named connection during injection.
        withTimeout(15_000) { while (!client.isConnected) delay(25) }
        client.confirmSelect().coAwait()
        client.exchangeDeclare("kotlin-jobs", "direct", true, false).coAwait()
        client.queueDeclare(queue, true, false, false).coAwait()
        client.queueBind(queue, "kotlin-jobs", queue).coAwait()
    }

    suspend fun publish(value: String): String = publishing.withLock {
        Tracing.span("rabbitmq.publish", SpanKind.PRODUCER, Context.current(),
            mapOf("messaging.system" to "rabbitmq", "messaging.destination.name" to "kotlin-jobs")) {
            val headers = mutableMapOf<String, String>()
            GuicedTelemetry.inject(headers)
            val properties = AMQP.BasicProperties.Builder().contentType("text/plain").deliveryMode(2)
                .headers(headers.mapValues { it.value as Any }).build()
            // Confirms are channel-wide. Keep this publish/confirm pair serialized, even on cancellation.
            withContext(NonCancellable) {
                client.basicPublish("kotlin-jobs", queue, properties, Buffer.buffer(value)).coAwait()
                client.waitForConfirms(5_000).coAwait()
            }
            "confirmed"
        }
    }

    suspend fun receive(process: suspend (String) -> String = { work.process(it) }): String = processing.withLock {
        var message: RabbitMQMessage? = null
        try {
            withTimeout(10_000) {
                while (message == null) {
                    // Wait for acquisition even on cancellation so an acquired delivery can always be nacked.
                    message = withContext(NonCancellable) { client.basicGet(queue, false).coAwait() }
                    currentCoroutineContext().ensureActive()
                    if (message == null) delay(25)
                }
            }
            val item = checkNotNull(message)
            val headers = MultiMap.caseInsensitiveMultiMap()
            item.properties().headers?.forEach { (key, value) -> headers.add(key, value.toString()) }
            Tracing.span("rabbitmq.process", SpanKind.CONSUMER, GuicedTelemetry.extract(headers),
                mapOf("messaging.system" to "rabbitmq", "messaging.destination.name" to "kotlin-jobs")) {
                val result = process(item.body().toString())
                currentCoroutineContext().ensureActive()
                withContext(NonCancellable) { client.basicAck(item.envelope().deliveryTag, false).coAwait() }
                message = null
                result
            }
        } catch (failure: Throwable) {
            message?.let { withContext(NonCancellable) { client.basicNack(it.envelope().deliveryTag, false, true).coAwait() } }
            throw failure
        }
    }
}

@Path("/kotlin/rabbitmq") @Produces(MediaType.TEXT_PLAIN)
class RabbitResource @Inject constructor(private val runtime: GuicedCoroutines, private val jobs: Jobs) {
    @POST @Consumes(MediaType.TEXT_PLAIN)
    fun publish(text: String): Future<String> {
        val parent = Context.current()
        return runtime.future { Tracing.span("rabbitmq.request", SpanKind.INTERNAL, parent) { jobs.publish(text) } }
    }
    @POST @Path("/next") fun next(): Future<String> = runtime.future { jobs.receive() }
}

class RabbitMQLifecycle : IGuicePostStartup<RabbitMQLifecycle>, IGuicePreDestroy<RabbitMQLifecycle> {
    @field:Inject lateinit var state: ReadinessState
    @field:Inject lateinit var jobs: Jobs
    @field:Inject lateinit var runtime: GuicedCoroutines
    override fun postLoad(): List<Uni<Boolean>> = listOf(Uni.createFrom().completionStage {
        runtime.future { jobs.start(); state.initialized.set(true); true }.toCompletionStage()
    })
    override fun onDestroy() {
        state = IGuiceContext.get(ReadinessState::class.java)
        jobs = IGuiceContext.get(Jobs::class.java)
        state.initialized.set(false)
        ExampleBoot.await(jobs.client.stop())
    }
    override fun sortOrder(): Int = Int.MAX_VALUE - 1900
}
