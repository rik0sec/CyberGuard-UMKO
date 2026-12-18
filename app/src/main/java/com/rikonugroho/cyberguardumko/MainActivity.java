package com.rikonugroho.cyberguardumko;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.rikonugroho.cyberguardumko.network.ApiClient;
import com.rikonugroho.cyberguardumko.network.ApiConfig;
import com.rikonugroho.cyberguardumko.util.SessionManager;
import com.rikonugroho.cyberguardumko.util.WindowInsetsHelper;

import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private EditText etIdentifier;
    private EditText etPassword;
    private ImageButton btnTogglePassword;
    private TextView tvError;
    private MaterialButton btnLogin;

    private SessionManager session;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);

        // Sudah login dan token belum kedaluwarsa: langsung ke dashboard.
        if (session.isLoggedIn()) {
            openDashboard();
            return;
        }

        setContentView(R.layout.activity_main);
        WindowInsetsHelper.applySystemBars(findViewById(R.id.loginRoot), true, true);

        etIdentifier = findViewById(R.id.etIdentifier);
        etPassword = findViewById(R.id.etPassword);
        btnTogglePassword = findViewById(R.id.btnTogglePassword);
        tvError = findViewById(R.id.tvError);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvRegister = findViewById(R.id.tvRegister);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        // Input password mengganti font ke monospace; samakan dengan kolom lain.
        etPassword.setTypeface(etIdentifier.getTypeface());

        btnTogglePassword.setOnClickListener(v -> togglePassword());
        btnLogin.setOnClickListener(v -> attemptLogin());
        tvRegister.setOnClickListener(v ->
                startActivity(new android.content.Intent(this, RegisterActivity.class)));
        tvForgotPassword.setOnClickListener(v -> openRecovery());

        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    private void togglePassword() {
        passwordVisible = !passwordVisible;

        etPassword.setTransformationMethod(passwordVisible
                ? HideReturnsTransformationMethod.getInstance()
                : PasswordTransformationMethod.getInstance());
        etPassword.setSelection(etPassword.getText().length());

        btnTogglePassword.setImageResource(passwordVisible
                ? R.drawable.ic_visibility_off
                : R.drawable.ic_visibility);
        btnTogglePassword.setContentDescription(getString(passwordVisible
                ? R.string.login_hide_password
                : R.string.login_show_password));
    }

    private void attemptLogin() {
        hideError();

        String identifier = etIdentifier.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (identifier.isEmpty()) {
            etIdentifier.setError(getString(R.string.login_error_identifier_empty));
            etIdentifier.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.login_error_password_empty));
            etPassword.requestFocus();
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("identifier", identifier);
            body.put("password", password);
        } catch (JSONException e) {
            showError(getString(R.string.login_error_generic));
            return;
        }

        setLoading(true);

        ApiClient.post(ApiConfig.LOGIN_URL, null, body, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject response) {
                if (isFinishing() || isDestroyed()) return;

                String token = response.optString("token", "");
                if (token.isEmpty()) {
                    setLoading(false);
                    showError(getString(R.string.login_error_generic));
                    return;
                }

                session.save(token,
                        response.optJSONObject("user"),
                        response.optString("expires_at", ""));
                openDashboard();
            }

            @Override
            public void onError(int statusCode, String message) {
                if (isFinishing() || isDestroyed()) return;

                setLoading(false);

                if (statusCode == ApiClient.ERROR_NETWORK) {
                    showError(getString(R.string.login_error_network));
                } else if (statusCode == 429) {
                    showError(getString(R.string.login_error_throttled));
                } else {
                    showError(message != null
                            ? message
                            : getString(R.string.login_error_generic));
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading
                ? R.string.login_button_loading
                : R.string.login_button);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvError.setVisibility(View.GONE);
    }

    private void openRecovery() {
        Intent intent = new Intent(this, RecoveryActivity.class);
        String identifier = etIdentifier.getText().toString().trim();
        if (android.util.Patterns.EMAIL_ADDRESS.matcher(identifier).matches()) {
            intent.putExtra("email", identifier);
        }
        startActivity(intent);
    }

    private void openDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
