package com.guicedee.examples.kotlin.metricssupport.test;

import com.guicedee.examples.kotlin.metricssupport.MetricsVerification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class MetricsCompletionTest {
    @Test
    @Timeout(60)
    void cancellationTimingIncludesSuspendingCleanup() {
        MetricsVerification.verify();
    }
}
