package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LoginActivity extends AppCompatActivity {
    EditText emailEditText;
    EditText passwordEditText;
    Button loginBtn;
    Button goBackBtn;

    private DatabaseHelper dbHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int pad = (int) (24 * getResources().getDisplayMetrics().density);
            v.setPadding(systemBars.left + pad, systemBars.top + pad, systemBars.right + pad, systemBars.bottom + pad);
            return insets;
        });

        dbHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        emailEditText = findViewById(R.id.EmailText);
        passwordEditText = findViewById(R.id.PasswordText);
        loginBtn = findViewById(R.id.loginbtn);
        goBackBtn = findViewById(R.id.backbtn);

        loginBtn.setOnClickListener(v -> {
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Пополни ги полињата за Е-пошта и лозинка.", Toast.LENGTH_SHORT).show();
                return;
            }

            DatabaseHelper.User user = dbHelper.loginUser(email, password);
            if (user == null) {
                Toast.makeText(this, "Погрешна е-пошта или лозинка (или немаш профил).", Toast.LENGTH_SHORT).show();
                return;
            }

            sessionManager.saveUserSession(user.email, user.fullName);

            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
            intent.putExtra("user_email", user.email);
            intent.putExtra("user_name", user.fullName);
            startActivity(intent);
            finish();
        });

        goBackBtn.setOnClickListener(v -> finish());
    }
}