package com.guicedee.examples.cdi.basic;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * A CDI-annotated service. The Guiced CDI bridge maps @ApplicationScoped to a Guice singleton.
 */
@ApplicationScoped
public class GreetingService {
    @Greeting
    public String greet(String name) {
        return plainGreeting(name);
    }

    public String plainGreeting(String name) {
        return "Hello from CDI, " + name + "!";
    }
}
