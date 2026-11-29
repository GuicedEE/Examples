package com.guicedee.examples.kotlin.jwt.test;

import com.guicedee.examples.kotlin.jwt.JWTSmoke;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class JWTExampleTest {
    @Test
    @Timeout(120)
    void verifiesRunningApplication() throws Exception {
        JWTSmoke.verify();
    }
}
