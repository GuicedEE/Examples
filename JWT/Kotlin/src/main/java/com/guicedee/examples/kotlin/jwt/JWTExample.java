package com.guicedee.examples.kotlin.jwt;

import com.guicedee.examples.kotlin.metricssupport.MetricsBoot;

public final class JWTExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            JWTSmoke.verify();
            return;
        }
        MetricsBoot.run("com.guicedee.examples.kotlin.jwt");
    }
}
