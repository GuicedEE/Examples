package com.guicedee.examples.kotlin.basic;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.client.utils.LogUtils;
import org.apache.logging.log4j.Level;

/** Starts the normal Guiced HTTP runtime; GET /kotlin/hello/world returns a Future-backed response. */
public final class KotlinExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            Smoke.verify();
            return;
        }
        GuiceApplication.run(() -> {
            LogUtils.addHighlightedConsoleLogger(Level.DEBUG);
            IGuiceContext.registerModule("com.guicedee.examples.kotlin.basic");
            var config = IGuiceContext.instance().getConfig();
            config.setClasspathScanning(true)
                    .setAnnotationScanning(true)
                    .setMethodInfo(true)
                    .setFieldInfo(true);
        });
    }
}
