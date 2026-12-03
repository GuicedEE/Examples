package com.guicedee.examples.nativeimage.inject;

import com.google.inject.AbstractModule;
import com.google.inject.Scopes;
import com.google.inject.matcher.Matchers;
import com.guicedee.client.IGuiceContext;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.lifecycle.IGuiceModule;
import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import io.smallrye.mutiny.Uni;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public final class InjectExample {
    public static void main(String[] args) {
        GuiceApplication.run(InjectExample.class);
        try {
            if (Arrays.asList(args).contains("--scan-probe")) {
                if (IGuiceContext.instance().getScanResult() == null) {
                    throw new IllegalStateException("Expected a ClassGraph scan result");
                }
                System.out.println("[discovery] JVM ClassGraph scan completed");
            }
            Greeter greeter = IGuiceContext.get(Greeter.class);
            if (greeter != IGuiceContext.get(Greeter.class)) {
                throw new IllegalStateException("Expected the same scoped Greeter on both lookups");
            }
            System.out.println("[scope] Greeter singleton reused");
            System.out.println(greeter.greet("World"));
        } finally {
            IGuiceContext.instance().destroy();
        }
    }

    private static boolean isGreeting(Method method) {
        return method.getName().equals("greet");
    }

    public static class Greeter {
        public String greet(String name) {
            return "Hello, " + name + "!";
        }
    }

    public static final class GreetingModule extends AbstractModule implements IGuiceModule<GreetingModule> {
        @Override
        protected void configure() {
            bind(Greeter.class).in(Scopes.SINGLETON);
            bindInterceptor(
                    Matchers.only(Greeter.class),
                    InjectExample::isGreeting,
                    invocation -> "[intercepted] " + invocation.proceed());
        }
    }

    public static final class StartupHook implements IGuicePostStartup<StartupHook> {
        @Override
        public List<Uni<Boolean>> postLoad() {
            System.out.println("[PostStartup] Guiced is ready!");
            return List.of(Uni.createFrom().item(true));
        }

        @Override
        public Integer sortOrder() {
            return Integer.MAX_VALUE;
        }
    }

    public static final class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.reflect(InjectExample.class);
            // The image builder and the runtime binding use the same method selection.
            registration.intercept(Greeter.class, InjectExample::isGreeting);
        }
    }
}
