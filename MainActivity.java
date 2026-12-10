
package com.example.fingerpaint;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nex3z.fingerpaintview.FingerPaintView;

import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private static final int WIDTH = 28;
    private static final int HEIGHT = 28;

    FingerPaintView fpv;
    RadioGroup colorGroup;

    Button clearButton;
    Button predictButton;

    TextView predictionText;
    TextView confidenceText;

    Paint p;

    mnistClass classifier;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fpv = findViewById(R.id.fpv);
        colorGroup = findViewById(R.id.colorGroup);

        clearButton = findViewById(R.id.clearButton);
        predictButton = findViewById(R.id.predictButton);

        predictionText = findViewById(R.id.predictionText);
        confidenceText = findViewById(R.id.confidenceText);

        p = new Paint();

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setAntiAlias(true);
        p.setColor(Color.RED);
        p.setStrokeWidth(28);

        fpv.setPen(p);

        try {

            classifier = new mnistClass(this);

        } catch (IOException e) {

            Log.e(TAG, "Error loading model", e);

            predictButton.setEnabled(false);

            Toast.makeText(
                    this,
                    "Unable to load model",
                    Toast.LENGTH_LONG
            ).show();
        }

        colorGroup.setOnCheckedChangeListener(
                (group, checkedId) -> {

                    Paint newPen = new Paint(p);

                    if (checkedId == R.id.redRadio) {

                        newPen.setColor(Color.RED);
                        newPen.setStrokeWidth(28);

                    } else if (checkedId == R.id.blueRadio) {

                        newPen.setColor(Color.BLUE);
                        newPen.setStrokeWidth(36);

                    } else if (checkedId == R.id.greenRadio) {

                        newPen.setColor(Color.GREEN);
                        newPen.setStrokeWidth(48);
                    }

                    p = newPen;
                    fpv.setPen(p);
                }
        );

        clearButton.setOnClickListener(view -> {

            fpv.clear();

            predictionText.setText("Prediction:");
            confidenceText.setText("Confidence:");
        });

        predictButton.setOnClickListener(view -> {

            if (classifier == null) {
                return;
            }

            if (fpv.getEmpty()) {

                Toast.makeText(
                        this,
                        "Draw a digit first",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            doInference();
        });
    }

    private void doInference() {

        Bitmap bitmap = fpv.exportToBitmap(WIDTH, HEIGHT);

        float[] results = classifier.predict(bitmap);

        int digit = classifier.argmax(results);

        float confidence = results[digit] * 100;

        predictionText.setText("Prediction: " + digit);

        confidenceText.setText(
                "Confidence: " + confidence + "%");

        Log.d(TAG, "Prediction: " + digit);
        Log.d(TAG, "Confidence: " + confidence);
    }

    @Override
    protected void onDestroy() {

        if (classifier != null) {
            classifier.close();
        }

        super.onDestroy();
    }
}
