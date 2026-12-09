package com.example.androidchallenge.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Immutable UI state for the greeting screen.
 */
public final class GreetingUiState {

    public enum Status {
        IDLE,
        LOADING,
        SUCCESS,
        ERROR
    }

    private final Status status;
    @Nullable
    private final String greeting;
    @Nullable
    private final String errorMessage;

    private GreetingUiState(@NonNull Status status, @Nullable String greeting, @Nullable String errorMessage) {
        this.status = status;
        this.greeting = greeting;
        this.errorMessage = errorMessage;
    }

    public static GreetingUiState idle() {
        return new GreetingUiState(Status.IDLE, null, null);
    }

    public static GreetingUiState loading() {
        return new GreetingUiState(Status.LOADING, null, null);
    }

    public static GreetingUiState success(@NonNull String greeting) {
        return new GreetingUiState(Status.SUCCESS, greeting, null);
    }

    public static GreetingUiState error(@NonNull String errorMessage) {
        return new GreetingUiState(Status.ERROR, null, errorMessage);
    }

    @NonNull
    public Status getStatus() {
        return status;
    }

    @Nullable
    public String getGreeting() {
        return greeting;
    }

    @Nullable
    public String getErrorMessage() {
        return errorMessage;
    }
}
