package com.guicedee.examples.kotlin.mailclient.test;

import com.guicedee.examples.kotlin.mailclient.MailClientSmoke;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;

class MailClientExampleTest {
    @Test
    void verifiesRealTransportConfigHealthTracingAndCancellation() throws Exception {
        // Missing Docker is a failed prerequisite, never a silently skipped integration test.
        try (var service = new org.testcontainers.containers.GenericContainer<>("axllent/mailpit:v1.33.1")
                .withExposedPorts(1025, 8025)) {
            service.start();
            var previous = new HashMap<String, String>();
            Map.of(
                            "MAIL_KOTLIN_MAIL_HOSTNAME",
                            service.getHost(),
                            "MAIL_KOTLIN_MAIL_PORT",
                            service.getMappedPort(1025).toString(),
                            "KOTLIN_MAILPIT_API",
                            "http://" + service.getHost() + ":" + service.getMappedPort(8025))
                    .forEach((key, value) -> previous.put(key, System.setProperty(key, value)));
            try {
                MailClientSmoke.verify();
            } finally {
                previous.forEach((key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
            }
        }
    }
}
