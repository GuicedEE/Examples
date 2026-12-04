package com.guicedee.examples.rabbitmq.basic;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.rabbit.QueueExchange;
import com.guicedee.rabbit.QueuePublisher;
import com.guicedee.rabbit.RabbitConnectionOptions;
import com.guicedee.rabbit.implementations.RabbitPostStartup;
import com.google.inject.Inject;
import com.google.inject.name.Named;
import io.vertx.core.Future;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Demonstrates RabbitMQ messaging with annotation-driven exchanges, queues,
 * consumers, and publishers. Requires a running RabbitMQ instance on localhost.
 */
@RabbitConnectionOptions(value = "example-connection", host = "localhost", user = "guest", password = "guest")
@QueueExchange(value = "example-exchange", exchangeType = QueueExchange.ExchangeType.Direct, durable = true)
public class RabbitMQExample {
    @Inject
    @Named("order-events")
    private QueuePublisher orderPublisher;

    public static void main(String[] args) throws InterruptedException, ExecutionException, TimeoutException {
        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(() -> {
            IGuiceContext.registerModule("com.guicedee.examples.rabbitmq.basic");
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("RabbitMQ example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");

        RabbitMQExample example = IGuiceContext.get(RabbitMQExample.class);
        awaitOrderQueue();
        example.orderPublisher.publish("{\"orderId\":\"ORD-001\",\"item\":\"Widget\"}");

        System.out.println("Published order event to RabbitMQ");
    }

    private static void awaitOrderQueue() throws InterruptedException, ExecutionException, TimeoutException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        Future<?> ready;
        while ((ready = RabbitPostStartup.getQueueConsumerFutures().get("order-events")) == null) {
            if (System.nanoTime() >= deadline) {
                throw new TimeoutException("RabbitMQ did not declare the order-events queue");
            }
            Thread.sleep(Duration.ofMillis(25));
        }
        ready.toCompletionStage().toCompletableFuture().get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
    }
}
