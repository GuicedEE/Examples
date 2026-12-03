package com.guicedee.examples.ibmmq.basic;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.ibmmq.IBMMQPublisher;
import com.google.inject.Inject;
import com.google.inject.name.Named;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates IBM MQ messaging with annotation-driven queues,
 * consumers, and publishers. Requires a running IBM MQ instance.
 */
public class IBMMQExample {
    @Inject
    @Named("DEV.QUEUE.1")
    private IBMMQPublisher orderPublisher;

    public static void main(String[] args) throws Exception {
        LocalDateTime startTime = LocalDateTime.now();

        GuiceApplication.run(() -> {
            IGuiceContext.registerModule("com.guicedee.examples.ibmmq.basic");
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });

        LocalDateTime endTime = LocalDateTime.now();
        System.out.println("IBM MQ example started in " + ChronoUnit.MILLIS.between(startTime, endTime) + "ms");

        String order = "{\"orderId\":\"ORD-001\",\"item\":\"Widget\"}";
        boolean verify = Arrays.asList(args).contains("--verify");
        try {
            IBMMQExample example = IGuiceContext.get(IBMMQExample.class);
            if (verify) {
                String correlationId = UUID.randomUUID().toString();
                var receipt = OrderConsumer.expectOrder(order, correlationId);
                example.orderPublisher.publish(order, correlationId);
                receipt.get(15, TimeUnit.SECONDS);
                System.out.println("IBM_MQ_ROUND_TRIP_OK");
            } else {
                example.orderPublisher.publish(order);
                System.out.println("Published order event to IBM MQ");
            }
        } finally {
            if (verify) {
                IGuiceContext.instance().destroy();
            }
        }
    }
}
