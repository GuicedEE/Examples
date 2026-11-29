package com.guicedee.examples.kotlin.persistence

import com.google.inject.Inject
import com.google.inject.Provider
import com.guicedee.client.IGuiceContext
import com.guicedee.client.scopes.CallScope
import com.guicedee.client.scopes.CallScoper
import com.guicedee.kotlin.GuicedCoroutines
import io.smallrye.mutiny.coroutines.awaitSuspending
import io.smallrye.mutiny.coroutines.uni
import io.vertx.core.Future
import jakarta.persistence.*
import jakarta.ws.rs.*
import jakarta.ws.rs.core.MediaType
import kotlinx.coroutines.*
import org.hibernate.reactive.mutiny.Mutiny
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicBoolean

/** Mutable, open JPA entity with a no-arg constructor; DTOs remain immutable data classes. */
@Entity
@Table(name = "kotlin_notes")
open class Note {
    @field:Id @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    open var id: Long? = null
    @field:Column(name = "body", nullable = false)
    open var text: String = ""
    constructor()
    constructor(text: String) { this.text = text }
}

data class NewNote(val text: String)
data class NoteView(val id: Long, val text: String)
@CallScope class PersistenceCall { var text: String = "" }

class NoteRepository @Inject constructor(val factory: Mutiny.SessionFactory, private val calls: Provider<PersistenceCall>) {
    /**
     * Work is a child of the caller, so cancellation reaches it. Await the enclosing Hibernate
     * operation non-cancellably so rollback and session close finish before the caller completes.
     * Never launch parallel database operations against this shared session.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun <T> transaction(work: suspend (Mutiny.Session) -> T): T = coroutineScope {
        val owner = this
        withContext(NonCancellable) {
            factory.withTransaction<T> { session, _ -> uni(owner) { work(session) } }.awaitSuspending()
        }
    }

    suspend fun create(text: String): NoteView = transaction { session ->
        val call = calls.get()
        call.text = text
        val note = Note(text)
        session.persist(note).awaitSuspending()
        session.flush().awaitSuspending()
        check(calls.get() === call && call.text == text) { "Persistence call scope crossed requests" }
        NoteView(checkNotNull(note.id), note.text)
    }

    suspend fun find(id: Long): NoteView = transaction { session ->
        val note = session.find(Note::class.java, id).awaitSuspending() ?: throw NotFoundException()
        NoteView(checkNotNull(note.id), note.text)
    }

    suspend fun count(text: String): Long = transaction { session ->
        session.createQuery("select count(n) from Note n where n.text = :text", Long::class.javaObjectType)
            .setParameter("text", text).singleResult.awaitSuspending()
    }

    suspend fun rollback(text: String): Unit = transaction { session ->
        session.persist(Note(text)).awaitSuspending()
        session.flush().awaitSuspending()
        throw IllegalArgumentException("demonstrated rollback")
    }

    /** Used by executable verification to hold a real flushed write across cancellation/shutdown. */
    suspend fun pendingWrite(text: String, inserted: CompletableFuture<Void>, cleaned: AtomicBoolean): Unit = transaction { session ->
        session.persist(Note(text)).awaitSuspending()
        session.flush().awaitSuspending()
        try {
            inserted.complete(null)
            awaitCancellation()
        } finally {
            withContext(NonCancellable) {
                delay(30)
                check(factory.isOpen) { "Persistence closed before coroutine cleanup" }
                check(IGuiceContext.get(CallScoper::class.java).isStartedScope)
                // A real query proves the session/connection still works during cleanup.
                session.createQuery("select count(n) from Note n", Long::class.javaObjectType).singleResult.awaitSuspending()
                cleaned.set(true)
            }
        }
    }
}

@Path("/kotlin/notes")
@Produces(MediaType.APPLICATION_JSON)
class NotesResource @Inject constructor(private val coroutines: GuicedCoroutines, private val notes: NoteRepository) {
    @POST @Consumes(MediaType.APPLICATION_JSON)
    fun create(request: NewNote): Future<NoteView> = coroutines.future { notes.create(request.text) }
    @GET @Path("/{id}")
    fun get(@PathParam("id") id: Long): Future<NoteView> = coroutines.future { notes.find(id) }
}
