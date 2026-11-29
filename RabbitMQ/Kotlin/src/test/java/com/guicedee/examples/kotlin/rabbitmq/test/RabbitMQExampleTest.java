package com.guicedee.examples.kotlin.rabbitmq.test;

import com.guicedee.examples.kotlin.rabbitmq.RabbitMQSmoke;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;

class RabbitMQExampleTest {
    @Test
    void verifiesRealTransportConfigHealthTracingAndCancellation() throws Exception {
        // Missing Docker is a failed prerequisite, never a silently skipped integration test.
        try (var service = new org.testcontainers.containers.GenericContainer<>(
                        "rabbitmq:4-management@sha256:753099a19b577c322117f793f864b3129cbba96d40317221a69d73976e3c843c")
                .withEnv("RABBITMQ_DEFAULT_USER", "example")
                .withEnv("RABBITMQ_DEFAULT_PASS", "example-fixture")
                .withExposedPorts(5672)
                .waitingFor(org.testcontainers.containers.wait.strategy.Wait.forLogMessage(
                        ".*Server startup complete.*\n", 1))) {
            service.start();
            var previous = new HashMap<String, String>();
            Map.of(
                            "RABBITMQ_KOTLIN_RABBIT_HOST",
                            service.getHost(),
                            "RABBITMQ_KOTLIN_RABBIT_PORT",
                            service.getMappedPort(5672).toString(),
                            "RABBITMQ_KOTLIN_RABBIT_USER",
                            "example",
                            "RABBITMQ_KOTLIN_RABBIT_PASSWORD",
                            "example-fixture")
                    .forEach((key, value) -> previous.put(key, System.setProperty(key, value)));
            try {
                RabbitMQSmoke.verify();
            } finally {
                previous.forEach((key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
            }
        }
    }
}
