package com.guicedee.examples.kotlin.mailclient;

import com.guicedee.examples.kotlin.support.ExampleBoot;

public final class MailClientExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            MailClientSmoke.verify();
            return;
        }
        ExampleBoot.run("com.guicedee.examples.kotlin.mailclient");
    }
}
