package com.example.androidchallenge.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.androidchallenge.grpc.GreeterGrpc;
import com.example.androidchallenge.grpc.HelloReply;
import com.example.androidchallenge.grpc.HelloRequest;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import io.grpc.testing.GrpcCleanupRule;

/**
 * Runs real gRPC calls against a fake Greeter server held in memory, so the repository's
 * request building and error mapping are tested without a network.
 */
public class GrpcGreeterRepositoryTest {

    @Rule
    public final GrpcCleanupRule grpcCleanup = new GrpcCleanupRule();

    private final FakeGreeterService service = new FakeGreeterService();
    private ManagedChannel channel;
    private GrpcGreeterRepository repository;

    @Before
    public void setUp() throws Exception {
        String serverName = InProcessServerBuilder.generateName();
        grpcCleanup.register(InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(service)
                .build()
                .start());
        channel = grpcCleanup.register(InProcessChannelBuilder.forName(serverName)
                .directExecutor()
                .build());
        repository = new GrpcGreeterRepository(channel);
    }

    @Test
    public void sayHello_returnsServerMessage() throws Exception {
        service.reply = "Hello, Abebe!";

        RecordingCallback callback = new RecordingCallback();
        repository.sayHello("Abebe", callback);
        callback.await();

        assertEquals("Hello, Abebe!", callback.message);
        assertNull(callback.error);
    }

    @Test
    public void sayHello_sendsTrimmedName() throws Exception {
        RecordingCallback callback = new RecordingCallback();
        repository.sayHello("  Abebe  ", callback);
        callback.await();

        assertEquals("Abebe", service.lastRequest.getName());
    }

    @Test
    public void sayHello_whenServerUnavailable_reportsUnreachable() throws Exception {
        service.failWith = Status.UNAVAILABLE;

        RecordingCallback callback = new RecordingCallback();
        repository.sayHello("Abebe", callback);
        callback.await();

        assertEquals(GreeterError.UNREACHABLE, callback.error);
        assertNull(callback.message);
    }

    @Test
    public void sayHello_whenServerFails_reportsServerError() throws Exception {
        service.failWith = Status.INTERNAL;

        RecordingCallback callback = new RecordingCallback();
        repository.sayHello("Abebe", callback);
        callback.await();

        assertEquals(GreeterError.SERVER, callback.error);
    }

    @Test
    public void toGreeterError_mapsEveryStatusCode() {
        for (Status.Code code : Status.Code.values()) {
            GreeterError expected = switch (code) {
                case UNAVAILABLE -> GreeterError.UNREACHABLE;
                case DEADLINE_EXCEEDED -> GreeterError.TIMEOUT;
                default -> GreeterError.SERVER;
            };
            assertEquals("for " + code, expected, GrpcGreeterRepository.toGreeterError(code));
        }
    }

    @Test
    public void shutdown_closesChannel() {
        repository.shutdown();

        assertTrue(channel.isShutdown());
    }

    /** Greeter that answers with {@link #reply}, or fails with {@link #failWith} when set. */
    private static final class FakeGreeterService extends GreeterGrpc.GreeterImplBase {
        volatile String reply = "Hello!";
        volatile Status failWith;
        volatile HelloRequest lastRequest;

        @Override
        public void sayHello(HelloRequest request, StreamObserver<HelloReply> responseObserver) {
            lastRequest = request;
            if (failWith != null) {
                responseObserver.onError(failWith.asRuntimeException());
                return;
            }
            responseObserver.onNext(HelloReply.newBuilder().setMessage(reply).build());
            responseObserver.onCompleted();
        }
    }

    /** Captures the single callback the repository makes from its background thread. */
    private static final class RecordingCallback implements GreeterRepository.Callback {
        private final CountDownLatch done = new CountDownLatch(1);
        volatile String message;
        volatile GreeterError error;

        @Override
        public void onSuccess(String message) {
            this.message = message;
            done.countDown();
        }

        @Override
        public void onError(GreeterError error) {
            this.error = error;
            done.countDown();
        }

        void await() throws InterruptedException {
            assertTrue("repository never called back", done.await(5, TimeUnit.SECONDS));
        }
    }
}
