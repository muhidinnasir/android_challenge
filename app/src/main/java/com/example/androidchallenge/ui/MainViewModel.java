package com.example.androidchallenge.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.androidchallenge.data.GreeterRepository;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;

/**
 * ViewModel managing greeting requests and UI state.
 */
public class MainViewModel extends ViewModel {

    private final GreeterRepository repository;
    private final MutableLiveData<GreetingUiState> uiState = new MutableLiveData<>(GreetingUiState.idle());
    private String lastRequestedName = "";

    public MainViewModel(@NonNull GreeterRepository repository) {
        this.repository = repository;
    }

    public LiveData<GreetingUiState> getUiState() {
        return uiState;
    }

    public void fetchGreeting(String name) {
        GreetingUiState current = uiState.getValue();
        if (current != null && current.getStatus() == GreetingUiState.Status.LOADING) {
            return;
        }

        lastRequestedName = name == null ? "" : name.trim();
        uiState.setValue(GreetingUiState.loading());

        repository.sayHello(lastRequestedName, new GreeterRepository.Callback() {
            @Override
            public void onSuccess(String message) {
                uiState.postValue(GreetingUiState.success(message));
            }

            @Override
            public void onError(Throwable error) {
                uiState.postValue(GreetingUiState.error(mapErrorMessage(error)));
            }
        });
    }

    public void retry() {
        fetchGreeting(lastRequestedName);
    }

    private String mapErrorMessage(Throwable error) {
        if (error instanceof StatusRuntimeException sre) {
            Status.Code code = sre.getStatus().getCode();
            return switch (code) {
                case UNAVAILABLE -> "Unable to reach the server. Please make sure it is running and try again.";
                case DEADLINE_EXCEEDED -> "The request timed out. Please try again.";
                case INVALID_ARGUMENT -> "Invalid name provided.";
                default -> "Server error (" + code.name() + "). Please try again.";
            };
        }
        return "An unexpected error occurred. Please try again.";
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.shutdown();
    }
}
