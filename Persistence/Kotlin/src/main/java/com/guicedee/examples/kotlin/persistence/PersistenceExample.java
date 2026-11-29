package com.guicedee.examples.kotlin.persistence;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.client.utils.LogUtils;
import org.apache.logging.log4j.Level;

/** Starts the normal Guiced HTTP runtime; POST /kotlin/notes persists a note asynchronously. */
public final class PersistenceExample {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--verify".equals(args[0])) {
            PersistenceSmoke.verify();
            return;
        }
        GuiceApplication.run(() -> {
            LogUtils.addHighlightedConsoleLogger(Level.DEBUG);
            IGuiceContext.registerModule("com.guicedee.examples.kotlin.persistence");
            var config = IGuiceContext.instance().getConfig();
            config.setClasspathScanning(true)
                    .setAnnotationScanning(true)
                    .setMethodInfo(true)
                    .setFieldInfo(true);
        });
    }
}
