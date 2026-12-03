package com.guicedee.examples.hazelcast.jcache;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedhazelcast.HazelcastServerOptions;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.nativeimage.GuiceNativeConfiguration;
import com.guicedee.nativeimage.GuiceNativeRegistration;
import com.hazelcast.core.HazelcastInstance;
import javax.cache.CacheManager;
import javax.cache.annotation.CachePut;
import javax.cache.annotation.CacheRemove;
import javax.cache.annotation.CacheResult;
import javax.cache.annotation.CacheValue;
import javax.cache.configuration.MutableConfiguration;

@HazelcastServerOptions(clusterName = "guiced-jcache-example", startLocal = true, clustered = false,
        joinType = HazelcastServerOptions.JoinType.NONE, interfaces = "127.0.0.1", port = 0)
public class HazelcastJCacheExample {
    private static final String CACHE = "greetings";

    public static void main(String[] args) {
        System.setProperty("hazelcast.jcache.provider.type", "server");
        GuiceApplication.run(() -> {
            IGuiceContext.registerModule(HazelcastJCacheExample.class);
            IGuiceContext.getContext().getConfig().setServiceLoadWithClassPath(true);
        });

        HazelcastInstance member;
        try {
            member = IGuiceContext.get(HazelcastInstance.class);
            CacheManager manager = IGuiceContext.get(CacheManager.class);
            manager.createCache(CACHE, new MutableConfiguration<>());
            Greetings greetings = IGuiceContext.get(Greetings.class);
            check("Hello, Guiced (1)", greetings.find("Guiced"));
            check("Hello, Guiced (1)", greetings.find("Guiced"));
            greetings.refresh("Guiced", "Updated greeting");
            check("Updated greeting", greetings.find("Guiced"));
            greetings.evict("Guiced");
            check("Hello, Guiced (2)", greetings.find("Guiced"));
        } finally {
            IGuiceContext.instance().destroy();
        }
        if (member.getLifecycleService().isRunning()) {
            throw new IllegalStateException("Guiced did not stop the Hazelcast member");
        }
        System.out.println("HAZELCAST_JCACHE_OK");
    }

    private static void check(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new IllegalStateException("Expected " + expected + " but got " + actual);
        }
    }

    public static class Greetings {
        private int loads;

        @CacheResult(cacheName = CACHE)
        public String find(String name) {
            return "Hello, " + name + " (" + ++loads + ")";
        }

        @CachePut(cacheName = CACHE)
        public void refresh(String name, @CacheValue String greeting) {
        }

        @CacheRemove(cacheName = CACHE)
        public void evict(String name) {
        }
    }

    public static final class NativeConfiguration implements GuiceNativeConfiguration {
        @Override
        public void configure(GuiceNativeRegistration registration) {
            registration.intercept(Greetings.class, method -> method.isAnnotationPresent(CacheResult.class)
                    || method.isAnnotationPresent(CachePut.class) || method.isAnnotationPresent(CacheRemove.class));
        }
    }
}
