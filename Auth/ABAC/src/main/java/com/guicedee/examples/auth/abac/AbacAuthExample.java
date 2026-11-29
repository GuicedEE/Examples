package com.guicedee.examples.auth.abac;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Demonstrates ABAC (Attribute-Based Access Control) authorization with Guiced.
 * <p>
 * ABAC provides AuthZ only — this example pairs it with JWT for AuthN.
 * Policies are defined inline in the {@code @AbacOptions} annotation on the package-info.
 */
public class AbacAuthExample
{
    public static void main(String[] args)
    {
        String secret = System.getenv("EXAMPLE_JWT_SECRET");
        if (secret == null || secret.length() < 32)
        {
            throw new IllegalArgumentException("Set EXAMPLE_JWT_SECRET to at least 32 characters");
        }

        System.setProperty("HTTP_ENABLED", "true");

        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(() -> {
            IGuiceContext.registerModule("com.guicedee.examples.auth.abac");
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("ABAC Auth example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");
    }
}

