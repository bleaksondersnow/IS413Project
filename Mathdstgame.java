
package com.example.fingerpaint;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.nex3z.fingerpaintview.FingerPaintView;

import java.io.IOException;
import java.util.Random;

public class Mathdstgame extends AppCompatActivity {

     FingerPaintView fpv;
     mnistClass classifier;

    TextView scoreText;
    TextView questionText;
    TextView feedbackText;

    Button clearButton;
    Button predictButton;
    Button nextButton;
    Button resetButton;
     Button cifarButton;


    int score = 0;
    int correctAnswer;

    Random random = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mathguessgame);

        fpv = findViewById(R.id.fpv);

        scoreText = findViewById(R.id.scoreText);
        questionText = findViewById(R.id.questText);
        feedbackText = findViewById(R.id.missingNumText);

        clearButton = findViewById(R.id.clearButton);
        predictButton = findViewById(R.id.predictButton);
        nextButton = findViewById(R.id.nextQButton);
        resetButton = findViewById(R.id.resetButton);
        cifarButton = findViewById(R.id.cifarButton); 

        // Seting up the pen
        Paint paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(20);
        paint.setColor(Color.BLACK);
        paint.setAntiAlias(true);

        fpv.setPen(paint);

        // Loading the MINST
        try {
            classifier = new mnistClass(this);
        } catch (IOException e) {
            Toast.makeText(this,
                    "Could not load the MNIST model.",
                    Toast.LENGTH_LONG).show();
            predictButton.setEnabled(false);
        }

        clearButton.setOnClickListener(view -> {
            fpv.clear();
            feedbackText.setText("Draw your answer.");
        });

        predictButton.setOnClickListener(view -> checkDrawing());

        nextButton.setOnClickListener(view -> createQuestion());

        resetButton.setOnClickListener(view -> {
            score = 0;
            updateScore();
            createQuestion();
        });

        questionText.post(() -> {
            createQuestion();
        });
              cifarButton.setOnClickListener(view -> {

            Intent intent = new Intent(
                    Mathdstgame.this,
                    CifarActivity.class
            );

            startActivity(intent);
        });
    }
    

    // Generate a random question limited to additon and subtraction.
    private void createQuestion() {
         //clearing the question
          fpv.clear();
        boolean addition = random.nextBoolean();

        if (addition) {
            int target = random.nextInt(10);
            int first = random.nextInt(target + 1);

            correctAnswer = target - first;

            questionText.setText(
                    first + " + ? = " + target
            );

        } else {
            int first = random.nextInt(10);
            int target = random.nextInt(first + 1);

            correctAnswer = first - target;

            questionText.setText(
                    first + " - ? = " + target
            );
        }



        feedbackText.setText("Draw the missing number.");
        nextButton.setEnabled(false);
         // changing the predict button so that it doesnt get renabled if the model doesnt load
        predictButton.setEnabled(classifier != null);
    }

    // using the classifier to recgonize the number drawn by the player, most of this was imported from Gideon especially the error handling.
    private void checkDrawing() {

        if (classifier == null) {
            feedbackText.setText("Something went wrong");
            return;
        }

        try {
             //changes to work with the updated classifer 
            Bitmap bitmap = fpv.exportToBitmap();

            float[] results = classifier.predict(bitmap);

            int digit = classifier.argmax(results);

            checkAnswer(digit);

        } catch (IllegalArgumentException e) {
            feedbackText.setText("Please draw a number first.");
        }
    }

    // Check to see if the number is actually correct,
    private void checkAnswer(int digit) {

        if (digit == correctAnswer) {

            score++;
            updateScore();

            feedbackText.setText(
                    "Correct! Number was recognized as " + digit + "."
            );

            predictButton.setEnabled(false);
            nextButton.setEnabled(true);

        } else {

            feedbackText.setText(
                    "Wrong! Number was recognized as " + digit + ". Try again!"
            );
        }
    }

    // Updates the score on the activity screen
    private void updateScore() {
        scoreText.setText("Score: " + score);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (classifier != null) {
            classifier.close();
        }
    }
}

