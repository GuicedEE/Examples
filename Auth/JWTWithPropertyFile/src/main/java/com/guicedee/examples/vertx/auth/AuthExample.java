package com.guicedee.examples.vertx.auth;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;

/**
 * Entry point for the Vert.x Auth example.
 * <p>
 * Demonstrates JWT authentication + property-file authorization
 * with a protected REST endpoint.
 * <p>
 * <strong>To test:</strong>
 * <ol>
 *   <li>POST /api/auth/login with {"username":"tim","password":"mypassword"} → returns JWT token</li>
 *   <li>GET /api/auth/protected with header "Authorization: Bearer &lt;token&gt;" → returns user info</li>
 *   <li>GET /api/auth/admin with header "Authorization: Bearer &lt;token&gt;" → admin-only endpoint</li>
 * </ol>
 */
public class AuthExample
{
    public static void main(String[] args)
    {
        String secret = System.getenv("EXAMPLE_JWT_SECRET");
        if (secret == null || secret.length() < 32)
        {
            throw new IllegalArgumentException("Set EXAMPLE_JWT_SECRET to at least 32 characters");
        }

        GuiceApplication.run(() -> {
            IGuiceContext.registerModule("com.guicedee.examples.vertx.auth");
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });
        System.out.println("Auth example running on http://localhost:8080");
        System.out.println("  POST /api/auth/login   — get JWT token");
        System.out.println("  GET  /api/auth/me       — protected (any authenticated user)");
        System.out.println("  GET  /api/auth/admin    — admin only (@RolesAllowed)");
    }
}

