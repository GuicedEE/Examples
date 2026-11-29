package com.guicedee.examples.kotlin.graphql

import com.google.inject.Inject
import com.google.inject.Singleton
import com.guicedee.client.IGuiceContext
import com.guicedee.examples.kotlin.metricssupport.*
import com.guicedee.examples.kotlin.support.*
import com.guicedee.kotlin.GuicedCoroutines
import com.guicedee.telemetry.GuicedTelemetry
import com.guicedee.vertx.graphql.services.*
import graphql.schema.DataFetchingEnvironment
import graphql.schema.idl.*
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.vertx.core.Future
import io.vertx.ext.web.RoutingContext
import org.dataloader.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class Book(val id: String, val title: String, val authorId: String)
data class Author(val id: String, val name: String)

/** In-memory catalog keeps the GraphQL example self-contained; Persistence has a separate database example. */
@Singleton
class Catalog @Inject constructor(private val runtime: GuicedCoroutines,
    private val metrics: OperationMetrics, private val work: Work) {
    private val books = ConcurrentHashMap(mapOf("1" to Book("1", "Coroutines", "a"), "2" to Book("2", "Reactive APIs", "a")))
    private val authors = ConcurrentHashMap(mapOf("a" to Author("a", "Ada")))
    val batches = AtomicInteger()
    val loadedKeys = AtomicInteger()
    val registries = AtomicInteger()

    fun books(parent: Context): Future<List<Book>> = runtime.future {
        metrics.measure(Operation.QUERY) { Tracing.span("graphql.books", SpanKind.INTERNAL, parent) {
            work.process("query")
            books.values.sortedBy { it.id }
        } }
    }
    fun rename(name: String, parent: Context): Future<Author> = runtime.future {
        metrics.measure(Operation.MUTATION) { Tracing.span("graphql.rename", SpanKind.INTERNAL, parent) {
            require(name.isNotBlank() && name.length <= 80) { "Invalid author name" }
            work.process("mutation")
            Author("a", name).also { authors["a"] = it }
        } }
    }
    fun authors(ids: List<String>): Future<List<Author?>> = runtime.future {
        metrics.measure(Operation.BATCH) {
            batches.incrementAndGet()
            loadedKeys.addAndGet(ids.size)
            work.process("batch")
            ids.map { authors[it] }
        }
    }
    fun fail(): Future<String> = runtime.future { metrics.measure(Operation.QUERY) {
        work.process("failure")
        error("Example resolver failure")
    } }
}

class BookSchema : IGraphQLSchemaProvider<BookSchema> {
    override fun getTypeDefinitions(): TypeDefinitionRegistry = SchemaParser().parse("""
        type Query { books: [Book!]!, failure: String }
        type Mutation { renameAuthor(name: String!): Author! }
        type Book { id: ID!, title: String!, author: Author! }
        type Author { id: ID!, name: String! }
    """.trimIndent())

    override fun configureWiring(builder: RuntimeWiring.Builder): RuntimeWiring.Builder = builder
        .type("Query") { type -> type
            .dataFetcher("books") { env -> catalog().books(parent(env)) }
            .dataFetcher("failure") { catalog().fail() } }
        .type("Mutation") { type -> type.dataFetcher("renameAuthor") { env ->
            catalog().rename(requireNotNull(env.getArgument<String>("name")), parent(env))
        } }
        .type("Book") { type -> type.dataFetcher("author") { env ->
            env.getDataLoader<String, Author>("authors")!!.load(env.getSource<Book>()!!.authorId)
        } }

    private fun catalog() = IGuiceContext.get(Catalog::class.java)
    private fun parent(env: DataFetchingEnvironment): Context {
        val request = env.graphQlContext.get<RoutingContext>(RoutingContext::class.java)
            ?: return Context.root()
        return GuicedTelemetry.extract(request.request().headers())
    }
}

/** Never share DataLoader caches across HTTP requests. */
class AuthorLoaders : IGraphQLDataLoaderProvider<AuthorLoaders> {
    override fun configureDataLoaders(registry: DataLoaderRegistry) {
        val catalog = IGuiceContext.get(Catalog::class.java)
        catalog.registries.incrementAndGet()
        registry.register("authors", DataLoaderFactory.newDataLoader<String, Author> { ids ->
            catalog.authors(ids).toCompletionStage()
        })
    }
}
