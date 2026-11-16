package com.guicedee.examples.kotlin.metricssupport

import com.codahale.metrics.Gauge
import com.codahale.metrics.MetricRegistry
import com.google.inject.Inject
import com.google.inject.Singleton
import com.guicedee.client.IGuiceContext
import com.guicedee.client.services.lifecycle.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.guicedinjection.GuiceApplication
import com.guicedee.metrics.MetricsOptions
import io.smallrye.mutiny.Uni
import kotlinx.coroutines.CancellationException
import java.util.concurrent.atomic.AtomicInteger

/** Fixed names keep subjects, URLs, GraphQL text and other user input out of metric labels. */
enum class Operation(val metric: String) {
    PROFILE("jwt_profile"), ATTEMPT("rest_attempt"), QUERY("graphql_query"),
    MUTATION("graphql_mutation"), BATCH("graphql_batch"), VERIFY("verification")
}

@Singleton
class OperationMetrics @Inject constructor(val registry: MetricRegistry) {
    private val active = Operation.entries.associateWith { operation ->
        AtomicInteger().also { count -> registry.register(name(operation, "active"), Gauge { count.get() }) }
    }

    /** Times the suspending body, including its finally blocks, until a terminal result. */
    suspend fun <T> measure(operation: Operation, body: suspend () -> T): T {
        registry.counter(name(operation, "started")).inc()
        active.getValue(operation).incrementAndGet()
        val timer = registry.timer(name(operation, "duration")).time()
        try {
            return body().also { registry.counter(name(operation, "succeeded")).inc() }
        } catch (cancelled: CancellationException) {
            registry.counter(name(operation, "cancelled")).inc()
            throw cancelled
        } catch (failure: Throwable) {
            registry.counter(name(operation, "failed")).inc()
            throw failure
        } finally {
            timer.stop()
            active.getValue(operation).decrementAndGet()
        }
    }

    fun count(operation: Operation, result: String): Long = registry.counter(name(operation, result)).count
    fun active(operation: Operation): Int = active.getValue(operation).get()
    companion object {
        fun name(operation: Operation, suffix: String) = "kotlin_${operation.metric}_$suffix"
    }
}

@MetricsOptions(enabled = true, jmxEnabled = false,
    prometheus = MetricsOptions.PrometheusOptions(enabled = true, endpoint = "/metrics"))
object MetricsBoot {
    private fun register() {
        IGuiceContext.registerModule("com.guicedee.examples.kotlin.metricssupport")
        // Auth providers are annotation-driven implementations in this module.
        IGuiceContext.registerModule("com.guicedee.vertx")
    }
    @JvmStatic fun prepare(module: String) {
        register()
        ExampleBoot.prepare(module)
    }
    @JvmStatic fun run(module: String) = GuiceApplication.run { prepare(module) }
    fun verify(module: String, extra: Map<String, String> = emptyMap()): Verification {
        register()
        return Verification(module, extra + mapOf("VERTX_EVENTBUS_CLUSTER_PUBLIC_PORT" to "0"))
    }
}

class MetricsLifecycle : IGuicePostStartup<MetricsLifecycle>, IGuicePreDestroy<MetricsLifecycle> {
    override fun postLoad(): List<Uni<Boolean>> = listOf(Uni.createFrom().item {
        IGuiceContext.get(OperationMetrics::class.java)
        IGuiceContext.get(ReadinessState::class.java).initialized.set(true)
        true
    })
    override fun onDestroy() { IGuiceContext.get(ReadinessState::class.java).initialized.set(false) }
    override fun sortOrder(): Int = Int.MAX_VALUE - 1900
}
