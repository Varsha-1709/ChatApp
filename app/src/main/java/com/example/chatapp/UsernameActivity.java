package com.example.chatapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Collections;

public class UsernameActivity extends AppCompatActivity {

    private EditText usernameEditText;
    private Button saveButton;
    private FirebaseFirestore db;
    private String phoneNumber;
    private String existingUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_username);

        usernameEditText = findViewById(R.id.usernameEditText);
        saveButton = findViewById(R.id.saveButton);
        db = FirebaseFirestore.getInstance();

        Intent intent = getIntent();
        phoneNumber = intent.getStringExtra("phoneNumber");
        existingUsername = intent.getStringExtra("username");

        if (existingUsername != null && !existingUsername.isEmpty()) {
            usernameEditText.setText(existingUsername);
            saveButton.setText("Continue");
        }

        saveButton.setOnClickListener(v -> {
            String inputUsername = usernameEditText.getText().toString().trim();
            if (inputUsername.isEmpty()) {
                Toast.makeText(this, "Please enter a username", Toast.LENGTH_SHORT).show();
                return;
            }

            // Save or update username in Firestore using phoneNumber as document id
            db.collection("users").document(phoneNumber)
              .set(Collections.singletonMap("username", inputUsername))
              .addOnSuccessListener(aVoid -> {
                  Toast.makeText(this, "Welcome, " + inputUsername, Toast.LENGTH_SHORT).show();

                  goToUsersListActivity(inputUsername);
              })
              .addOnFailureListener(e -> {
                  Toast.makeText(this, "Failed to save username: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                  Log.e("UsernameActivity", "Error saving username", e);
              });
        });
    }

    private void goToUsersListActivity(String username) {
        Intent intent = new Intent(UsernameActivity.this, UserListActivity.class);
        intent.putExtra("USERNAME", username);
        startActivity(intent);
        finish();
    }
}
