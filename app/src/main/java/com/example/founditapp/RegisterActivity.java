package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class RegisterActivity extends AppCompatActivity {
    private static final int MIN_PASSWORD_LENGTH = 8;

    EditText fullNameEditText;
    EditText emailEditText;
    EditText passwordEditText;
    EditText confirmPasswordEditText;
    Button createAccBtn;
    Button goBackBtn;

    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomPadding = Math.max(systemBars.bottom, imeInsets.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        fullNameEditText = findViewById(R.id.FullNameText);
        emailEditText = findViewById(R.id.EmailText);
        passwordEditText = findViewById(R.id.PasswordText);
        confirmPasswordEditText = findViewById(R.id.ConPasswordText);
        createAccBtn = findViewById(R.id.createAcc);
        goBackBtn = findViewById(R.id.backbtn);

        createAccBtn.setOnClickListener(v -> {
            String fullName = fullNameEditText.getText().toString().trim();
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();
            String confirmPassword = confirmPasswordEditText.getText().toString().trim();

            if (fullName.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(this, "Пополни ги сите полиња.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailEditText.setError("Внеси валидна е-пошта.");
                emailEditText.requestFocus();
                Toast.makeText(this, "Внеси валидна е-пошта.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.length() < MIN_PASSWORD_LENGTH) {
                passwordEditText.setError("Лозинката мора да има најмалку 8 карактери.");
                passwordEditText.requestFocus();
                Toast.makeText(this, "Лозинката мора да има најмалку 8 карактери.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.equals(confirmPassword)) {
                confirmPasswordEditText.setError("Лозинките не се совпаѓаат.");
                confirmPasswordEditText.requestFocus();
                Toast.makeText(this, "Лозинките не се совпаѓаат.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.isEmailExists(email)) {
                emailEditText.setError("Веќе постои корисник со оваа е-пошта.");
                emailEditText.requestFocus();
                Toast.makeText(this, "Веќе постои корисник со оваа е-пошта.", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean created = dbHelper.registerUser(fullName, email, password);
            if (!created) {
                Toast.makeText(this, "Грешка при регистрација.", Toast.LENGTH_SHORT).show();
                return;
            }

            sessionManager.saveUserSession(email, fullName);

            Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
            intent.putExtra("user_name", fullName);
            intent.putExtra("user_email", email);
            startActivity(intent);
            finish();
        });

        goBackBtn.setOnClickListener(v -> finish());
    }
}