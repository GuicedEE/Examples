package com.guicedee.examples.jwt.basic;

import com.guicedee.client.IGuiceContext;
import com.guicedee.client.annotations.GuiceOptions;
import com.guicedee.client.services.IGuiceDiscovery;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.microprofile.jwt.MicroProfileJwtContext;
import com.guicedee.microprofile.jwt.VertxJsonWebToken;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.auth.JWTOptions;
import io.vertx.ext.auth.PubSecKeyOptions;
import io.vertx.ext.auth.User;
import io.vertx.ext.auth.authentication.TokenCredentials;
import io.vertx.ext.auth.jwt.JWTAuth;
import io.vertx.ext.auth.jwt.JWTAuthOptions;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.security.SecureRandom;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates the MicroProfile JWT bridge with Vert.x JWTAuth.
 * <p>
 * This example:
 * <ol>
 *   <li>Creates a Vert.x JWTAuth provider with HMAC signing</li>
 *   <li>Generates and verifies a JWT token</li>
 *   <li>Bridges the Vert.x User to a MicroProfile JsonWebToken</li>
 *   <li>Sets the JWT in the request context</li>
 *   <li>Reads claims from the JsonWebToken API</li>
 * </ol>
 */
@GuiceOptions(discoveryMode = GuiceOptions.DiscoveryMode.SPI)
public class JwtExample {
    public static void main(String[] args) throws Exception {
        GuiceApplication.run(JwtExample.class);
        try {
            verifyClaims(IGuiceContext.get(Vertx.class));
        } finally {
            MicroProfileJwtContext.clear();
            IGuiceContext.instance().destroy();
        }
    }

    private static void verifyClaims(Vertx vertx) throws Exception {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        JWTAuth jwtAuth = JWTAuth.create(
                vertx,
                new JWTAuthOptions()
                        .addPubSecKey(
                                new PubSecKeyOptions().setAlgorithm("HS256").setBuffer(HexFormat.of().formatHex(key))));

        // 2. Generate a signed JWT
        String token = jwtAuth.generateToken(
                new JsonObject()
                        .put("sub", "user-42")
                        .put("iss", "https://example.guicedee.com")
                        .put("upn", "alice@guicedee.com")
                        .put("preferred_username", "alice")
                        .put("email_verified", true)
                        .put("groups", new JsonArray().add("admin").add("developer")),
                new JWTOptions().setAlgorithm("HS256").setExpiresInSeconds(3600).setAudience(List.of("my-api")));

        System.out.println("Generated JWT token (length=" + token.length() + ")");

        // 3. Verify the token
        User user = authenticate(jwtAuth, token);
        System.out.println("Token verified successfully");
        try {
            authenticate(jwtAuth, "invalid-token");
            throw new IllegalStateException("Expected an invalid token to be rejected");
        } catch (ExecutionException expected) {
            System.out.println("Invalid JWT rejected");
        }

        // 4. Bridge to MicroProfile JWT
        VertxJsonWebToken jwt = new VertxJsonWebToken(user);
        MicroProfileJwtContext.setCurrent(jwt);

        System.out.println();
        System.out.println("=== MicroProfile JWT Claims ===");
        System.out.println("Name:       " + jwt.getName());
        System.out.println("Subject:    " + jwt.getSubject());
        System.out.println("Issuer:     " + jwt.getIssuer());
        System.out.println("Token ID:   " + jwt.getTokenID());
        System.out.println("Groups:     " + jwt.getGroups());
        System.out.println("Audience:   " + jwt.getAudience());
        System.out.println("Expires:    " + jwt.getExpirationTime());
        System.out.println("Issued At:  " + jwt.getIssuedAtTime());
        System.out.println("All Claims: " + jwt.getClaimNames());

        // 5. Retrieve from context (simulating a request handler)
        JsonWebToken current = MicroProfileJwtContext.getCurrent();
        System.out.println();
        System.out.println("=== From MicroProfileJwtContext ===");
        System.out.println("Subject: " + current.getSubject());
        System.out.println("Name:    " + current.getName());

        var secured = IGuiceContext.get(SecuredService.class);
        if (!"user-42".equals(secured.getSubject()) || !"alice".equals(secured.getUsername())
                || !Set.of("admin", "developer").equals(secured.getRoles())
                || !Long.valueOf(jwt.getExpirationTime()).equals(secured.getExpiration())
                || !Boolean.TRUE.equals(secured.isEmailVerified())) {
            throw new IllegalStateException("Injected claims did not match the verified JWT");
        }
        secured.printClaims();
    }

    private static User authenticate(JWTAuth jwtAuth, String token) throws Exception {
        return jwtAuth.authenticate(new TokenCredentials(token))
                .toCompletionStage().toCompletableFuture().get(5, TimeUnit.SECONDS);
    }

    public static final class Discovery implements IGuiceDiscovery<Discovery> {
        @Override
        public Collection<Class<?>> classes() {
            return List.of(JwtExample.class, SecuredService.class);
        }
    }
}
