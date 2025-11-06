package com.example.securefolder;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.widget.Toast;

import java.io.*;

public class FileUtils {

    public static void copyToSecureFolder(Context context, Uri sourceUri, String folderName) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(sourceUri);
            if (inputStream == null) return;

            String fileName = queryFileName(context, sourceUri);
            if (fileName == null) {
                fileName = "shared_" + System.currentTimeMillis();
            }

            File targetDir = new File(context.getFilesDir(), folderName);
            if (!targetDir.exists()) targetDir.mkdirs();

            File destFile = new File(targetDir, fileName);
            OutputStream outputStream = new FileOutputStream(destFile);

            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            inputStream.close();
            outputStream.close();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Failed to secure file", Toast.LENGTH_SHORT).show();
        }
    }

    private static String queryFileName(Context context, Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = context.getContentResolver().query(uri, null, null, null, null);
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
