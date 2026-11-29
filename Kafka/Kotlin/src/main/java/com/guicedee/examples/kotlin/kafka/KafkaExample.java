package com.guicedee.examples.kotlin.kafka;

import com.guicedee.examples.kotlin.support.ExampleBoot;

public final class KafkaExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            KafkaSmoke.verify();
            return;
        }
        ExampleBoot.run("com.guicedee.examples.kotlin.kafka");
    }
}
