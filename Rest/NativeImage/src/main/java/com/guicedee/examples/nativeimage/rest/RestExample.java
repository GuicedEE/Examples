package com.guicedee.examples.nativeimage.rest;

import com.guicedee.client.annotations.EnvironmentProperty;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;

import java.util.Collection;
import java.util.List;

@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
@EnvironmentProperty(name = "HTTP_ENABLED", value = "true")
@EnvironmentProperty(name = "HTTP_HOST", value = "127.0.0.1")
@EnvironmentProperty(name = "TELEMETRY_ENABLED", value = "false")
public final class RestExample {
    public static void main(String[] args) {
        GuiceApplication.run(RestExample.class);
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(HelloResource.class);
        }
    }

    public static final class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(RestExample.class, HelloResource.class);
        }
    }
}
