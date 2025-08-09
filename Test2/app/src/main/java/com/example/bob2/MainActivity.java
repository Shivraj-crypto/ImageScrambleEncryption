package com.example.bob2;

import static android.os.Build.VERSION_CODES.R;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
public class MainActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;
    private Bitmap originalBitmap;
    private Bitmap scrambledBitmap;
    private int[] shuffledIndices;
    private ImageView imageView;
    private EditText seedInput;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imageView = findViewById(R.id.imageView);
        seedInput = findViewById(R.id.seedInput);
        Button selectButton = findViewById(R.id.selectButton);
        Button scrambleButton = findViewById(R.id.scrambleButton);
        Button unscrambleButton = findViewById(R.id.unscrambleButton);

        selectButton.setOnClickListener(view -> selectImage());
        scrambleButton.setOnClickListener(view -> scrambleImage());
        unscrambleButton.setOnClickListener(view -> unscrambleImage());
    }

    private void selectImage() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            try {
                originalBitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                imageView.setImageBitmap(originalBitmap);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void scrambleImage() {
        if (originalBitmap == null) return;
        int seed = Integer.parseInt(seedInput.getText().toString());
        int width = originalBitmap.getWidth();
        int height = originalBitmap.getHeight();
        int[] pixels = new int[width * height];
        originalBitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        shuffledIndices = new int[pixels.length];
        for (int i = 0; i < shuffledIndices.length; i++) {
            shuffledIndices[i] = i;
        }

        Random random = new Random(seed);
        for (int i = shuffledIndices.length - 1; i > 0; i--) {
            int index = random.nextInt(i + 1);
            int temp = shuffledIndices[i];
            shuffledIndices[i] = shuffledIndices[index];
            shuffledIndices[index] = temp;
        }

        int[] scrambledPixels = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            scrambledPixels[i] = pixels[shuffledIndices[i]];
        }

        scrambledBitmap = Bitmap.createBitmap(width, height, originalBitmap.getConfig());
        scrambledBitmap.setPixels(scrambledPixels, 0, width, 0, 0, width, height);
        imageView.setImageBitmap(scrambledBitmap);
    }

    private void unscrambleImage() {
        if (scrambledBitmap == null || shuffledIndices == null) return;
        int width = scrambledBitmap.getWidth();
        int height = scrambledBitmap.getHeight();
        int[] scrambledPixels = new int[width * height];
        scrambledBitmap.getPixels(scrambledPixels, 0, width, 0, 0, width, height);

        int[] originalPixels = new int[scrambledPixels.length];
        for (int i = 0; i < shuffledIndices.length; i++) {
            originalPixels[shuffledIndices[i]] = scrambledPixels[i];
        }

        Bitmap restoredBitmap = Bitmap.createBitmap(width, height, scrambledBitmap.getConfig());
        restoredBitmap.setPixels(originalPixels, 0, width, 0, 0, width, height);
        imageView.setImageBitmap(restoredBitmap);
    }
}
