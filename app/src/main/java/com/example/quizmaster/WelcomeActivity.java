package com.example.quizmaster;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class WelcomeActivity extends AppCompatActivity implements SettingsFragment.OnProfileUpdatedListener {

    private TextView usernameTextView;
    private Button startQuizButton, btnLogout;
    private FirebaseAuth mAuth;
    private DrawerLayout drawerLayout;
    private ActionBarDrawerToggle drawerToggle;
    private NavigationView navigationView;
    private Toolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            startActivity(new Intent(WelcomeActivity.this, LoginActivity.class));
            finish();
            return;
        }

        toolbar = findViewById(R.id.toolbar);
        usernameTextView = findViewById(R.id.tvUserGreeting);
        startQuizButton = findViewById(R.id.btnStartQuiz);
        btnLogout = findViewById(R.id.btnLogout);
        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);

        setSupportActionBar(toolbar);

        drawerToggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.navigation_drawer_open,
                R.string.navigation_drawer_close
        );
        drawerLayout.addDrawerListener(drawerToggle);
        drawerToggle.syncState();

        String name = user.getDisplayName();
        String email = user.getEmail();
        if (name != null && !name.isEmpty()) {
            usernameTextView.setText("Hello, " + name + "!");
        } else {
            usernameTextView.setText("Hello, " + email + "!");
        }

        navigationView.setNavigationItemSelectedListener(new NavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                drawerLayout.closeDrawers();
                int id = item.getItemId();

                // Toggle visibility
                toggleContentVisibility(false);

                if (id == R.id.nav_computer_science) {
                    Toast.makeText(WelcomeActivity.this, "Computer Science clicked", Toast.LENGTH_SHORT).show();
                } else if (id == R.id.nav_islamic) {
                    Toast.makeText(WelcomeActivity.this, "Islamic clicked", Toast.LENGTH_SHORT).show();
                } else if (id == R.id.nav_history) {
                    Toast.makeText(WelcomeActivity.this, "History clicked", Toast.LENGTH_SHORT).show();
                } else if (id == R.id.nav_movies) {
                    Toast.makeText(WelcomeActivity.this, "Movies clicked", Toast.LENGTH_SHORT).show();
                } else if (id == R.id.nav_feedback) {
                    startActivity(new Intent(WelcomeActivity.this, FeedbackActivity.class));
                } else if (id == R.id.nav_settings) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, new SettingsFragment())
                            .addToBackStack(null)
                            .commit();
                }

                return true;
            }
        });

        startQuizButton.setOnClickListener(v -> {
            if (mAuth.getCurrentUser() != null) {
                startActivity(new Intent(WelcomeActivity.this, QuizHome.class));
            } else {
                Toast.makeText(this, "Please login to start the quiz", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        });

        btnLogout.setOnClickListener(v -> showLogoutDialog());
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout Confirmation")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> performLogout())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void performLogout() {
        mAuth.signOut();
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(WelcomeActivity.this, LoginActivity.class));
        finish();
    }

    @Override
    public void onProfileUpdated(String name, Uri imageUri) {
        View headerView = navigationView.getHeaderView(0);
        TextView navHeaderTitle = headerView.findViewById(R.id.nav_header_title);
        navHeaderTitle.setText(name);

        ImageView profileImage = headerView.findViewById(R.id.profile_image);
        if (imageUri != null) {
            profileImage.setImageURI(imageUri);
        }
    }

    @Override
    public void onProfileDeleted() {
        View headerView = navigationView.getHeaderView(0);
        TextView navHeaderTitle = headerView.findViewById(R.id.nav_header_title);
        navHeaderTitle.setText("Welcome!");

        ImageView profileImage = headerView.findViewById(R.id.profile_image);
        profileImage.setImageResource(R.drawable.ic_profile);
    }

    @Override
    public void onBackPressed() {
        // Check if the fragment is on the back stack
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            // Pop the fragment and show the main content
            getSupportFragmentManager().popBackStack();
            toggleContentVisibility(true);
        } else {
            // If no fragment in the back stack, proceed with the default back behavior
            super.onBackPressed();
        }
    }

    // Helper method to toggle visibility
    private void toggleContentVisibility(boolean showContent) {
        findViewById(R.id.contentLayout).setVisibility(showContent ? View.VISIBLE : View.GONE);
        findViewById(R.id.fragment_container).setVisibility(showContent ? View.GONE : View.VISIBLE);
    }
}
