package com.example.quizmaster;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;

public class SignupActivity extends AppCompatActivity {

    EditText editUsername, editEmail, editPassword, editConfirmPassword;
    Button btnSignup;
    TextView textLogin;
    FirebaseAuth mAuth;
    ProgressDialog progressDialog;
    ImageView btnShowHidePassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initialize views
        editUsername = findViewById(R.id.editUsername);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        editConfirmPassword = findViewById(R.id.editConfirmPassword);
        btnSignup = findViewById(R.id.btnSignup);
        textLogin = findViewById(R.id.textLogin);
        btnShowHidePassword = findViewById(R.id.btnShowHidePassword);
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Signing up...");
        progressDialog.setCancelable(false);

        mAuth = FirebaseAuth.getInstance();

        // Show/Hide password functionality
        btnShowHidePassword.setOnClickListener(v -> {
            if (editPassword.getTransformationMethod().equals(PasswordTransformationMethod.getInstance())) {
                // Show password
                editPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                btnShowHidePassword.setImageResource(R.drawable.ic_eye_open);  // Use your "eye open" icon here
            } else {
                // Hide password
                editPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                btnShowHidePassword.setImageResource(R.drawable.ic_eye_closed);  // Use your "eye closed" icon here
            }
        });

        btnSignup.setOnClickListener(v -> {
            String username = editUsername.getText().toString().trim();
            String email = editEmail.getText().toString().trim();
            String password = editPassword.getText().toString().trim();
            String confirmPassword = editConfirmPassword.getText().toString().trim();

            // Validate input
            if (TextUtils.isEmpty(username) || TextUtils.isEmpty(email) ||
                    TextUtils.isEmpty(password) || TextUtils.isEmpty(confirmPassword)) {
                Toast.makeText(SignupActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(SignupActivity.this, "Enter a valid email address", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.equals(confirmPassword)) {
                Toast.makeText(SignupActivity.this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.length() < 6) {
                Toast.makeText(SignupActivity.this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.matches(".*[A-Z].*") || !password.matches(".*[0-9].*")) {
                Toast.makeText(SignupActivity.this, "Password must contain at least one uppercase letter and one number", Toast.LENGTH_SHORT).show();
                return;
            }

            // Show progress
            progressDialog.show();
            btnSignup.setEnabled(false);

            // Create user
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        btnSignup.setEnabled(true);
                        progressDialog.dismiss();

                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                        .setDisplayName(username)
                                        .build();

                                user.updateProfile(profileUpdates)
                                        .addOnCompleteListener(profileTask -> {
                                            if (profileTask.isSuccessful()) {
                                                // Sign out after successful signup and profile update
                                                Toast.makeText(SignupActivity.this, "Sign up successful! Please login to continue.", Toast.LENGTH_SHORT).show();
                                                FirebaseAuth.getInstance().signOut();
                                                startActivity(new Intent(SignupActivity.this, LoginActivity.class));
                                                finish();
                                            } else {
                                                Toast.makeText(SignupActivity.this, "Failed to update profile", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                            }
                        } else {
                            Toast.makeText(SignupActivity.this, "Sign up failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        });

        textLogin.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        });
    }
}
