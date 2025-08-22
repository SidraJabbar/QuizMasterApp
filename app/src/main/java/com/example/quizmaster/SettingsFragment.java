package com.example.quizmaster;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

import android.Manifest;
import android.content.pm.PackageManager;

public class SettingsFragment extends Fragment {

    private static final int IMAGE_REQUEST_CODE = 100;
    private EditText nameEditText;
    private ImageView profileImageView;
    private Button saveButton, deleteButton;
    private Uri imageUri;

    private FirebaseFirestore db;
    private StorageReference storageRef;
    private FirebaseUser currentUser;

    private OnProfileUpdatedListener listener;

    public interface OnProfileUpdatedListener {
        void onProfileUpdated(String name, Uri imageUri);
        void onProfileDeleted();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnProfileUpdatedListener) {
            listener = (OnProfileUpdatedListener) context;
        } else {
            throw new RuntimeException(context.toString()
                    + " must implement OnProfileUpdatedListener");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        nameEditText = view.findViewById(R.id.nameEditText);
        profileImageView = view.findViewById(R.id.profileImageView);
        saveButton = view.findViewById(R.id.saveButton);
        deleteButton = view.findViewById(R.id.deleteButton);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        db = FirebaseFirestore.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference("profile_images");

        // Check for permissions
        checkPermissions();

        profileImageView.setOnClickListener(v -> openImagePicker());
        saveButton.setOnClickListener(v -> saveProfile());
        deleteButton.setOnClickListener(v -> deleteProfile());

        loadUserProfile();

        return view;
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(),
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 1);
        }
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, IMAGE_REQUEST_CODE);
    }

    private void loadUserProfile() {
        if (currentUser == null) return;

        db.collection("users").document(currentUser.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        nameEditText.setText(document.getString("name"));
                        String imageUrl = document.getString("imageUrl");
                        if (imageUrl != null && getContext() != null) {
                            Glide.with(getContext()).load(imageUrl).into(profileImageView);
                        }
                    }
                });
    }

    private void saveProfile() {
        String name = nameEditText.getText().toString().trim();
        if (name.isEmpty()) {
            nameEditText.setError("Name is required");
            return;
        }

        ProgressDialog progressDialog = new ProgressDialog(getContext());
        progressDialog.setMessage("Saving...");
        progressDialog.show();

        if (currentUser == null) {
            progressDialog.dismiss();
            Toast.makeText(getContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        if (imageUri != null) {
            StorageReference fileRef = storageRef.child(currentUser.getUid() + ".jpg");
            fileRef.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        saveDataToFirestore(name, uri.toString(), progressDialog);
                    }))
                    .addOnFailureListener(e -> {
                        progressDialog.dismiss();
                        Toast.makeText(getContext(), "Failed to upload image", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // If no new image is selected, just save name (retain old image URL if needed)
            db.collection("users").document(currentUser.getUid()).get()
                    .addOnSuccessListener(document -> {
                        String existingImageUrl = document.getString("imageUrl");
                        saveDataToFirestore(name, existingImageUrl, progressDialog);
                    })
                    .addOnFailureListener(e -> {
                        progressDialog.dismiss();
                        Toast.makeText(getContext(), "Failed to load existing image URL", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void saveDataToFirestore(String name, @Nullable String imageUrl, ProgressDialog dialog) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("name", name);
        if (imageUrl != null) userMap.put("imageUrl", imageUrl);

        db.collection("users").document(currentUser.getUid()).set(userMap)
                .addOnSuccessListener(aVoid -> {
                    dialog.dismiss();
                    Toast.makeText(getContext(), "Profile saved", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onProfileUpdated(name, imageUrl != null ? Uri.parse(imageUrl) : null);
                    }
                })
                .addOnFailureListener(e -> {
                    dialog.dismiss();
                    Toast.makeText(getContext(), "Failed to save", Toast.LENGTH_SHORT).show();
                });
    }

    private void deleteProfile() {
        if (currentUser == null) return;

        db.collection("users").document(currentUser.getUid()).delete()
                .addOnSuccessListener(unused -> {
                    profileImageView.setImageResource(R.drawable.logo);
                    nameEditText.setText("");
                    Toast.makeText(getContext(), "Profile deleted", Toast.LENGTH_SHORT).show();
                    if (listener != null) {
                        listener.onProfileDeleted();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to delete profile", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_REQUEST_CODE && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.getData();
            profileImageView.setImageURI(imageUri);
        }
    }
}
