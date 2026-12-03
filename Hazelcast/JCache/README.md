# Hazelcast JCache example

The example starts one embedded Hazelcast member on loopback and uses its Guiced-managed
`CacheManager`. It checks that `@CacheResult` reuses a cached greeting, `@CachePut`
refreshes it, and `@CacheRemove` causes the next lookup to load the greeting again.
It prints `HAZELCAST_JCACHE_OK` after Guiced shuts down the member.

From the Examples root, build the linked launcher with
`mvn -B -pl Hazelcast/JCache/JLink -am package`. The application is
`com.guicedee.examples.hazelcast.jcache.HazelcastJCacheExample`; the jlink launcher
is named `example`.

Build the native executable with
`python3 tools/native-image/build.py Hazelcast/JCache`, then run
`Hazelcast/JCache/target/native-image/hazelcast-jcache-example`.
