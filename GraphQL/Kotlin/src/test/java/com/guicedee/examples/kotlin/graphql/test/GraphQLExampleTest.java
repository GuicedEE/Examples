package com.guicedee.examples.kotlin.graphql.test;

import com.guicedee.examples.kotlin.graphql.GraphQLSmoke;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class GraphQLExampleTest {
    @Test
    @Timeout(120)
    void verifiesRunningApplication() throws Exception {
        GraphQLSmoke.verify();
    }
}
