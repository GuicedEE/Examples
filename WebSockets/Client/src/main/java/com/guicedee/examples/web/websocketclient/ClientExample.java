package com.guicedee.examples.web.websocketclient;

import io.vertx.core.Vertx;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class ClientExample {
    public static void main(String[] args) throws Exception {
        int port = args.length == 0 ? 8081 : Integer.parseInt(args[0]);
        Vertx vertx = Vertx.vertx();
        try {
            var socket = vertx.createWebSocketClient()
                    .connect(port, "127.0.0.1", "/echo")
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
            var reply = new CompletableFuture<String>();
            socket.textMessageHandler(reply::complete);
            socket.exceptionHandler(reply::completeExceptionally);
            socket.writeTextMessage("Hello WebSocket")
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
            String message = reply.get(10, TimeUnit.SECONDS);
            if (!"Hello WebSocket".equals(message)) {
                throw new IllegalStateException("Unexpected echo: " + message);
            }
            System.out.println(message);
            socket.close().toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
        } finally {
            vertx.close().toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
        }
    }
}
