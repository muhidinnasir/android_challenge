package com.example.androidchallenge.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.androidchallenge.data.GreeterRepository;
import com.example.androidchallenge.data.GrpcGreeterRepository;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

/**
 * Factory for creating {@link MainViewModel} with a gRPC-backed repository.
 */
public class MainViewModelFactory implements ViewModelProvider.Factory {

    private static final String SERVER_HOST = "10.0.2.2";
    private static final int SERVER_PORT = 50051;

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(MainViewModel.class)) {
            ManagedChannel channel = ManagedChannelBuilder
                    .forAddress(SERVER_HOST, SERVER_PORT)
                    .usePlaintext()
                    .build();
            GreeterRepository repository = new GrpcGreeterRepository(channel);
            return (T) new MainViewModel(repository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
