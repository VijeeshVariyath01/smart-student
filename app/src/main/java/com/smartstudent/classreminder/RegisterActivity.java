package com.smartstudent.classreminder;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Registration screen allowing new Student or Admin accounts to be created.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etBatch;
    private TextInputLayout tilBatch;
    private RadioGroup rgRole;

    private AppDatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        dbHelper = new AppDatabaseHelper(this);
        sessionManager = new SessionManager(this);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etBatch = findViewById(R.id.etBatch);
        tilBatch = findViewById(R.id.tilBatch);
        rgRole = findViewById(R.id.rgRole);

        rgRole.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isAdmin = checkedId == R.id.rbAdmin;
            tilBatch.setVisibility(isAdmin ? View.GONE : View.VISIBLE);
        });

        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        MaterialButton btnBackToLogin = findViewById(R.id.btnBackToLogin);

        btnRegister.setOnClickListener(v -> attemptRegister());
        btnBackToLogin.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        boolean isAdmin = rgRole.getCheckedRadioButtonId() == R.id.rbAdmin;
        String role = isAdmin ? SessionManager.ROLE_ADMIN : SessionManager.ROLE_STUDENT;
        String batch = isAdmin ? "ALL" : (etBatch.getText() == null ? "MCA-A" : etBatch.getText().toString().trim());
        if (TextUtils.isEmpty(batch)) {
            batch = "MCA-A";
        }

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || password.length() < 4) {
            Toast.makeText(this, "Enter name, valid email, and password (4+ chars)", Toast.LENGTH_SHORT).show();
            return;
        }

        long id = dbHelper.registerUser(name, email, password, role, batch);
        if (id == -1) {
            Toast.makeText(this, "An account with this email already exists", Toast.LENGTH_SHORT).show();
            return;
        }

        sessionManager.saveSession(id, name, email.toLowerCase(), role, batch);
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
