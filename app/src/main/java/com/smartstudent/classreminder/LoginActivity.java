package com.smartstudent.classreminder;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Login screen for Admin and Student users.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private AppDatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (sessionManager.isLoggedIn()) {
            openDashboard();
            return;
        }

        setContentView(R.layout.activity_login);
        dbHelper = new AppDatabaseHelper(this);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);

        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnGoToRegister = findViewById(R.id.btnGoToRegister);
        MaterialButton btnDemoAdmin = findViewById(R.id.btnDemoAdmin);
        MaterialButton btnDemoStudent = findViewById(R.id.btnDemoStudent);

        btnLogin.setOnClickListener(v -> attemptLogin());
        btnGoToRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        btnDemoAdmin.setOnClickListener(v -> {
            etEmail.setText("admin@college.edu");
            etPassword.setText("admin123");
        });

        btnDemoStudent.setOnClickListener(v -> {
            etEmail.setText("student@college.edu");
            etPassword.setText("student123");
        });
    }

    private void attemptLogin() {
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        AppDatabaseHelper.UserRecord user = dbHelper.loginUser(email, password);
        if (user == null) {
            Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show();
            return;
        }

        sessionManager.saveSession(user.id, user.name, user.email, user.role, user.batch);
        openDashboard();
    }

    private void openDashboard() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
