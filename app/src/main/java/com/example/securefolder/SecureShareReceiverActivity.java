package com.example.securefolder;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class SecureShareReceiverActivity extends AppCompatActivity {

    private static final String TARGET_FOLDER = "SecureShared"; // You can customize this

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // TODO: Show password screen here. For now, assume password accepted

        handleIncomingShare(getIntent());
    }

    private void handleIncomingShare(Intent intent) {
        String action = intent.getAction();
        String type = intent.getType();

        if (Intent.ACTION_SEND.equals(action) && type != null) {
            Uri fileUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (fileUri != null) {
                FileUtils.copyToSecureFolder(this, fileUri, TARGET_FOLDER);
            }

        } else if (Intent.ACTION_SEND_MULTIPLE.equals(action) && type != null) {
            ArrayList<Uri> uris = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (uris != null) {
                for (Uri uri : uris) {
                    FileUtils.copyToSecureFolder(this, uri, TARGET_FOLDER);
                }
            }
        }

        Toast.makeText(this, "Files secured", Toast.LENGTH_SHORT).show();
        finish();
    }
}
