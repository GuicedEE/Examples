package com.guicedee.examples.kotlin.kafka

import com.google.inject.*
import com.google.inject.name.Names
import com.guicedee.client.IGuiceContext
import com.guicedee.client.services.lifecycle.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.telemetry.GuicedTelemetry
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.smallrye.mutiny.Uni
import io.vertx.core.Future
import io.vertx.core.MultiMap
import io.vertx.kafka.admin.*
import io.vertx.kafka.client.common.TopicPartition
import io.vertx.kafka.client.consumer.*
import io.vertx.kafka.client.producer.*
import io.vertx.kotlin.coroutines.coAwait
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.eclipse.microprofile.config.inject.ConfigProperty
import java.time.Duration

/** A demand-driven, single-partition consumer. Do not deploy multiple instances for the same group/partition. */
@Singleton
class Events @Inject constructor(injector: Injector, private val work: Work) {
    // The GuicedEE module binds raw client keys; resolve those exact named keys before applying generic types.
    @Suppress("UNCHECKED_CAST")
    val producer = injector.getInstance(Key.get(KafkaProducer::class.java, Names.named("kotlin-kafka"))) as KafkaProducer<String, String>
    @Suppress("UNCHECKED_CAST")
    val consumer = injector.getInstance(Key.get(KafkaConsumer::class.java, Names.named("kotlin-kafka"))) as KafkaConsumer<String, String>
    val admin: KafkaAdminClient = injector.getInstance(Key.get(KafkaAdminClient::class.java, Names.named("kotlin-kafka")))
    @field:Inject @field:ConfigProperty(name = "example.kafka.topic", defaultValue = "kotlin-events")
    lateinit var topic: String
    private val processing = Mutex()
    val partition get() = TopicPartition(topic, 0)

    suspend fun start() {
        if (!admin.listTopics().coAwait().contains(topic)) admin.createTopics(listOf(NewTopic(topic, 1, 1))).coAwait()
        consumer.assign(partition).coAwait()
        val committed = consumer.committed(partition).coAwait()
        consumer.seek(partition, committed?.offset ?: 0).coAwait()
    }

    suspend fun publish(value: String): Long = Tracing.span("kafka.publish", SpanKind.PRODUCER, Context.current(),
        mapOf("messaging.system" to "kafka", "messaging.destination.name" to "kotlin-events")) {
        val record = KafkaProducerRecord.create(topic, "example", value, 0)
        val headers = mutableMapOf<String, String>()
        GuicedTelemetry.inject(headers)
        headers.forEach { (key, text) -> record.addHeader(key, text) }
        producer.send(record).coAwait().offset
    }

    suspend fun receive(process: suspend (String) -> String = { work.process(it) }): String = processing.withLock {
        var record: KafkaConsumerRecord<String, String>? = null
        try {
            withTimeout(10_000) {
                while (record == null) {
                    // poll() itself cannot be cancelled. Wait for it before releasing the consumer mutex.
                    val records = withContext(NonCancellable) { consumer.poll(Duration.ofMillis(200)).coAwait() }
                    if (records.size() > 0) record = records.recordAt(0)
                    currentCoroutineContext().ensureActive()
                    if (record == null) delay(10)
                }
            }
            val item = checkNotNull(record)
            val headers = MultiMap.caseInsensitiveMultiMap()
            item.headers().forEach { headers.add(it.key(), it.value().toString()) }
            Tracing.span("kafka.process", SpanKind.CONSUMER, GuicedTelemetry.extract(headers),
                mapOf("messaging.system" to "kafka", "messaging.destination.name" to "kotlin-events")) {
                val result = process(item.value())
                currentCoroutineContext().ensureActive()
                withContext(NonCancellable) {
                    consumer.commit(mapOf(partition to OffsetAndMetadata(item.offset() + 1, ""))).coAwait()
                }
                result
            }
        } catch (failure: Throwable) {
            // Restore the failed record so this instance can retry; never commit unprocessed work.
            record?.let { withContext(NonCancellable) { consumer.seek(partition, it.offset()).coAwait() } }
            throw failure
        }
    }
}

@Path("/kotlin/kafka") @Produces(MediaType.TEXT_PLAIN)
class KafkaResource @Inject constructor(private val runtime: GuicedCoroutines, private val events: Events) {
    @POST @Consumes(MediaType.TEXT_PLAIN)
    fun publish(text: String): Future<String> {
        val parent = Context.current()
        return runtime.future { Tracing.span("kafka.request", SpanKind.INTERNAL, parent) { events.publish(text).toString() } }
    }
    @POST @Path("/next") fun next(): Future<String> = runtime.future { events.receive() }
}

class KafkaLifecycle : IGuicePostStartup<KafkaLifecycle>, IGuicePreDestroy<KafkaLifecycle> {
    @field:Inject lateinit var state: ReadinessState
    @field:Inject lateinit var events: Events
    @field:Inject lateinit var runtime: GuicedCoroutines
    override fun postLoad(): List<Uni<Boolean>> = listOf(Uni.createFrom().completionStage {
        runtime.future { events.start(); state.initialized.set(true); true }.toCompletionStage()
    })
    override fun onDestroy() {
        state = IGuiceContext.get(ReadinessState::class.java)

        state.initialized.set(false)
        // GuicedEE's KafkaPreDestroy owns the clients and awaits their closure before Vert.x.
    }
    override fun sortOrder(): Int = Int.MAX_VALUE - 1900
}
