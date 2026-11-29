/**
 * JWT authentication example.
 * <p>
 * Configures Vert.x JWTAuth with HMAC signing via {@code @JwtAuthOptions}.
 * Set EXAMPLE_JWT_SECRET to a development signing key.
 */
@JwtAuthOptions(
        pubSecKeys = @JwtPubSecKey(algorithm = "HS256", buffer = "${EXAMPLE_JWT_SECRET}"),
        algorithm = "HS256",
        issuer = "guicedee-example",
        audience = {"my-api"},
        expiresInSeconds = 3600,
        authorizationType = JwtAuthorizationType.MICROPROFILE)
package com.guicedee.examples.auth.jwt;

import com.guicedee.vertx.auth.jwt.JwtAuthOptions;
import com.guicedee.vertx.auth.jwt.JwtAuthorizationType;
import com.guicedee.vertx.auth.jwt.JwtPubSecKey;
