package com.example.androidchallenge.ui;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.androidchallenge.data.GreeterError;
import com.example.androidchallenge.data.GreeterRepository;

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
            public void onError(GreeterError error) {
                uiState.postValue(GreetingUiState.error(error));
            }
        });
    }

    public void retry() {
        fetchGreeting(lastRequestedName);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.shutdown();
    }
}
