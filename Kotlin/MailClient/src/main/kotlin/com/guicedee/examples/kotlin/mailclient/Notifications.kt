package com.guicedee.examples.kotlin.mailclient

import com.google.inject.Inject
import com.google.inject.Singleton
import com.google.inject.name.Named
import com.guicedee.client.IGuiceContext
import com.guicedee.client.services.lifecycle.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.mailclient.MailService
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.smallrye.mutiny.Uni
import io.vertx.core.Future
import io.vertx.kotlin.coroutines.coAwait
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType

@Singleton
class Notifications @Inject constructor(@Named("kotlin-mail") private val mail: MailService, private val work: Work) {
    suspend fun send(to: String, text: String): String = Tracing.span("mail.send", SpanKind.CLIENT, Context.current(),
        mapOf("network.protocol.name" to "smtp")) {
        val body = work.process(text)
        mail.sendText(to, "Kotlin notification", body).coAwait()
        "accepted" // SMTP acceptance is not proof of delivery to a person's inbox.
    }
}

@Path("/kotlin/mail") @Produces(MediaType.TEXT_PLAIN)
class MailResource @Inject constructor(private val runtime: GuicedCoroutines, private val service: Notifications) {
    @POST @Consumes(MediaType.TEXT_PLAIN)
    fun send(@QueryParam("to") recipient: String, text: String): Future<String> {
        val parent = Context.current()
        return runtime.future { Tracing.span("mail.request", SpanKind.INTERNAL, parent) { service.send(recipient, text) } }
    }
}

class MailClientLifecycle : IGuicePostStartup<MailClientLifecycle>, IGuicePreDestroy<MailClientLifecycle> {
    @field:Inject lateinit var state: ReadinessState
    @field:Inject @field:Named("kotlin-mail") lateinit var mail: MailService
    override fun postLoad(): List<Uni<Boolean>> = listOf(Uni.createFrom().item { state.initialized.set(true); true })
    override fun onDestroy() {
        state = IGuiceContext.get(ReadinessState::class.java)
        mail = IGuiceContext.get(com.google.inject.Key.get(MailService::class.java, com.google.inject.name.Names.named("kotlin-mail")))
        state.initialized.set(false)
        ExampleBoot.await(mail.mailClient.close())
    }
    override fun sortOrder(): Int = Int.MAX_VALUE - 1900 // After managed coroutines drain, before Vert.x closes.
}
