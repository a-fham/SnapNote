package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class    LoginActivity extends AppCompatActivity {

    private EditText usernameEditText;
    private EditText passwordEditText;
    private SharedPreferences sharedPreferences;
    private UserDatabase userDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sharedPreferences = getSharedPreferences("SnapNotePrefs", MODE_PRIVATE);
        userDatabase = UserDatabase.getInstance(this);

        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        Button loginButton = findViewById(R.id.loginButton);
        Button signupButton = findViewById(R.id.signupButton);

        
        if (sharedPreferences.getBoolean("isLoggedIn", false)) {
            sharedPreferences.edit()
                    .putLong("lastLoginTime", System.currentTimeMillis())
                    .putLong("lastActiveTime", System.currentTimeMillis())
                    .apply();
            startActivity(new Intent(LoginActivity.this, DashboardActivity.class));
            finish();
        }

        loginButton.setOnClickListener(v -> {
            String username = usernameEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Enter username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            User user = userDatabase.authenticateUser(username, password);
            if (user != null) {
                sharedPreferences.edit()
                        .putBoolean("isLoggedIn", true)
                        .putString("username", username)
                        .putLong("userId", user.getId())
                        .putLong("lastLoginTime", System.currentTimeMillis())
                        .apply();

                Intent intent = new Intent(LoginActivity.this, DashboardActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
            }
        });

        signupButton.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, SignupActivity.class);
            startActivity(intent);
        });
    }
}
