package com.guicedee.examples.kotlin.rabbitmq;

import com.guicedee.examples.kotlin.support.ExampleBoot;

public final class RabbitMQExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            RabbitMQSmoke.verify();
            return;
        }
        ExampleBoot.run("com.guicedee.examples.kotlin.rabbitmq");
    }
}
