package com.example.securefolder;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.Cipher;
import javax.crypto.CipherOutputStream;
public class FolderActivity extends AppCompatActivity {
    private TextView tvFolderPath;
    private RecyclerView rvFiles;
    private FileListAdapter adapter;
    private String currentFolderPath;

    private static final int REQUEST_STORAGE_PERMISSION = 101;
    private static final int PICK_FILES_REQUEST_CODE = 102;

    private static final String KEY_ALIAS = "secure_key";
    private static final String KEY_FILE_NAME = "secret.key";

    // Generate or retrieve the AES key
    private SecretKey getOrCreateSecretKey() throws Exception {
        File keyFile = new File(getFilesDir(), KEY_FILE_NAME);

        if (keyFile.exists()) {
            // Load key from internal storage
            FileInputStream fis = new FileInputStream(keyFile);
            byte[] keyBytes = new byte[16]; // AES-128
            fis.read(keyBytes);
            fis.close();
            return new SecretKeySpec(keyBytes, "AES");
        } else {
            // Generate new AES key
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(128); // AES-128
            SecretKey secretKey = keyGen.generateKey();

            // Save key securely in internal storage
            FileOutputStream fos = new FileOutputStream(keyFile);
            fos.write(secretKey.getEncoded());
            fos.close();

            return secretKey;
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Prevent screenshots or screen recording
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        );

        setContentView(R.layout.activity_folder);


        tvFolderPath = findViewById(R.id.tvFolderPath);
        rvFiles = findViewById(R.id.rvFiles);

        adapter = new FileListAdapter(this);
        rvFiles.setAdapter(adapter);
        rvFiles.setLayoutManager(new GridLayoutManager(this, 3));

        // Set listener to refresh file list after deletion
        adapter.setOnFileDeletedListener(() -> refreshFileList());

        currentFolderPath = getIntent().getStringExtra("folderPath");
        tvFolderPath.setText("Folder: " + currentFolderPath);

        loadFiles();

        Button btnAddFiles = findViewById(R.id.btnAddFiles);
        Button btnHome = findViewById(R.id.home);
        btnAddFiles.setOnClickListener(v -> checkStoragePermission());
        btnHome.setOnClickListener(v -> {
            Intent it = new Intent(this, MainActivity.class);
            startActivity(it);
           finish();
        });
    }

    private void loadFiles() {
        File folder = new File(currentFolderPath);
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                adapter.setFiles(new ArrayList<>(Arrays.asList(files)));
            } else {
                adapter.setFiles(new ArrayList<>());
            }
        }
    }

    private void refreshFileList() {
        loadFiles();

        // Optional: If folder empty after deletion, you can redirect or show message here
        File folder = new File(currentFolderPath);
        if (!folder.exists() || folder.listFiles() == null || folder.listFiles().length == 0) {
            Toast.makeText(this, "Folder is empty", Toast.LENGTH_SHORT).show();

        }
    }

    private void checkStoragePermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_STORAGE_PERMISSION);
        } else {
            openFilePicker();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openFilePicker();
            } else {
                openFilePicker();
                //Toast.makeText(this, "Storage permission is required to select files", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");  // Allow all file types
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "Select files"), PICK_FILES_REQUEST_CODE);
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILES_REQUEST_CODE && resultCode == RESULT_OK) {
            if (data == null) return;

            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                for (int i = 0; i < count; i++) {
                    Uri fileUri = data.getClipData().getItemAt(i).getUri();
                    copyFileToFolder(fileUri);
                }
            } else if (data.getData() != null) {
                copyFileToFolder(data.getData());
            }

            refreshFileList();
        }
    }

    private void copyFileToFolder(Uri sourceUri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(sourceUri);
            if (inputStream == null) return;

            String filename = queryFileName(sourceUri);
            if (filename == null) filename = "file_" + System.currentTimeMillis();

            File destFile = new File(currentFolderPath, filename);

            // Get or create encryption key
            SecretKey secretKey = getOrCreateSecretKey();

            // Set up Cipher
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            // Encrypt and write
            CipherOutputStream cipherOutputStream = new CipherOutputStream(new FileOutputStream(destFile), cipher);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                cipherOutputStream.write(buffer, 0, length);
            }

            inputStream.close();
            cipherOutputStream.close();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Encryption failed", Toast.LENGTH_SHORT).show();
        }
    }

    private String queryFileName(Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        return result;
    }
}
