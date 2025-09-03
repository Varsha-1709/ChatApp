package com.example.chatapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.*;

public class OtpVerifyActivity extends AppCompatActivity {

    private static final String TAG = "OtpVerifyActivity";

    private EditText otpInput;
    private Button verifyButton;
    private String verificationId;
    private String phoneNumber;  // Receive full phone number here
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verify);

        otpInput = findViewById(R.id.otpEditText);
        verifyButton = findViewById(R.id.verifyOtpButton);
        mAuth = FirebaseAuth.getInstance();

        verificationId = getIntent().getStringExtra("verificationId");
        phoneNumber = getIntent().getStringExtra("phoneNumber"); // full number passed from PhoneLoginActivity

        if (verificationId == null) {
            Toast.makeText(this, "Verification ID missing!", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Verification ID is null");
            return;
        }

        verifyButton.setOnClickListener(v -> {
            String otp = otpInput.getText().toString().trim();
            if (otp.isEmpty()) {
                Toast.makeText(this, "Please enter the OTP", Toast.LENGTH_SHORT).show();
                return;
            }

            Toast.makeText(this, "Verifying OTP...", Toast.LENGTH_SHORT).show();
            Log.i(TAG, "Attempting OTP verification");

            PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, otp);
            mAuth.signInWithCredential(credential)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "OTP Verified! Signing in...", Toast.LENGTH_SHORT).show();
                        Log.i(TAG, "OTP verification successful");
                        goToUsernameEntry();
                    } else {
                        String errorMsg = (task.getException() != null) ? task.getException().getMessage() : "Unknown error";
                        Toast.makeText(this, "Invalid OTP: " + errorMsg, Toast.LENGTH_LONG).show();
                        Log.e(TAG, "OTP verification failed: " + errorMsg);
                    }
                });
        });
    }

    private void goToUsernameEntry() {
        Intent intent = new Intent(this, UsernameActivity.class);
        intent.putExtra("phoneNumber", phoneNumber);  // pass full phone number here again
        startActivity(intent);
        finish();
    }
}
