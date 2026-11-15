package com.guicedee.examples.kotlin.restclient.test;

import com.guicedee.examples.kotlin.restclient.RestClientSmoke;
import org.junit.jupiter.api.Test;

class RestClientExampleTest {
    @Test
    void callsTheRealHttpClientAndPreservesFailuresAndCancellation() {
        RestClientSmoke.verify();
    }
}
