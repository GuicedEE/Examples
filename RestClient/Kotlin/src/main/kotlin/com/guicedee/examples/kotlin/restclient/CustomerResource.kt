package com.guicedee.examples.kotlin.restclient

import com.google.inject.Inject
import com.google.inject.name.Named
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.rest.client.RestClient
import com.guicedee.rest.client.annotations.Endpoint
import io.smallrye.mutiny.coroutines.awaitSuspending
import io.vertx.core.Future
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType

data class Customer(val name: String, val language: String = "Kotlin")

class CustomerService {
    @field:Inject
    @field:Named("kotlin-customers")
    @field:Endpoint(url = "\${KOTLIN_CUSTOMER_BASE:http://127.0.0.1:8081}/customers/{name}")
    lateinit var client: RestClient<Void, Customer>

    suspend fun fetch(name: String): Customer = client.pathParam("name", name).send().awaitSuspending()
}

@Path("/kotlin/customers")
@Produces(MediaType.APPLICATION_JSON)
class CustomerResource @Inject constructor(private val coroutines: GuicedCoroutines, private val customers: CustomerService) {
    @GET
    @Path("/{name}")
    fun get(@PathParam("name") name: String): Future<Customer> = coroutines.future { customers.fetch(name) }
}
