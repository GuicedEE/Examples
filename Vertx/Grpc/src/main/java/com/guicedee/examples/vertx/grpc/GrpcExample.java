package com.guicedee.examples.vertx.grpc;

import com.guicedee.client.Environment;
import com.guicedee.client.IGuiceContext;
import com.guicedee.guicedinjection.GuiceApplication;
import com.guicedee.vertx.grpc.IGrpcServiceProvider;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.net.SocketAddress;
import io.vertx.grpc.client.GrpcClient;
import io.vertx.grpc.common.GrpcMessageDecoder;
import io.vertx.grpc.common.GrpcMessageEncoder;
import io.vertx.grpc.common.ServiceMethod;
import io.vertx.grpc.common.ServiceName;
import io.vertx.grpc.server.GrpcServer;

import java.util.concurrent.TimeUnit;

public final class GrpcExample implements IGrpcServiceProvider {
    private static final ServiceName SERVICE = ServiceName.create("examples", "Greeter");
    private static final String METHOD = "SayHello";

    @Override
    public void registerServices(GrpcServer server) {
        server.callHandler(
                ServiceMethod.server(SERVICE, METHOD, GrpcMessageEncoder.IDENTITY, GrpcMessageDecoder.IDENTITY),
                request -> request.handler(name -> request.response().end(Buffer.buffer("Hello, " + name + "!"))));
    }

    public static void main(String[] args) throws Exception {
        GuiceApplication.run(GrpcExample.class);
        try {
            int port = Integer.parseInt(Environment.getSystemPropertyOrEnvironment("GRPC_EXAMPLE_PORT", "50051"));
            String host = Environment.getSystemPropertyOrEnvironment("GRPC_EXAMPLE_HOST", "127.0.0.1");
            var address = SocketAddress.inetSocketAddress(port, host);
            var method =
                    ServiceMethod.client(SERVICE, METHOD, GrpcMessageEncoder.IDENTITY, GrpcMessageDecoder.IDENTITY);
            var reply = IGuiceContext.get(GrpcClient.class)
                    .request(address, method)
                    .compose(request -> request.end(Buffer.buffer("World"))
                            .compose(ignored -> request.response())
                            .compose(response -> response.last()))
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get(10, TimeUnit.SECONDS);
            if (!"Hello, World!".equals(reply.toString())) {
                throw new IllegalStateException("Unexpected gRPC greeting");
            }
            System.out.println(reply);
        } finally {
            IGuiceContext.instance().destroy();
        }
    }
}
