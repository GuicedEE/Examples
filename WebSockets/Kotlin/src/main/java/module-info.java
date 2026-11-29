module com.guicedee.examples.kotlin.websockets {
    requires transitive com.guicedee.examples.kotlin.support;
    requires transitive com.guicedee.vertx.sockets;

    exports com.guicedee.examples.kotlin.websockets;

    opens com.guicedee.examples.kotlin.websockets to
            com.google.guice,
            com.guicedee.rest,
            com.guicedee.vertx,
            tools.jackson.databind,
            tools.jackson.module.kotlin,
            kotlin.reflect,
            com.guicedee.vertx.sockets;

    provides com.guicedee.client.services.lifecycle.IGuicePostStartup with
            com.guicedee.examples.kotlin.websockets.WebSocketsLifecycle;
    provides com.guicedee.client.services.lifecycle.IGuicePreDestroy with
            com.guicedee.examples.kotlin.websockets.WebSocketsLifecycle;
    provides com.guicedee.client.services.websocket.IWebSocketMessageReceiver with
            com.guicedee.examples.kotlin.websockets.EchoReceiver;
}
