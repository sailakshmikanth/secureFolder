package com.example.securefolder;
import android.net.Uri;
import android.os.Bundle;
import android.widget.MediaController;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.Key;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.spec.SecretKeySpec;

public class VideoPlayerActivity extends AppCompatActivity {

    private static final String KEY_FILE_NAME = "secret.key";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        VideoView videoView = findViewById(R.id.videoView);
        String videoPath = getIntent().getStringExtra("videoPath");

        if (videoPath == null || videoPath.isEmpty()) {
            Toast.makeText(this, "No video found to play", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        File encryptedFile = new File(videoPath);
        if (!encryptedFile.exists()) {
            Toast.makeText(this, "Encrypted video not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        try {
            File decryptedTempFile = decryptFileToTemp(encryptedFile);
            Uri uri = Uri.fromFile(decryptedTempFile);

            videoView.setVideoURI(uri);
            videoView.setMediaController(new MediaController(this));
            videoView.requestFocus();
            videoView.setOnCompletionListener(mp -> decryptedTempFile.delete()); // Clean up
            videoView.start();

        } catch (Exception e) {
            Toast.makeText(this, "Error decrypting video", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
            finish();
        }
    }

    private File decryptFileToTemp(File encryptedFile) throws Exception {
        File tempFile = File.createTempFile("decrypted_", ".mp4", getCacheDir());
        tempFile.deleteOnExit();

        Key secretKey = loadSecretKey();
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);

        try (CipherInputStream cis = new CipherInputStream(new FileInputStream(encryptedFile), cipher);
             FileOutputStream fos = new FileOutputStream(tempFile)) {

            byte[] buffer = new byte[1024];
            int length;
            while ((length = cis.read(buffer)) != -1) {
                fos.write(buffer, 0, length);
            }
        }

        return tempFile;
    }

    private Key loadSecretKey() throws Exception {
        File keyFile = new File(getFilesDir(), KEY_FILE_NAME);
        byte[] keyBytes = new byte[16];
        try (FileInputStream fis = new FileInputStream(keyFile)) {
            fis.read(keyBytes);
        }
        return new SecretKeySpec(keyBytes, "AES");
    }
}
