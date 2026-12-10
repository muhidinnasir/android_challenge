package com.example.androidchallenge.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.example.androidchallenge.data.GreeterError;
import com.example.androidchallenge.data.GreeterRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives {@link MainViewModel} through a fake repository whose calls complete only when a
 * test says so, which makes the LOADING state observable.
 */
public class MainViewModelTest {

    // Runs LiveData updates, including postValue, synchronously on the test thread.
    @Rule
    public final InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private FakeGreeterRepository repository;
    private MainViewModel viewModel;

    @Before
    public void setUp() {
        repository = new FakeGreeterRepository();
        viewModel = new MainViewModel(repository);
    }

    @Test
    public void startsIdle() {
        assertEquals(GreetingUiState.Status.IDLE, state().getStatus());
    }

    @Test
    public void fetchGreeting_showsLoadingThenGreeting() {
        viewModel.fetchGreeting("Abebe");
        assertEquals(GreetingUiState.Status.LOADING, state().getStatus());

        repository.succeed("Hello, Abebe!");

        assertEquals(GreetingUiState.Status.SUCCESS, state().getStatus());
        assertEquals("Hello, Abebe!", state().getGreeting());
        assertNull(state().getError());
    }

    @Test
    public void fetchGreeting_onFailure_showsErrorType() {
        viewModel.fetchGreeting("Abebe");

        repository.fail(GreeterError.TIMEOUT);

        assertEquals(GreetingUiState.Status.ERROR, state().getStatus());
        assertEquals(GreeterError.TIMEOUT, state().getError());
        assertNull(state().getGreeting());
    }

    @Test
    public void fetchGreeting_whileLoading_isIgnored() {
        viewModel.fetchGreeting("Abebe");
        viewModel.fetchGreeting("Abebe");

        assertEquals(1, repository.requestedNames.size());
    }

    @Test
    public void fetchGreeting_afterCompletion_sendsNewRequest() {
        viewModel.fetchGreeting("Abebe");
        repository.succeed("Hello, Abebe!");

        viewModel.fetchGreeting("Mereb");

        assertEquals(List.of("Abebe", "Mereb"), repository.requestedNames);
        assertEquals(GreetingUiState.Status.LOADING, state().getStatus());
    }

    @Test
    public void fetchGreeting_trimsName() {
        viewModel.fetchGreeting("  Abebe  ");

        assertEquals("Abebe", repository.lastRequestedName());
    }

    @Test
    public void fetchGreeting_withNullOrBlankName_sendsEmptyName() {
        viewModel.fetchGreeting(null);
        repository.succeed("Hello, World!");
        viewModel.fetchGreeting("   ");

        assertEquals(List.of("", ""), repository.requestedNames);
    }

    @Test
    public void retry_resendsLastName() {
        viewModel.fetchGreeting("  Abebe  ");
        repository.fail(GreeterError.UNREACHABLE);

        viewModel.retry();

        assertEquals(List.of("Abebe", "Abebe"), repository.requestedNames);
        assertEquals(GreetingUiState.Status.LOADING, state().getStatus());
    }

    @Test
    public void onCleared_shutsDownRepository() {
        assertFalse(repository.shutDown);

        viewModel.onCleared();

        assertTrue(repository.shutDown);
    }

    private GreetingUiState state() {
        return viewModel.getUiState().getValue();
    }

    /** Records requests and holds the pending callback until the test completes it. */
    private static final class FakeGreeterRepository implements GreeterRepository {
        final List<String> requestedNames = new ArrayList<>();
        private Callback pending;
        boolean shutDown;

        @Override
        public void sayHello(String name, Callback callback) {
            requestedNames.add(name);
            pending = callback;
        }

        @Override
        public void shutdown() {
            shutDown = true;
        }

        String lastRequestedName() {
            return requestedNames.get(requestedNames.size() - 1);
        }

        void succeed(String message) {
            pending.onSuccess(message);
        }

        void fail(GreeterError error) {
            pending.onError(error);
        }
    }
}
