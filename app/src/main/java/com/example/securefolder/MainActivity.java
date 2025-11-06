package com.example.securefolder;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


    public class MainActivity extends AppCompatActivity {
        private EditText etPin;
        private Button btnSubmitPin, btnCreatePin;
        private PinFolderManager pinFolderManager;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_main);

            etPin = findViewById(R.id.etPin);
            btnSubmitPin = findViewById(R.id.btnSubmitPin);
            btnCreatePin = findViewById(R.id.btnCreatePin);
            pinFolderManager = new PinFolderManager(this);
            etPin.setText("");

            btnSubmitPin.setOnClickListener(v -> {
                String pin = etPin.getText().toString();
                if (pin.length() < 4) {
                    Toast.makeText(this, "Enter at least 4 digits PIN", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (pinFolderManager.pinExists(pin)) {
                    String folderPath = pinFolderManager.getFolderForPin(pin);
                    Intent intent = new Intent(MainActivity.this, FolderActivity.class);
                    intent.putExtra("folderPath", folderPath);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "PIN not found! Please create new PIN.", Toast.LENGTH_SHORT).show();
                }
            });

            btnCreatePin.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, CreatePinActivity.class));
                finish();
            });
        }


    }

