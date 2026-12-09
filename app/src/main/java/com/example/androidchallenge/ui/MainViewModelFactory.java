package com.example.androidchallenge.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.androidchallenge.BuildConfig;
import com.example.androidchallenge.data.GreeterRepository;
import com.example.androidchallenge.data.GrpcGreeterRepository;

/**
 * Factory for creating {@link MainViewModel} with a gRPC-backed repository.
 */
public class MainViewModelFactory implements ViewModelProvider.Factory {

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(MainViewModel.class)) {
            GreeterRepository repository = GrpcGreeterRepository.create(
                    BuildConfig.GREETER_HOST, BuildConfig.GREETER_PORT);
            return (T) new MainViewModel(repository);
        }
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
