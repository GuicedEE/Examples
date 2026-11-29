package com.guicedee.examples.kotlin.metricssupport

import com.guicedee.client.Environment
import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.support.ExampleBoot
import com.guicedee.kotlin.GuicedCoroutines
import kotlinx.coroutines.delay

object MetricsExample {
    @JvmStatic
    fun main(args: Array<String>) {
        // Keep standalone defaults local to this launcher because other demos reuse this module.
        mapOf("example.label" to "Kotlin Metrics", "example.enabled" to "true", "example.work.delay.ms" to "35")
            .forEach { (key, defaultValue) ->
                System.setProperty(key, Environment.getSystemPropertyOrEnvironment(key, defaultValue))
            }
        MetricsBoot.run(MetricsExample::class.java.module.name)
        try {
            val metrics = IGuiceContext.get(OperationMetrics::class.java)
            val coroutines = IGuiceContext.get(GuicedCoroutines::class.java)
            ExampleBoot.await(coroutines.future {
                metrics.measure(Operation.VERIFY) { delay(35) }
            })

            val timer = metrics.registry.timer(OperationMetrics.name(Operation.VERIFY, "duration"))
            val succeeded = metrics.count(Operation.VERIFY, "succeeded")
            val active = metrics.active(Operation.VERIFY)
            check(succeeded == 1L && active == 0 && timer.count == 1L)
            println("Suspending operation completed: succeeded=$succeeded, active=$active, duration=${timer.snapshot.max} ns")
        } finally {
            IGuiceContext.instance().destroy()
        }
    }
}
