package com.example.securefolder;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;

public class CreatePinActivity extends AppCompatActivity {
    private EditText etNewPin;
    private Button btnCreate;
    private PinFolderManager pinFolderManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_pin);

        etNewPin = findViewById(R.id.etNewPin);
        btnCreate = findViewById(R.id.btnCreate);
        pinFolderManager = new PinFolderManager(this);

        btnCreate.setOnClickListener(v -> {
            String pin = etNewPin.getText().toString();
            if (pin.length() < 4) {
                Toast.makeText(this, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                return;
            }
            if (pinFolderManager.pinExists(pin)) {
                Toast.makeText(this, "PIN already exists, choose another", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create folder for this PIN (example in app-specific storage)
            File folder = new File(getExternalFilesDir(null), "folder_" + pin);
            if (!folder.exists()) {
                boolean created = folder.mkdirs();
                if (!created) {
                    Toast.makeText(this, "Failed to create folder", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            // Save PIN-folder mapping
            pinFolderManager.savePinFolder(pin, folder.getAbsolutePath());
            Intent it = new Intent(this,MainActivity.class);
            startActivity(it);
            finish();

            Toast.makeText(this, "PIN created successfully!", Toast.LENGTH_SHORT).show();

        });
    }
}
