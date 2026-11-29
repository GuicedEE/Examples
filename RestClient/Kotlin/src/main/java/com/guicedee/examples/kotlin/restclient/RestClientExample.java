package com.guicedee.examples.kotlin.restclient;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.client.utils.LogUtils;
import org.apache.logging.log4j.Level;

/** Starts the normal Guiced HTTP runtime; GET /kotlin/customers/Ada returns a Future-backed response. */
public final class RestClientExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            RestClientSmoke.verify();
            return;
        }
        GuiceApplication.run(() -> {
            LogUtils.addHighlightedConsoleLogger(Level.DEBUG);
            IGuiceContext.registerModule("com.guicedee.examples.kotlin.restclient");
            var config = IGuiceContext.instance().getConfig();
            config.setClasspathScanning(true)
                    .setAnnotationScanning(true)
                    .setMethodInfo(true)
                    .setFieldInfo(true);
        });
    }
}
