package com.guicedee.examples.rabbitmq.basic;

import com.guicedee.rabbit.QueueConsumer;
import com.guicedee.rabbit.QueueDefinition;
import com.guicedee.rabbit.QueueOptions;
import io.vertx.rabbitmq.RabbitMQMessage;

/**
 * Consumes messages from the "order-events" queue.
 * Discovered by GuicedEE at startup.
 */
@QueueDefinition(value = "order-events", options = @QueueOptions(durable = true))
public class OrderConsumer implements QueueConsumer
{
    @Override
    public void consume(RabbitMQMessage message)
    {
        System.out.println("Received order event: " + message.body());
    }
}

