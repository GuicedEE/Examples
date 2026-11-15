package com.guicedee.examples.kotlin.support

import com.google.inject.Inject
import com.google.inject.Provider
import com.google.inject.Singleton
import com.guicedee.client.IGuiceContext
import com.guicedee.client.scopes.CallScope
import com.guicedee.guicedinjection.GuiceApplication
import com.guicedee.client.utils.LogUtils
import com.guicedee.telemetry.GuicedTelemetry
import com.guicedee.telemetry.TelemetryOptions
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.api.trace.StatusCode
import io.opentelemetry.context.Context
import io.opentelemetry.context.Scope
import io.vertx.core.Future
import kotlinx.coroutines.*
import org.apache.logging.log4j.Level
import org.eclipse.microprofile.config.inject.ConfigProperty
import org.eclipse.microprofile.health.*
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

@Singleton
class Settings {
    @field:Inject @field:ConfigProperty(name = "example.label", defaultValue = "Kotlin")
    lateinit var label: String
    @field:Inject @field:ConfigProperty(name = "example.enabled", defaultValue = "true")
    var enabled: Boolean = true
    @field:Inject @field:ConfigProperty(name = "example.work.delay.ms", defaultValue = "20")
    var workDelay: Long = 20
}

/** Ready means initialized and administratively enabled, not a continuous broker availability probe. */
@Singleton
class ReadinessState { val initialized = AtomicBoolean(false) }

@Readiness
class ApplicationReadiness @Inject constructor(private val settings: Settings, private val state: ReadinessState) : HealthCheck {
    override fun call(): HealthCheckResponse = HealthCheckResponse.named("kotlin-application")
        .status(settings.enabled && state.initialized.get()).withData("application", settings.label).build()
}

@Liveness
class ApplicationLiveness : HealthCheck {
    override fun call(): HealthCheckResponse = HealthCheckResponse.up("kotlin-process")
}

@CallScope
class WorkCall { var value: String = "" }

@Singleton
class Work @Inject constructor(private val settings: Settings, private val calls: Provider<WorkCall>) {
    /** Actual suspension makes scope and trace continuation observable in every example. */
    suspend fun process(value: String): String {
        check(settings.enabled) { "Example is disabled" }
        val call = calls.get()
        call.value = value
        val span = GuicedTelemetry.currentSpan().spanContext
        delay(settings.workDelay)
        check(calls.get() === call && call.value == value) { "Call scope leaked across operations" }
        check(GuicedTelemetry.currentSpan().spanContext == span) { "Trace context lost after suspension" }
        return "${settings.label}: $value"
    }
}

/** Make OTel context current only while the coroutine executes, never across an event-loop suspension. */
private class TraceContext(private val context: Context) : ThreadContextElement<Scope>,
    AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<TraceContext>
    override fun updateThreadContext(context: CoroutineContext): Scope = this.context.makeCurrent()
    override fun restoreThreadContext(context: CoroutineContext, oldState: Scope) = oldState.close()
}

object Tracing {
    suspend fun <T> span(name: String, kind: SpanKind, parent: Context,
                         attributes: Map<String, String> = emptyMap(), work: suspend () -> T): T {
        val span = GuicedTelemetry.tracer("com.guicedee.examples.kotlin").spanBuilder(name)
            .setSpanKind(kind).setParent(parent).startSpan()
        attributes.forEach { (key, value) -> span.setAttribute(key, value) }
        try {
            return withContext(TraceContext(parent.with(span))) { work() }
        } catch (failure: Throwable) {
            // Do not export exception messages or stack traces containing application payloads or credentials.
            span.setStatus(StatusCode.ERROR)
            span.setAttribute("error.type", failure.javaClass.name)
            throw failure
        } finally {
            span.end()
        }
    }
}

@TelemetryOptions(serviceName = "guicedee-kotlin-examples", exportLogs = false, configureLogs = false)
object ExampleBoot {
    @JvmStatic fun prepare(module: String) {
        LogUtils.addHighlightedConsoleLogger(Level.INFO)
        IGuiceContext.registerModule(module)
        IGuiceContext.registerModule("com.guicedee.examples.kotlin.support")
        IGuiceContext.instance().config.setClasspathScanning(true).setAnnotationScanning(true)
            .setMethodInfo(true).setFieldInfo(true)
    }
    @JvmStatic fun run(module: String) = GuiceApplication.run { prepare(module) }
    fun <T> await(future: Future<T>): T = future.toCompletionStage().toCompletableFuture().get(60, TimeUnit.SECONDS)
}
