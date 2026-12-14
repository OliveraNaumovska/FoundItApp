package com.example.founditapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class OpenActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager sessionManager = new SessionManager(this);
        if (sessionManager.isLoggedIn()) {
            Intent mainIntent = new Intent(OpenActivity.this, MainActivity.class);
            mainIntent.putExtra("user_email", sessionManager.getUserEmail());
            mainIntent.putExtra("user_name", sessionManager.getUserName());
            startActivity(mainIntent);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_open);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Button btnLogin = findViewById(R.id.btnLoginOpen);
        Button btnRegister = findViewById(R.id.btnRegisterOpen);

        if (btnLogin != null) {
            btnLogin.setOnClickListener(v ->
                    startActivity(new Intent(OpenActivity.this, LoginActivity.class))
            );
        }
        if (btnRegister != null) {
            btnRegister.setOnClickListener(v ->
                    startActivity(new Intent(OpenActivity.this, RegisterActivity.class))
            );
        }
    }
}