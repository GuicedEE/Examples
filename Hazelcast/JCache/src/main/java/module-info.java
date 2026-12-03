module com.guicedee.examples.hazelcast.jcache {
    requires com.guicedee.guicedinjection;
    requires com.guicedee.guicedhazelcast;
    requires com.guicedee.nativeimage;
    requires cache.api;

    exports com.guicedee.examples.hazelcast.jcache;
    opens com.guicedee.examples.hazelcast.jcache to com.google.guice;

    provides com.guicedee.nativeimage.GuiceNativeConfiguration with
            com.guicedee.examples.hazelcast.jcache.HazelcastJCacheExample.NativeConfiguration;
}
