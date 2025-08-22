package com.example.quizmaster;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

public class QuizHome extends AppCompatActivity {

    // UI Elements
    private TextView tvTimer, tvQuestion, tvOptionA, tvOptionB, tvOptionC, tvOptionD;
    private MaterialCardView cardOptionA, cardOptionB, cardOptionC, cardOptionD;
    private Button btnNext, btnFinish;

    // Quiz data
    private List<Question> questionList;
    private int currentQuestionIndex = 0;
    private int score = 0;
    private int selectedAnswer = -1;

    // Timer
    private CountDownTimer countDownTimer;
    private static final long QUESTION_TIME_MILLIS = 30000;
    private long timeLeftInMillis = QUESTION_TIME_MILLIS;

    // Firebase reference
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_home);

        // Firebase
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // UI Initialization
        tvTimer = findViewById(R.id.tvTimer);
        tvQuestion = findViewById(R.id.tvQuestion);
        tvOptionA = findViewById(R.id.tvOptionA);
        tvOptionB = findViewById(R.id.tvOptionB);
        tvOptionC = findViewById(R.id.tvOptionC);
        tvOptionD = findViewById(R.id.tvOptionD);

        cardOptionA = findViewById(R.id.cardOptionA);
        cardOptionB = findViewById(R.id.cardOptionB);
        cardOptionC = findViewById(R.id.cardOptionC);
        cardOptionD = findViewById(R.id.cardOptionD);

        btnNext = findViewById(R.id.btnNext);
        btnFinish = findViewById(R.id.btnFinish);

        loadQuestions();
        showQuestion();

        // Click Listeners
        cardOptionA.setOnClickListener(v -> selectAnswer(0));
        cardOptionB.setOnClickListener(v -> selectAnswer(1));
        cardOptionC.setOnClickListener(v -> selectAnswer(2));
        cardOptionD.setOnClickListener(v -> selectAnswer(3));

        btnNext.setOnClickListener(v -> {
            if (countDownTimer != null) countDownTimer.cancel();
            checkAnswer();

            // Delay 1 second before moving to next question
            btnNext.setEnabled(false);
            new Handler().postDelayed(() -> {
                currentQuestionIndex++;
                if (currentQuestionIndex < questionList.size()) {
                    resetTimer();
                    showQuestion();
                    btnNext.setEnabled(true);
                } else {
                    finishQuiz();
                }
            }, 1000);
        });

        btnFinish.setOnClickListener(v -> {
            if (countDownTimer != null) countDownTimer.cancel();
            checkAnswer();
            finishQuiz();
        });
    }

    private void selectAnswer(int index) {
        clearOptionSelection();
        selectedAnswer = index;

        switch (index) {
            case 0: cardOptionA.setCardBackgroundColor(Color.parseColor("#90CAF9")); break;
            case 1: cardOptionB.setCardBackgroundColor(Color.parseColor("#90CAF9")); break;
            case 2: cardOptionC.setCardBackgroundColor(Color.parseColor("#90CAF9")); break;
            case 3: cardOptionD.setCardBackgroundColor(Color.parseColor("#90CAF9")); break;
        }
    }

    private void clearOptionSelection() {
        cardOptionA.setCardBackgroundColor(Color.parseColor("#E0E0E0"));
        cardOptionB.setCardBackgroundColor(Color.parseColor("#E0E0E0"));
        cardOptionC.setCardBackgroundColor(Color.parseColor("#E0E0E0"));
        cardOptionD.setCardBackgroundColor(Color.parseColor("#E0E0E0"));
    }

    private void showQuestion() {
        clearOptionSelection();
        selectedAnswer = -1;

        Question q = questionList.get(currentQuestionIndex);
        tvQuestion.setText(q.getQuestion());
        tvOptionA.setText(q.getOptionA());
        tvOptionB.setText(q.getOptionB());
        tvOptionC.setText(q.getOptionC());
        tvOptionD.setText(q.getOptionD());

        startTimer();
    }

    private void startTimer() {
        timeLeftInMillis = QUESTION_TIME_MILLIS;
        updateTimerText();
        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateTimerText();
            }

            public void onFinish() {
                Toast.makeText(QuizHome.this, "Time's up!", Toast.LENGTH_SHORT).show();
                checkAnswer();

                // Delay 1 second before moving to next question
                new Handler().postDelayed(() -> {
                    currentQuestionIndex++;
                    if (currentQuestionIndex < questionList.size()) {
                        resetTimer();
                        showQuestion();
                    } else {
                        finishQuiz();
                    }
                }, 1000);
            }
        }.start();
    }

    private void updateTimerText() {
        int seconds = (int) (timeLeftInMillis / 1000);
        tvTimer.setText("Time: " + seconds);
    }

    private void resetTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        timeLeftInMillis = QUESTION_TIME_MILLIS;
    }

    private void checkAnswer() {
        Question q = questionList.get(currentQuestionIndex);
        if (selectedAnswer == q.getCorrectAnswerIndex()) {
            score++;
            highlightSelectedCard(selectedAnswer, "#A5D6A7"); // Green for correct
        } else {
            highlightSelectedCard(selectedAnswer, "#EF9A9A"); // Red for wrong
            highlightSelectedCard(q.getCorrectAnswerIndex(), "#A5D6A7"); // Green for correct answer
        }
    }

    private void highlightSelectedCard(int index, String colorHex) {
        switch (index) {
            case 0: cardOptionA.setCardBackgroundColor(Color.parseColor(colorHex)); break;
            case 1: cardOptionB.setCardBackgroundColor(Color.parseColor(colorHex)); break;
            case 2: cardOptionC.setCardBackgroundColor(Color.parseColor(colorHex)); break;
            case 3: cardOptionD.setCardBackgroundColor(Color.parseColor(colorHex)); break;
        }
    }

    private void finishQuiz() {
        Toast.makeText(this, "Quiz finished! Your score: " + score + "/" + questionList.size(), Toast.LENGTH_LONG).show();

        // Save score to Firebase
        String userId = "user123"; // Replace with actual Firebase Auth user ID
        mDatabase.child("scores").child(userId).setValue(score)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Score saved to Firebase", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Error saving score", Toast.LENGTH_SHORT).show();
                    }
                });

        finish(); // End activity
    }

    private void loadQuestions() {
        questionList = new ArrayList<>();
        questionList.add(new Question("What is the capital of France?", "Berlin", "London", "Paris", "Madrid", 2));
        questionList.add(new Question("Which planet is known as the Red Planet?", "Earth", "Mars", "Jupiter", "Saturn", 1));
        questionList.add(new Question("Who wrote 'Romeo and Juliet'?", "Mark Twain", "William Shakespeare", "Charles Dickens", "Jane Austen", 1));
    }

    private static class Question {
        private final String question, optionA, optionB, optionC, optionD;
        private final int correctAnswerIndex;

        public Question(String question, String a, String b, String c, String d, int correct) {
            this.question = question;
            this.optionA = a;
            this.optionB = b;
            this.optionC = c;
            this.optionD = d;
            this.correctAnswerIndex = correct;
        }

        public String getQuestion() { return question; }
        public String getOptionA() { return optionA; }
        public String getOptionB() { return optionB; }
        public String getOptionC() { return optionC; }
        public String getOptionD() { return optionD; }
        public int getCorrectAnswerIndex() { return correctAnswerIndex; }
    }
}
