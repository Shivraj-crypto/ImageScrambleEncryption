package com.example.myapplication;

import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int UNSCRAMBLE_IMAGE_REQUEST = 2;
    private Bitmap scrambledBitmap;
    private Bitmap unscrambledBitmap;
    private ImageView imageView;
    private TextView keyTextView;
    private EditText securityCodeInput;
    private DatabaseReference databaseRef;
    private StorageReference storageRef;
    private String uniqueKey;
    private int[] shuffledIndices;

    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imageView = findViewById(R.id.imageView);
        keyTextView = findViewById(R.id.keyTextView);
        securityCodeInput = findViewById(R.id.securityCodeInput);
        Button scrambleButton = findViewById(R.id.scrambleButton);
        Button unscrambleButton = findViewById(R.id.unscrambleButton);
        Button downloadButton = findViewById(R.id.downloadButton);

        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        storageRef = FirebaseStorage.getInstance().getReference();
        databaseRef = FirebaseDatabase.getInstance().getReference("scrambleKeys");

        scrambleButton.setOnClickListener(view -> selectImageForScrambling());
        unscrambleButton.setOnClickListener(view -> selectImageForUnscrambling());
        downloadButton.setOnClickListener(view -> downloadOrShareImage());
    }

    private void selectImageForScrambling() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    private void selectImageForUnscrambling() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, UNSCRAMBLE_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) {
                executorService.execute(() -> {
                    try {
                        Bitmap originalBitmap = getResizedBitmap(imageUri);
                        if (requestCode == PICK_IMAGE_REQUEST) {
                            scrambledBitmap = scrambleImage(originalBitmap);
                            mainHandler.post(() -> {
                                imageView.setImageBitmap(scrambledBitmap);
                                storeScrambleKey();
                            });
                        } else if (requestCode == UNSCRAMBLE_IMAGE_REQUEST) {
                            scrambledBitmap = originalBitmap;
                            mainHandler.post(() -> {
                                imageView.setImageBitmap(scrambledBitmap);
                                fetchShuffledIndices();
                            });
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                        mainHandler.post(() -> Toast.makeText(MainActivity.this, "Error loading image", Toast.LENGTH_SHORT).show());
                    }
                });
            }
        }
    }

    private Bitmap getResizedBitmap(Uri imageUri) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        InputStream inputStream = getContentResolver().openInputStream(imageUri);
        BitmapFactory.decodeStream(inputStream, null, options);
        if (inputStream != null) inputStream.close();

        int targetWidth = 500;  // Resize width (Adjustable)
        int targetHeight = (int) ((double) options.outHeight / options.outWidth * targetWidth);

        options.inSampleSize = Math.max(1, Math.min(options.outWidth / targetWidth, options.outHeight / targetHeight));
        options.inJustDecodeBounds = false;

        inputStream = getContentResolver().openInputStream(imageUri);
        Bitmap resizedBitmap = BitmapFactory.decodeStream(inputStream, null, options);
        if (inputStream != null) inputStream.close();

        return resizedBitmap;
    }

    private Bitmap scrambleImage(Bitmap originalBitmap) {
        int width = originalBitmap.getWidth();
        int height = originalBitmap.getHeight();
        Bitmap scrambledBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

        int[] pixels = new int[width * height];
        originalBitmap.getPixels(pixels, 0, width, 0, 0, width, height);

        shuffledIndices = new int[pixels.length];
        for (int i = 0; i < shuffledIndices.length; i++) {
            shuffledIndices[i] = i;
        }

        Random random = new Random();
        for (int i = pixels.length - 1; i > 0; i--) {
            int index = random.nextInt(i + 1);
            int temp = pixels[i];
            pixels[i] = pixels[index];
            pixels[index] = temp;

            temp = shuffledIndices[i];
            shuffledIndices[i] = shuffledIndices[index];
            shuffledIndices[index] = temp;
        }

        scrambledBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
        return scrambledBitmap;
    }

    private void storeScrambleKey() {
        int scrambleKey = new Random().nextInt(9000) + 1000; // Generate 4-digit key (1000 - 9999)
        uniqueKey = String.valueOf(scrambleKey);

        // Convert the shuffledIndices array to a byte array
        byte[] shuffledIndicesBytes = convertShuffledIndicesToBytes(shuffledIndices);

        // Upload the byte array to Firebase Storage
        StorageReference fileRef = storageRef.child("shuffledIndices/" + uniqueKey + ".bin");
        fileRef.putBytes(shuffledIndicesBytes)
                .addOnSuccessListener(taskSnapshot -> {
                    // Get the download URL
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String downloadUrl = uri.toString();

                        // Save the download URL to Firebase Realtime Database
                        databaseRef.child(uniqueKey).setValue(downloadUrl)
                                .addOnSuccessListener(aVoid -> {
                                    keyTextView.setText("Key: " + uniqueKey);
                                    Toast.makeText(MainActivity.this, "Key saved: " + uniqueKey, Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Failed to save key: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    });
                })
                .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Failed to upload indices: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private byte[] convertShuffledIndicesToBytes(int[] shuffledIndices) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        for (int index : shuffledIndices) {
            outputStream.write((index >> 24) & 0xFF);
            outputStream.write((index >> 16) & 0xFF);
            outputStream.write((index >> 8) & 0xFF);
            outputStream.write(index & 0xFF);
        }
        return outputStream.toByteArray();
    }

    private void fetchShuffledIndices() {
        String securityCode = securityCodeInput.getText().toString();
        if (securityCode.isEmpty()) {
            Toast.makeText(this, "Please enter a 4-digit code", Toast.LENGTH_SHORT).show();
            return;
        }

        // Fetch the download URL from Firebase Realtime Database
        databaseRef.child(securityCode).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    String downloadUrl = dataSnapshot.getValue(String.class);

                    // Download the shuffled indices file from Firebase Storage
                    StorageReference fileRef = FirebaseStorage.getInstance().getReferenceFromUrl(downloadUrl);
                    fileRef.getBytes(Long.MAX_VALUE).addOnSuccessListener(bytes -> {
                        shuffledIndices = convertBytesToShuffledIndices(bytes);
                        unscrambleImage();
                    }).addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Failed to fetch indices: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                } else {
                    Toast.makeText(MainActivity.this, "Invalid security code", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(MainActivity.this, "Failed to fetch key: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private int[] convertBytesToShuffledIndices(byte[] bytes) {
        int[] shuffledIndices = new int[bytes.length / 4];
        for (int i = 0; i < shuffledIndices.length; i++) {
            shuffledIndices[i] = (bytes[4 * i] << 24) |
                    ((bytes[4 * i + 1] & 0xFF) << 16) |
                    ((bytes[4 * i + 2] & 0xFF) << 8) |
                    (bytes[4 * i + 3] & 0xFF);
        }
        return shuffledIndices;
    }

    private void unscrambleImage() {
        if (scrambledBitmap == null || shuffledIndices == null) {
            Toast.makeText(this, "No scrambled image or indices found", Toast.LENGTH_SHORT).show();
            return;
        }

        int width = scrambledBitmap.getWidth();
        int height = scrambledBitmap.getHeight();
        int[] scrambledPixels = new int[width * height];
        scrambledBitmap.getPixels(scrambledPixels, 0, width, 0, 0, width, height);

        int[] originalPixels = new int[scrambledPixels.length];
        for (int i = 0; i < shuffledIndices.length; i++) {
            originalPixels[shuffledIndices[i]] = scrambledPixels[i];
        }

        unscrambledBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        unscrambledBitmap.setPixels(originalPixels, 0, width, 0, 0, width, height);

        imageView.setImageBitmap(unscrambledBitmap);
        Toast.makeText(this, "Image unscrambled successfully", Toast.LENGTH_SHORT).show();
    }

    private void downloadOrShareImage() {
        Bitmap imageToSave;
        String imageType;

        if (unscrambledBitmap != null) {
            imageToSave = unscrambledBitmap;
            imageType = "unscrambled";
        } else if (scrambledBitmap != null) {
            imageToSave = scrambledBitmap;
            imageType = "scrambled";
        } else {
            Toast.makeText(this, "No image available to save", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String fileName = imageType + "_image_" + System.currentTimeMillis() + ".jpg";
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MyApp");

            Uri imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (imageUri == null) {
                throw new IOException("Failed to create MediaStore entry.");
            }

            try (OutputStream outputStream = getContentResolver().openOutputStream(imageUri)) {
                if (outputStream != null) {
                    imageToSave.compress(Bitmap.CompressFormat.JPEG, 100, outputStream);
                    Toast.makeText(this, imageType + " image saved successfully!", Toast.LENGTH_SHORT).show();

                    // Share the image
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("image/jpeg");
                    shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
                    startActivity(Intent.createChooser(shareIntent, "Share Image"));
                } else {
                    throw new IOException("Failed to open output stream.");
                }
            }
        } catch (IOException e) {
            Toast.makeText(this, "Error saving image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

}