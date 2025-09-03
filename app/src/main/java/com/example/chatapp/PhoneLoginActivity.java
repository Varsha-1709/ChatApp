package com.example.chatapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public class PhoneLoginActivity extends AppCompatActivity {

    private Spinner countryCodeSpinner;
    private EditText phoneInput;
    private Button sendOtpButton;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private final String[] countryCodes = {"+1 (US)", "+44 (UK)", "+91 (IN)", "+61 (AU)"};
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{6,15}$");

    private String fullPhoneNumber;  // Store full phone number here for passing between activities

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_phone_login);

        countryCodeSpinner = findViewById(R.id.countryCodeSpinner);
        phoneInput = findViewById(R.id.phoneEditText);
        sendOtpButton = findViewById(R.id.sendOtpButton);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, countryCodes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        countryCodeSpinner.setAdapter(adapter);

        sendOtpButton.setOnClickListener(v -> {
            String selectedCode = (String) countryCodeSpinner.getSelectedItem();
            String countryCode = selectedCode.split(" ")[0];  // e.g. "+91"
            String rawPhone = phoneInput.getText().toString().replaceAll("[^\\d]", "");

            if (!PHONE_PATTERN.matcher(rawPhone).matches()) {
                Toast.makeText(this, "Enter a valid phone number without spaces or symbols", Toast.LENGTH_SHORT).show();
                return;
            }

            fullPhoneNumber = countryCode + rawPhone;

            // Check Firestore if username exists for this phone number
            db.collection("users").document(fullPhoneNumber).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // User exists, get username and go directly to UsernameActivity
                        String username = documentSnapshot.getString("username");
                        Intent intent = new Intent(PhoneLoginActivity.this, UsernameActivity.class);
                        intent.putExtra("phoneNumber", fullPhoneNumber);
                        intent.putExtra("username", username);
                        startActivity(intent);
                        finish();
                    } else {
                        // New user, start OTP verification
                        startPhoneNumberVerification(fullPhoneNumber);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error checking user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
        });
    }

    private void startPhoneNumberVerification(String phoneNumber) {
        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(phoneNumber)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(callbacks)
                .build();

        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private final PhoneAuthProvider.OnVerificationStateChangedCallbacks callbacks =
            new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                @Override
                public void onVerificationCompleted(PhoneAuthCredential credential) {
                    signInWithCredential(credential);
                }

                @Override
                public void onVerificationFailed(FirebaseException e) {
                    Toast.makeText(PhoneLoginActivity.this,
                            "Verification failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                }

                @Override
                public void onCodeSent(String verificationId,
                                       PhoneAuthProvider.ForceResendingToken token) {
                    Intent intent = new Intent(PhoneLoginActivity.this, OtpVerifyActivity.class);
                    intent.putExtra("verificationId", verificationId);
                    intent.putExtra("phoneNumber", fullPhoneNumber);  // pass full number here!
                    startActivity(intent);
                }
            };

    private void signInWithCredential(PhoneAuthCredential credential) {
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        goToUsernameEntry();
                    } else {
                        Toast.makeText(this, "Login failed: " +
                                (task.getException() != null ? task.getException().getMessage() : "Unknown error"),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void goToUsernameEntry() {
        Intent intent = new Intent(this, UsernameActivity.class);
        intent.putExtra("phoneNumber", fullPhoneNumber);
        startActivity(intent);
        finish();
    }
}
