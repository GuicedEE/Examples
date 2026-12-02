package com.guicedee.examples.kotlin.faulttolerance;

import com.guicedee.examples.kotlin.metricssupport.MetricsBoot;

public final class FaultToleranceExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            FaultToleranceSmoke.verify();
            System.exit(0);
            return;
        }
        MetricsBoot.run("com.guicedee.examples.kotlin.faulttolerance");
    }
}
