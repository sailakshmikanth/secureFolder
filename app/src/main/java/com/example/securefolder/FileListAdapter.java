package com.example.securefolder;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;


import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.Key;
import java.util.ArrayList;
import java.util.List;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

public class FileListAdapter extends RecyclerView.Adapter<FileListAdapter.FileViewHolder> {

    private final Context context;
    private List<File> files = new ArrayList<>();
    private OnFileDeletedListener onFileDeletedListener;
    private static final String KEY_FILE_NAME = "secret.key";


    public FileListAdapter(Context context) {
        this.context = context;
    }

    public void setFiles(List<File> files) {
        this.files = files;
        notifyDataSetChanged();
    }

    public void setOnFileDeletedListener(OnFileDeletedListener listener) {
        this.onFileDeletedListener = listener;
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file_thumbnail, parent, false);
        return new FileViewHolder(view);
    }

    private Key loadSecretKey() throws Exception {
        File keyFile = new File(context.getFilesDir(), KEY_FILE_NAME);
        byte[] keyBytes = new byte[16];
        try (FileInputStream fis = new FileInputStream(keyFile)) {
            fis.read(keyBytes);
        }
        return new SecretKeySpec(keyBytes, "AES");
    }
    private Bitmap decryptImageToBitmap(File encryptedFile) throws Exception {
        Key secretKey = loadSecretKey();
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);

        try (InputStream cis = new CipherInputStream(new FileInputStream(encryptedFile), cipher)) {
            return BitmapFactory.decodeStream(cis);
        }
    }


    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        File file = files.get(position);

        try {
            if (isVideoFile(file.getName())) {
                Bitmap videoThumb = decryptVideoToThumbnail(file);
                if (videoThumb != null) {
                    holder.ivThumbnail.setImageBitmap(videoThumb);
                } else {
                    holder.ivThumbnail.setImageResource(R.drawable.thumbnail_placeholder); // fallback
                }
            } else {
                Bitmap bmp = decryptImageToBitmap(file);
                if (bmp != null) {
                    holder.ivThumbnail.setImageBitmap(bmp);
                } else {
                    holder.ivThumbnail.setImageResource(R.drawable.thumbnail_placeholder); // fallback
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Decryption error", Toast.LENGTH_SHORT).show();
            holder.ivThumbnail.setImageResource(R.drawable.thumbnail_error); // fallback on failure
        }

        // Handle thumbnail click
        holder.ivThumbnail.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                File selectedFile = files.get(pos);
                if (selectedFile.exists()) {
                    Intent intent;
                    if (isVideoFile(selectedFile.getName())) {
                        intent = new Intent(v.getContext(), VideoPlayerActivity.class);
                        intent.putExtra("videoPath", selectedFile.getAbsolutePath());
                    } else {
                        intent = new Intent(v.getContext(), FullScreenImageActivity.class);
                        intent.putExtra("imagePath", selectedFile.getAbsolutePath());
                    }
                    v.getContext().startActivity(intent);
                } else {
                    Toast.makeText(v.getContext(), "File not found", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Handle delete
        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                File targetFile = files.get(pos);
                if (targetFile != null && targetFile.exists()) {
                    if (targetFile.delete()) {
                        files.remove(pos);
                        notifyItemRemoved(pos);
                        notifyItemRangeChanged(pos, files.size());
                        Toast.makeText(v.getContext(), "Deleted", Toast.LENGTH_SHORT).show();
                        if (onFileDeletedListener != null) {
                            onFileDeletedListener.onFileDeleted();
                        }
                    } else {
                        Toast.makeText(v.getContext(), "Delete failed", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(v.getContext(), "File already missing", Toast.LENGTH_SHORT).show();
                }
            }
        });


    }
    private Bitmap decryptVideoToThumbnail(File encryptedFile) {
        try {
            // Load key and init cipher
            Key secretKey = loadSecretKey();
            Cipher cipher = Cipher.getInstance("AES");
            cipher.init(Cipher.DECRYPT_MODE, secretKey);

            // Create temp decrypted file
            File tempVideoFile = File.createTempFile("decrypted_", ".mp4", context.getCacheDir());
            tempVideoFile.deleteOnExit();

            try (
                    CipherInputStream cis = new CipherInputStream(new FileInputStream(encryptedFile), cipher);
                    FileOutputStream fos = new FileOutputStream(tempVideoFile)
            ) {
                byte[] buffer = new byte[4096];
                int len;
                while ((len = cis.read(buffer)) > 0) {
                    fos.write(buffer, 0, len);
                }
            }

            // Generate thumbnail from temp video
            return android.media.ThumbnailUtils.createVideoThumbnail(
                    tempVideoFile.getAbsolutePath(),  // <- use String path
                    android.provider.MediaStore.Video.Thumbnails.MINI_KIND
            );


        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }



    private boolean isVideoFile(String fileName) {
        String lower = fileName.toLowerCase();
        return lower.endsWith(".mp4") || lower.endsWith(".mkv") ||
                lower.endsWith(".avi") || lower.endsWith(".mov");
    }

    @Override
    public int getItemCount() {
        return files.size();
    }



    static class FileViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail, btnDelete;


        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
            btnDelete = itemView.findViewById(R.id.btnDelete);


        }
    }

    public interface OnFileDeletedListener {
        void onFileDeleted();
    }
}
