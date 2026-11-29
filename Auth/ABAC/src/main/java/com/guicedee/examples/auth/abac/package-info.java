/**
 * ABAC (Attribute-Based Access Control) authorization example.
 * <p>
 * Uses inline JSON policies to define authorization rules.
 * ABAC is AuthZ only — pair with JWT or another AuthN provider.
 * <p>
 * The inline policies grant administrators wildcard permissions and developers
 * the "web:GET" permission.
 */
@AbacOptions(policies = {"""
    {
      "name": "Admin full access",
      "attributes": {
        "/principal/groups": {"has": "admin"}
      },
      "authorizations": [
        {"type": "wildcard", "permission": "*"}
      ]
    }
    """, """
    {
      "name": "Developer read-only",
      "attributes": {
        "/principal/groups": {"has": "developer"}
      },
      "authorizations": [
        {"type": "wildcard", "permission": "web:GET"}
      ]
    }
    """})
@JwtAuthOptions(
        pubSecKeys = @JwtPubSecKey(algorithm = "HS256", buffer = "${EXAMPLE_JWT_SECRET}"),
        algorithm = "HS256",
        issuer = "guicedee-example")
package com.guicedee.examples.auth.abac;

import com.guicedee.vertx.auth.abac.AbacOptions;
import com.guicedee.vertx.auth.jwt.JwtAuthOptions;
import com.guicedee.vertx.auth.jwt.JwtPubSecKey;
