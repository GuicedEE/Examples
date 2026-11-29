package com.guicedee.examples.vertx.redis;

import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import io.vertx.redis.client.RedisAPI;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class RedisExample {
    public static void main(String[] args) throws Exception {
        GuiceApplication.run(RedisExample.class);
        try {
            RedisAPI redis = IGuiceContext.get(RedisAPI.class);
            String key = "guicedee:example:" + UUID.randomUUID();
            String greeting = "Hello from Guiced Redis!";
            var reply = redis.set(List.of(key, greeting, "EX", "60"))
                    .compose(ignored -> redis.get(key))
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
            if (reply == null || !greeting.equals(reply.toString())) {
                throw new IllegalStateException("Redis did not return the stored greeting");
            }
            System.out.println(reply);
        } finally {
            IGuiceContext.instance().destroy();
        }
    }
}
