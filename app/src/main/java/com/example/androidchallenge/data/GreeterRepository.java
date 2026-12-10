package com.example.androidchallenge.data;

/**
 * Contract for fetching greetings from the Greeter service.
 */
public interface GreeterRepository {

    interface Callback {
        void onSuccess(String message);

        void onError(GreeterError error);
    }

    /**
     * Calls Greeter.SayHello asynchronously with the given name.
     */
    void sayHello(String name, Callback callback);

    /**
     * Releases underlying network and threading resources.
     */
    void shutdown();
}
