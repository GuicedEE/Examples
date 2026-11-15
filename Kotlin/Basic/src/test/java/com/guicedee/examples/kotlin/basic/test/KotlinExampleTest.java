package com.guicedee.examples.kotlin.basic.test;

import com.guicedee.examples.kotlin.basic.Smoke;
import org.junit.jupiter.api.Test;

class KotlinExampleTest {
    @Test
    void servesConcurrentRequestsAndEventBusMessagesThenAwaitsCoroutineCleanup() throws Exception {
        Smoke.verify();
    }
}
