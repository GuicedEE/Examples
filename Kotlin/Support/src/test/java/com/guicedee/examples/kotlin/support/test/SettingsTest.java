package com.guicedee.examples.kotlin.support.test;

import com.guicedee.examples.kotlin.support.*;
import org.junit.jupiter.api.Test;
import org.eclipse.microprofile.health.HealthCheckResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsTest {
    @Test
    void readinessRequiresInitializationAndEnabledConfiguration() {
        var settings = new Settings();
        settings.setLabel("test");
        var state = new ReadinessState();
        var health = new ApplicationReadiness(settings, state);
        assertEquals(HealthCheckResponse.Status.DOWN, health.call().getStatus());
        state.getInitialized().set(true);
        assertEquals(HealthCheckResponse.Status.UP, health.call().getStatus());
        settings.setEnabled(false);
        assertEquals(HealthCheckResponse.Status.DOWN, health.call().getStatus());
        assertEquals(
                HealthCheckResponse.Status.UP, new ApplicationLiveness().call().getStatus());
    }
}
