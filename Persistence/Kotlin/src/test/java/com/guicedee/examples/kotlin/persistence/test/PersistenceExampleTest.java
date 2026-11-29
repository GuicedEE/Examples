package com.guicedee.examples.kotlin.persistence.test;

import com.guicedee.examples.kotlin.persistence.PersistenceSmoke;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import java.sql.DriverManager;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceExampleTest {
    @Test
    void commitsRollsBackAndDrainsCancellationBeforeClosingTheDatabase() throws Exception {
        // No disabledWithoutDocker: unavailable Docker is a failed prerequisite, never a passing test.
        try (var postgres =
                new PostgreSQLContainer<>("postgres:17").withEnv("POSTGRES_HOST_AUTH_METHOD", "scram-sha-256")) {
            postgres.start();
            var previous = new HashMap<String, String>();
            Map.of(
                            "KOTLIN_DB_URL",
                            postgres.getJdbcUrl(),
                            "KOTLIN_DB_USER",
                            postgres.getUsername(),
                            "KOTLIN_DB_PASSWORD",
                            postgres.getPassword())
                    .forEach((key, value) -> previous.put(key, System.setProperty(key, value)));
            try {
                String prefix = PersistenceSmoke.verify();
                // Observe committed database state independently, after the complete application stopped.
                try (var connection = DriverManager.getConnection(
                                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
                        var query =
                                connection.prepareStatement("select count(*) from kotlin_notes where body like ?")) {
                    query.setString(1, prefix + "%");
                    try (var result = query.executeQuery()) {
                        assertTrue(result.next());
                        assertEquals(2, result.getLong(1), "Only the two successful HTTP writes should be committed");
                    }
                }
            } finally {
                previous.forEach((key, value) -> {
                    if (value == null) System.clearProperty(key);
                    else System.setProperty(key, value);
                });
            }
        }
    }
}
