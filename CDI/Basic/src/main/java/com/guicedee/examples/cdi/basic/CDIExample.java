package com.guicedee.examples.cdi.basic;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import jakarta.inject.Inject;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Demonstrates using Jakarta CDI annotations (@ApplicationScoped, @Inject)
 * with the Guiced CDI bridge. CDI annotations are mapped to their Guice equivalents.
 */
public class CDIExample {
    @Inject
    private GreetingService greetingService;

    public static void main(String[] args) {
        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(() -> {
            IGuiceContext.registerModule("com.guicedee.examples.cdi.basic");
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("Started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");

        try {
            CDIExample example = IGuiceContext.get(CDIExample.class);
            if (example.greetingService != IGuiceContext.get(GreetingService.class)) {
                throw new IllegalStateException("Expected the injected application-scoped greeting service to be reused");
            }
            String intercepted = example.greetingService.greet("World");
            String control = example.greetingService.plainGreeting("World");
            if (!"[CDI] Hello from CDI, World (intercepted)!".equals(intercepted)
                    || !"Hello from CDI, World!".equals(control)) {
                throw new IllegalStateException("Unexpected intercepted and control greetings: " + intercepted + " / " + control);
            }
            System.out.println(intercepted);
            System.out.println(control);
        } finally {
            IGuiceContext.instance().destroy();
        }
    }
}
