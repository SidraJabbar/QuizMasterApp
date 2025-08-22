package com.example.quizmaster;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.*;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class FeedbackActivity extends AppCompatActivity {

    private EditText nameEditText, emailEditText, feedbackEditText, ageEditText, dateEditText, timeEditText;
    private RadioGroup genderRadioGroup;
    private RatingBar ratingBar;
    private CheckBox termsCheckbox;
    private Button submitButton, selectImageButton;
    private ImageView selectedImageView;
    private Uri selectedImageUri;

    private FirebaseFirestore db;
    private static final String TAG = "FeedbackActivity";
    private static final int IMAGE_PICK_CODE = 1000;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);

        db = FirebaseFirestore.getInstance();

        // Initialize UI
        nameEditText = findViewById(R.id.name_edit_text);
        emailEditText = findViewById(R.id.email_edit_text);
        feedbackEditText = findViewById(R.id.feedback_edit_text);
        ageEditText = findViewById(R.id.age_edit_text);
        dateEditText = findViewById(R.id.date_edit_text);
        timeEditText = findViewById(R.id.time_edit_text);
        genderRadioGroup = findViewById(R.id.gender_radio_group);
        ratingBar = findViewById(R.id.rating_bar);
        termsCheckbox = findViewById(R.id.terms_checkbox);
        submitButton = findViewById(R.id.submit_button);
        selectImageButton = findViewById(R.id.select_image_button);
        selectedImageView = findViewById(R.id.selected_image_view);

        dateEditText.setOnClickListener(v -> showDatePicker());
        timeEditText.setOnClickListener(v -> showTimePicker());

        selectImageButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, IMAGE_PICK_CODE);
        });

        submitButton.setOnClickListener(v -> confirmSubmission());
    }

    private void confirmSubmission() {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Submission")
                .setMessage("Are you sure you want to submit your feedback?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    Log.d(TAG, "Submit confirmed");
                    submitFeedback();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void showDatePicker() {
        final Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this,
                (view, year, month, day) -> {
                    String date = day + "/" + (month + 1) + "/" + year;
                    dateEditText.setText(date);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker() {
        final Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(this,
                (view, hourOfDay, minute) -> {
                    String time = String.format("%02d:%02d", hourOfDay, minute);
                    timeEditText.setText(time);
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true).show();
    }

    private void submitFeedback() {
        String name = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim().toLowerCase();
        String feedback = feedbackEditText.getText().toString().trim();
        String age = ageEditText.getText().toString().trim();
        String date = dateEditText.getText().toString().trim();
        String time = timeEditText.getText().toString().trim();
        float rating = ratingBar.getRating();

        int selectedGenderId = genderRadioGroup.getCheckedRadioButtonId();
        String gender = selectedGenderId != -1
                ? ((RadioButton) findViewById(selectedGenderId)).getText().toString()
                : "";

        boolean agreed = termsCheckbox.isChecked();

        if (name.isEmpty() || email.isEmpty() || feedback.isEmpty() || age.isEmpty()
                || date.isEmpty() || time.isEmpty() || gender.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isValidEmail(email)) {
            Toast.makeText(this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!agreed) {
            Toast.makeText(this, "You must agree to the Terms and Conditions", Toast.LENGTH_SHORT).show();
            return;
        }

        submitButton.setEnabled(false);

        Map<String, Object> feedbackData = new HashMap<>();
        feedbackData.put("name", name);
        feedbackData.put("email", email);
        feedbackData.put("feedback", feedback);
        feedbackData.put("age", age);
        feedbackData.put("date", date);
        feedbackData.put("time", time);
        feedbackData.put("rating", rating);
        feedbackData.put("gender", gender);

        if (selectedImageUri != null) {
            feedbackData.put("image_uri", selectedImageUri.toString()); // For now, just store local URI
        }

        db.collection("feedbacks")
                .add(feedbackData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Feedback submitted successfully", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Feedback added with ID: " + documentReference.getId());
                    clearFields();
                    finish(); // Optional
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error submitting feedback: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    Log.e(TAG, "Error adding feedback", e);
                    submitButton.setEnabled(true);
                });
    }

    private boolean isValidEmail(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private void clearFields() {
        nameEditText.setText("");
        emailEditText.setText("");
        feedbackEditText.setText("");
        ageEditText.setText("");
        dateEditText.setText("");
        timeEditText.setText("");
        ratingBar.setRating(0);
        genderRadioGroup.clearCheck();
        termsCheckbox.setChecked(false);
        selectedImageView.setVisibility(View.GONE);
        selectedImageUri = null;
        submitButton.setEnabled(true);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_PICK_CODE && resultCode == RESULT_OK && data != null) {
            selectedImageUri = data.getData();
            selectedImageView.setImageURI(selectedImageUri);
            selectedImageView.setVisibility(View.VISIBLE);
        }
    }
}
