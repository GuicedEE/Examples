package com.guicedee.examples.web.websocketserver;

import io.vertx.core.Vertx;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ServerExample {
    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 8081 : Integer.parseInt(args[0]);
        Vertx vertx = Vertx.vertx();
        var closing = new AtomicBoolean();
        Runnable close = () -> {
            if (closing.compareAndSet(false, true)) {
                vertx.close().toCompletionStage().toCompletableFuture().orTimeout(10, TimeUnit.SECONDS).join();
                System.out.println("Echo server stopped");
            }
        };
        Runtime.getRuntime().addShutdownHook(Thread.ofPlatform().unstarted(close));
        try {
            var server = vertx.createHttpServer()
                    .requestHandler(request -> {
                        if ("/echo".equals(request.path())) {
                            request.toWebSocket()
                                    .onSuccess(socket -> socket.textMessageHandler(socket::writeTextMessage));
                        } else {
                            request.response().setStatusCode(404).end();
                        }
                    })
                    .listen(port, "127.0.0.1")
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
            System.out.println("Echo server at ws://127.0.0.1:" + server.actualPort() + "/echo");
            new CountDownLatch(1).await();
        } finally {
            close.run();
        }
    }
}
