

package com.example.fingerpaint;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

public class mnistClass {

    private Interpreter interpreter;

    public mnistClass(Context context) throws IOException {
        interpreter = new Interpreter(
                loadModel(context));
    }

    private MappedByteBuffer loadModel(Context context)
            throws IOException {

        try (AssetFileDescriptor fd =
                     context.getAssets().openFd("mnist_model.tflite");

             FileInputStream input =
                     new FileInputStream(fd.getFileDescriptor());

             FileChannel channel = input.getChannel()) {

            return channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    fd.getStartOffset(),
                    fd.getDeclaredLength()
            );
        }
    }

    private Bitmap prepareImage(Bitmap bitmap) {

        int left = bitmap.getWidth();
        int right = -1;
        int top = bitmap.getHeight();
        int bottom = -1;

        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {

                if (intensity(bitmap.getPixel(x, y)) > 30) {

                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }

        if (right < left || bottom < top) {
            throw new IllegalArgumentException("Draw a digit first");
        }

        Bitmap cropped = Bitmap.createBitmap(
                bitmap,
                left,
                top,
                right - left + 1,
                bottom - top + 1
        );

        float scale = 20.0f / Math.max(
                cropped.getWidth(),
                cropped.getHeight()
        );

        int width = Math.max(1,
                Math.round(cropped.getWidth() * scale));

        int height = Math.max(1,
                Math.round(cropped.getHeight() * scale));

        Bitmap resized = Bitmap.createScaledBitmap(
                cropped, width, height, true);

        Bitmap result = Bitmap.createBitmap(
                28, 28, Bitmap.Config.ARGB_8888);

        Canvas canvas = new Canvas(result);

        canvas.drawColor(Color.WHITE);

        canvas.drawBitmap(
                resized,
                (28 - width) / 2.0f,
                (28 - height) / 2.0f,
                new Paint(Paint.FILTER_BITMAP_FLAG)
        );

        return result;
    }

    private int intensity(int pixel) {

        int minimum = Math.min(
                Color.red(pixel),
                Math.min(Color.green(pixel), Color.blue(pixel))
        );

        return (255 - minimum) * Color.alpha(pixel) / 255;
    }

    public float[] predict(Bitmap bitmap) {

        bitmap = prepareImage(bitmap);

        int[] pixels = new int[28 * 28];

        bitmap.getPixels(pixels, 0, 28, 0, 0, 28, 28);

        ByteBuffer input = ByteBuffer.allocateDirect(28 * 28 * 4);

        input.order(ByteOrder.nativeOrder());

        for (int pixel : pixels) {
            input.putFloat(intensity(pixel) / 255.0f);
        }

        input.rewind();

        float[][] output = new float[1][10];

        interpreter.run(input, output);

        return output[0];
    }

    public int argmax(float[] results) {

        int max = 0;

        for (int i = 1; i < results.length; i++) {
            if (results[i] > results[max]) {
                max = i;
            }
        }

        return max;
    }

    public void close() {
        interpreter.close();
    }
}
