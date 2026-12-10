package com.example.androidchallenge.data;

import com.example.androidchallenge.grpc.GreeterGrpc;
import com.example.androidchallenge.grpc.HelloReply;
import com.example.androidchallenge.grpc.HelloRequest;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/**
 * gRPC-backed implementation of {@link GreeterRepository}.
 */
public class GrpcGreeterRepository implements GreeterRepository {

    private static final long DEADLINE_SECONDS = 5L;

    private final ManagedChannel channel;
    private final GreeterGrpc.GreeterBlockingStub stub;
    private final ExecutorService executor;

    /**
     * Creates a repository talking to the Greeter server at host:port. Plaintext, because the
     * provided server does not use TLS.
     */
    public static GrpcGreeterRepository create(String host, int port) {
        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        return new GrpcGreeterRepository(channel);
    }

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
            HelloReply reply;
            try {
                HelloRequest request = HelloRequest.newBuilder()
                        .setName(sanitizedName)
                        .build();
                reply = stub
                        .withDeadlineAfter(DEADLINE_SECONDS, TimeUnit.SECONDS)
                        .sayHello(request);
            } catch (StatusRuntimeException e) {
                callback.onError(toGreeterError(e.getStatus().getCode()));
                return;
            } catch (RuntimeException e) {
                callback.onError(GreeterError.UNKNOWN);
                return;
            }
            // Outside the try, so a failure in the callback is not reported as a call failure.
            callback.onSuccess(reply.getMessage());
        });
    }

    static GreeterError toGreeterError(Status.Code code) {
        return switch (code) {
            case UNAVAILABLE -> GreeterError.UNREACHABLE;
            case DEADLINE_EXCEEDED -> GreeterError.TIMEOUT;
            default -> GreeterError.SERVER;
        };
    }

    @Override
    public void shutdown() {
        executor.shutdownNow();
        if (channel != null && !channel.isShutdown()) {
            channel.shutdownNow();
        }
    }
}
