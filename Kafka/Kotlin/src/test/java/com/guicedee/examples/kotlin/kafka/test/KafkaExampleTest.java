package com.guicedee.examples.kotlin.kafka.test;

import com.guicedee.examples.kotlin.kafka.KafkaSmoke;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;

class KafkaExampleTest {
    @Test
    void verifiesRealTransportConfigHealthTracingAndCancellation() throws Exception {
        // Missing Docker is a failed prerequisite, never a silently skipped integration test.
        try (var service = new org.testcontainers.kafka.KafkaContainer("apache/kafka:4.2.2")) {
            service.start();
            var previous = new HashMap<String, String>();
            Map.of("KAFKA_KOTLIN_KAFKA_BOOTSTRAP_SERVERS", service.getBootstrapServers())
                    .forEach((key, value) -> previous.put(key, System.setProperty(key, value)));
            try {
                KafkaSmoke.verify();
            } finally {
                previous.forEach((key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
            }
        }
    }
}
