package com.guicedee.examples.kotlin.faulttolerance.test;

import com.guicedee.examples.kotlin.faulttolerance.FaultToleranceSmoke;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class FaultToleranceExampleTest {
    @Test
    @Timeout(120)
    void verifiesRunningApplication() throws Exception {
        FaultToleranceSmoke.verify();
    }
}
