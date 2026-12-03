package com.guicedee.examples.health.basic;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A simple readiness health check.
 * Accessible at GET /health/ready after bootstrap.
 */
@Readiness
public class AppReadinessCheck implements HealthCheck {
    @Override
    public HealthCheckResponse call() {
        String marker = System.getenv("HEALTH_EXAMPLE_READY_FILE");
        if (marker != null && !marker.isBlank()) {
            boolean ready = Files.isRegularFile(Path.of(marker));
            return HealthCheckResponse.named("app-readiness").status(ready)
                    .withData("fixture", ready ? "ready" : "waiting").build();
        }
        return HealthCheckResponse.named("app-readiness")
                .up()
                .withData("database", "connected")
                .build();
    }
}
