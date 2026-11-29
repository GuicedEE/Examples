package com.guicedee.examples.vertx.grpc;

import com.guicedee.client.Environment;

import com.guicedee.vertx.grpc.GrpcConnectionInfo;
import com.guicedee.vertx.grpc.GrpcModule;

/**
 * Example gRPC module that starts a gRPC server on localhost.
 * <p>
 * Configuration is driven by environment variables:
 * <ul>
 *   <li>GRPC_EXAMPLE_HOST — gRPC server host (default: 127.0.0.1)</li>
 *   <li>GRPC_EXAMPLE_PORT — gRPC server port (default: 50051)</li>
 * </ul>
 * <p>
 * Register this module via {@code module-info.java}:
 * <pre>
 * provides IGuiceModule with ExampleGrpcModule;
 * </pre>
 */
public class ExampleGrpcModule extends GrpcModule<ExampleGrpcModule> {

    @Override
    protected GrpcConnectionInfo getGrpcConnectionInfo() {
        String host = Environment.getSystemPropertyOrEnvironment("GRPC_EXAMPLE_HOST", "127.0.0.1");
        int port = Integer.parseInt(Environment.getSystemPropertyOrEnvironment("GRPC_EXAMPLE_PORT", "50051"));

        return new GrpcConnectionInfo()
                .setName("example-grpc")
                .setHost(host)
                .setPort(port)
                .setGrpcWebEnabled(true)
                .setTranscodingEnabled(true)
                .setDefaultConnection(true);
    }
}

