package com.guicedee.examples.kotlin.websockets;

import com.guicedee.examples.kotlin.support.ExampleBoot;

public final class WebSocketsExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            WebSocketsSmoke.verify();
            return;
        }
        ExampleBoot.run("com.guicedee.examples.kotlin.websockets");
    }
}
