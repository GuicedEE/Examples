/**
 * Auth configuration — JWT authentication + property-file authorization.
 * <p>
 * JWT tokens are signed with HS256 using {@code EXAMPLE_JWT_SECRET}.
 * Roles and permissions are loaded from {@code auth.properties} (Shiro format).
 * <p>
 * Override at deploy time:
 * <ul>
 *   <li>{@code EXAMPLE_JWT_SECRET} sets a development signing key</li>
 *   <li>{@code VERTX_AUTH_PROPERTIES_PATH=prod-auth.properties}</li>
 * </ul>
 */
@JwtAuthOptions(
        pubSecKeys = @JwtPubSecKey(algorithm = "HS256", buffer = "${EXAMPLE_JWT_SECRET}"),
        algorithm = "HS256",
        issuer = "vertx-auth-example",
        expiresInSeconds = 3600
)
@PropertyFileAuthOptions(path = "auth.properties")
package com.guicedee.examples.vertx.auth;

import com.guicedee.vertx.auth.jwt.JwtAuthOptions;
import com.guicedee.vertx.auth.jwt.JwtPubSecKey;
import com.guicedee.vertx.auth.properties.PropertyFileAuthOptions;

