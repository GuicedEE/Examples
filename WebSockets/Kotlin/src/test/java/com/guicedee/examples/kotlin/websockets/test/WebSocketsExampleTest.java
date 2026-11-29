package com.guicedee.examples.kotlin.websockets.test;

import com.guicedee.examples.kotlin.websockets.WebSocketsSmoke;
import org.junit.jupiter.api.Test;

class WebSocketsExampleTest {
    @Test
    void verifiesTwoRealClientsDisconnectCancellationAndTracing() {
        WebSocketsSmoke.verify();
    }
}
