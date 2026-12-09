package com.example.androidchallenge.data;

import com.example.androidchallenge.grpc.GreeterGrpc;
import com.example.androidchallenge.grpc.HelloReply;
import com.example.androidchallenge.grpc.HelloRequest;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;

/**
 * gRPC-backed implementation of {@link GreeterRepository}.
 */
public class GrpcGreeterRepository implements GreeterRepository {

    private static final long DEADLINE_SECONDS = 5L;

    private final ManagedChannel channel;
    private final GreeterGrpc.GreeterBlockingStub stub;
    private final ExecutorService executor;

    public GrpcGreeterRepository(ManagedChannel channel) {
        this(channel, Executors.newSingleThreadExecutor());
    }

    public GrpcGreeterRepository(ManagedChannel channel, ExecutorService executor) {
        this.channel = channel;
        this.stub = GreeterGrpc.newBlockingStub(channel);
        this.executor = executor;
    }

    @Override
    public void sayHello(String name, Callback callback) {
        String sanitizedName = name == null ? "" : name.trim();
        executor.execute(() -> {
            try {
                HelloRequest request = HelloRequest.newBuilder()
                        .setName(sanitizedName)
                        .build();
                HelloReply reply = stub
                        .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                        .sayHello(request);
                callback.onSuccess(reply.getMessage());
            } catch (Throwable t) {
                callback.onError(t);
            }
        });
    }

    @Override
    public void shutdown() {
        executor.shutdownNow();
        if (channel != null && !channel.isShutdown()) {
            channel.shutdownNow();
        }
    }
}
