package com.example.securefolder;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.chrisbanes.photoview.PhotoView;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.Key;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.spec.SecretKeySpec;

public class FullScreenImageActivity extends AppCompatActivity {

    private static final String KEY_FILE_NAME = "secret.key";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );
        setContentView(R.layout.activity_full_screen_image);

        PhotoView photoView = findViewById(R.id.photoView);
        String imagePath = getIntent().getStringExtra("imagePath");

        if (imagePath != null) {
            try {
                File encryptedFile = new File(imagePath);
                Bitmap bitmap = decryptImageToBitmap(encryptedFile);
                photoView.setImageBitmap(bitmap);
            } catch (Exception e) {
                Toast.makeText(this, "Failed to decrypt image", Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        }
    }

    private Bitmap decryptImageToBitmap(File encryptedFile) throws Exception {
        Key secretKey = loadSecretKey();
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);

        try (InputStream cis = new CipherInputStream(new FileInputStream(encryptedFile), cipher)) {
            return BitmapFactory.decodeStream(cis);
        }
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
