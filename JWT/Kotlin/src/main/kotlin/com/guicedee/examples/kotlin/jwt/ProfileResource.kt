package com.guicedee.examples.kotlin.jwt

import com.google.inject.Inject
import com.guicedee.client.IGuiceContext
import com.guicedee.client.scopes.CallScope
import com.guicedee.examples.kotlin.metricssupport.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.microprofile.jwt.MicroProfileJwtContext
import com.guicedee.microprofile.jwt.VertxJsonWebToken
import com.guicedee.telemetry.GuicedTelemetry
import com.guicedee.vertx.auth.jwt.*
import com.guicedee.vertx.web.spi.VertxRouterConfigurator
import io.opentelemetry.api.trace.SpanKind
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.security.SecurityScheme
import io.vertx.core.Future
import io.vertx.ext.auth.jwt.JWTAuth
import io.vertx.ext.web.Router
import io.vertx.ext.web.RoutingContext
import io.vertx.ext.web.handler.JWTAuthHandler
import jakarta.annotation.security.RolesAllowed
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType
import org.eclipse.microprofile.jwt.Claim
import org.eclipse.microprofile.jwt.JsonWebToken

@JwtAuthOptions(algorithm = "RS256", issuer = "kotlin-example", audience = ["kotlin-api"], leeway = 0,
    pubSecKeys = [JwtPubSecKey(algorithm = "RS256", path = "\${EXAMPLE_JWT_PUBLIC_KEY}")],
    authorizationType = JwtAuthorizationType.MICROPROFILE)
class JwtRoutes : VertxRouterConfigurator<JwtRoutes> {
    override fun sortOrder(): Int = Int.MIN_VALUE + 45
    override fun builder(router: Router): Router {
        router.route("/kotlin/profile*").handler(JWTAuthHandler.create(IGuiceContext.get(JWTAuth::class.java)))
        return router
    }
}

/** Resolve these fields after verified identity is installed in the coroutine's active call scope. */
@CallScope
class Identity {
    @field:Claim("sub") lateinit var subject: String
    @field:Claim("groups") lateinit var groups: Set<String>
    @field:Inject lateinit var jwt: JsonWebToken
}

@Schema(description = "Profile of the authenticated caller")
data class Profile(val subject: String, val groups: Set<String>, val greeting: String)

@Path("/kotlin/profile")
@Produces(MediaType.APPLICATION_JSON)
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class ProfileResource @Inject constructor(private val runtime: GuicedCoroutines,
    private val metrics: OperationMetrics, private val work: Work) {
    @GET
    @RolesAllowed("reader")
    @Operation(summary = "Read your profile", security = [SecurityRequirement(name = "bearerAuth")])
    @ApiResponse(responseCode = "200", description = "Verified caller",
        content = [Content(schema = Schema(implementation = Profile::class))])
    @ApiResponse(responseCode = "401", description = "Missing or invalid token")
    @ApiResponse(responseCode = "403", description = "Reader role required")
    fun profile(context: RoutingContext): Future<Profile> {
        val user = requireNotNull(context.user())
        val parent = GuicedTelemetry.extract(context.request().headers())
        return runtime.future {
            metrics.measure(com.guicedee.examples.kotlin.metricssupport.Operation.PROFILE) {
                Tracing.span("jwt.profile", SpanKind.INTERNAL, parent) {
                    val previous = MicroProfileJwtContext.getCurrent()
                    MicroProfileJwtContext.setCurrent(VertxJsonWebToken(user))
                    try {
                        val identity = IGuiceContext.get(Identity::class.java)
                        check(identity.jwt.subject == identity.subject)
                        val greeting = work.process(identity.subject)
                        check(IGuiceContext.get(Identity::class.java) === identity)
                        check(MicroProfileJwtContext.getCurrent().subject == identity.subject)
                        Profile(identity.subject, identity.groups, greeting)
                    } finally { MicroProfileJwtContext.setCurrent(previous) }
                }
            }
        }
    }
}
