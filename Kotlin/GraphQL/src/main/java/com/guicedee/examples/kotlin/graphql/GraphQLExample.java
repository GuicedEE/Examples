package com.guicedee.examples.kotlin.graphql;

import com.guicedee.examples.kotlin.metricssupport.MetricsBoot;

public final class GraphQLExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            GraphQLSmoke.verify();
            return;
        }
        MetricsBoot.run("com.guicedee.examples.kotlin.graphql");
    }
}
