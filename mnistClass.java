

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
    //replacing numbers with constants
    private static final int WIDTH = 28;
private static final int HEIGHT = 28;
private static final int DIGIT_SIZE = 20;
private static final int NUM_CLASSES = 10;
private static final int THRESHOLD = 30;
private static final int FLOAT_SIZE = 4;

private final Interpreter interpreter;

// errors with mnist files reading and loading
    public mnistClass(Context context) throws IOException {
        interpreter = new Interpreter(
                loadModel(context));
    }
//closes file resources in case of exception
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
//switched getpixel so that its not individually calling for each pixel
        int imageWidth = bitmap.getWidth();
        int imageHeight = bitmap.getHeight();

        int[] pixels = new int[imageWidth * imageHeight];
        bitmap.getPixels(
            pixels,0,
            imageWidth,0,0,
            imageWidth,
            imageHeight);
        //basic for loop
        int left = imageWidth;
        int right = -1;
        int top = imageHeight;
        int bottom = -1;
        for (int y = 0; y < imageHeight; y++) {
            for(int x = 0; x < imageWidth; x++) {
                int pixel = pixels[ y * imageWidth +x];
                //find the boundarys of white space so I can crop the images so the classifier works properly
                if(intensity(pixel) > THRESHOLD) {
                    left = Math.min(left,x);
                    right = Math.max(right,x);
                    top = Math.min(top,y);
                    bottom = Math.max(bottom,y);
                
                }
            }
        }
//stops from cropping empty image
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
        //using the constants for the scale calculation
        float scale = (float) DIGIT_SIZE / Math.max(
        cropped.getWidth(),
        cropped.getHeight()
        );
// stop the bitmath width and height from being 0 after resizing 
        int width = Math.max(1,
                Math.round(cropped.getWidth() * scale));

        int height = Math.max(1,
                Math.round(cropped.getHeight() * scale));

        Bitmap resized = Bitmap.createScaledBitmap(
                cropped, width, height, true);
        //using constants so the code will run app kept breaking T-T
        Bitmap result = Bitmap.createBitmap(
        WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);

        Canvas canvas = new Canvas(result);

        canvas.drawColor(Color.WHITE);
        //you guessed it constants
        canvas.drawBitmap(
                resized,
                (WIDTH - width) / 2.0f,
                (HEIGHT - height) / 2.0f,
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
        ByteBuffer input = ByteBuffer.allocateDirect( WIDTH * HEIGHT * FLOAT_SIZE);

        input.order(ByteOrder.nativeOrder());

        for (int pixel : pixels) {
            input.putFloat(intensity(pixel) / 255.0f);
        }

        input.rewind();

        float[][] output = new float[1][10];

        interpreter.run(input, output);

        return output[0];
    }
//return the input of the best matched integer
    public int argmax(float[] results) {

        int max = 0;

        for (int i = 1; i < results.length; i++) {
            if (results[i] > results[max]) {
                max = i;
            }
        }

        return max;
    }
//releases the tensorflow resources
    public void close() {
        interpreter.close();
    }
}
