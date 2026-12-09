package com.example.androidchallenge;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.androidchallenge.data.GreeterError;
import com.example.androidchallenge.databinding.ActivityMainBinding;
import com.example.androidchallenge.ui.GreetingUiState;
import com.example.androidchallenge.ui.MainViewModel;
import com.example.androidchallenge.ui.MainViewModelFactory;
import com.google.android.material.color.MaterialColors;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private MainViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // targetSdk 35 forces edge-to-edge; this also picks status bar icon colors that
        // stay readable in light and dark themes.
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();

        viewModel = new ViewModelProvider(this, new MainViewModelFactory())
                .get(MainViewModel.class);

        binding.sayHelloButton.setOnClickListener(v -> submitGreeting());
        binding.retryButton.setOnClickListener(v -> viewModel.retry());
        binding.nameEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitGreeting();
                return true;
            }
            return false;
        });

        viewModel.getUiState().observe(this, this::renderState);
    }

    // Keeps content clear of the status bar, navigation bar, cutouts and keyboard,
    // on top of the layout's own padding.
    private void applyWindowInsets() {
        View root = binding.getRoot();
        int start = root.getPaddingStart();
        int top = root.getPaddingTop();
        int end = root.getPaddingEnd();
        int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPaddingRelative(start + insets.left, top + insets.top,
                    end + insets.right, bottom + insets.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void submitGreeting() {
        hideKeyboard();
        CharSequence text = binding.nameEditText.getText();
        viewModel.fetchGreeting(text != null ? text.toString() : "");
    }

    // Otherwise the keyboard stays open and covers the result card.
    private void hideKeyboard() {
        binding.nameEditText.clearFocus();
        WindowCompat.getInsetsController(getWindow(), binding.getRoot())
                .hide(WindowInsetsCompat.Type.ime());
    }

    private void renderState(GreetingUiState state) {
        boolean isLoading = state.getStatus() == GreetingUiState.Status.LOADING;
        binding.sayHelloButton.setEnabled(!isLoading);
        binding.progressIndicator.setVisibility(isLoading ? View.VISIBLE : View.GONE);

        switch (state.getStatus()) {
            case IDLE -> {
                binding.resultTextView.setText(R.string.idle_prompt);
                binding.resultTextView.setTextColor(
                        MaterialColors.getColor(binding.resultTextView, com.google.android.material.R.attr.colorOnSurfaceVariant));
                binding.retryButton.setVisibility(View.GONE);
            }
            case LOADING -> {
                binding.retryButton.setVisibility(View.GONE);
            }
            case SUCCESS -> {
                binding.resultTextView.setText(state.getGreeting());
                binding.resultTextView.setTextColor(
                        MaterialColors.getColor(binding.resultTextView, com.google.android.material.R.attr.colorOnSurface));
                binding.retryButton.setVisibility(View.GONE);
            }
            case ERROR -> {
                binding.resultTextView.setText(messageFor(state.getError()));
                binding.resultTextView.setTextColor(
                        MaterialColors.getColor(binding.resultTextView, androidx.appcompat.R.attr.colorError));
                binding.retryButton.setVisibility(View.VISIBLE);
            }
        }
    }

    // Resolved at render time, so the message follows the current locale.
    @StringRes
    private static int messageFor(GreeterError error) {
        return switch (error) {
            case UNREACHABLE -> R.string.error_unreachable;
            case TIMEOUT -> R.string.error_timeout;
            case SERVER -> R.string.error_server;
            case UNKNOWN -> R.string.error_unknown;
        };
    }
}
