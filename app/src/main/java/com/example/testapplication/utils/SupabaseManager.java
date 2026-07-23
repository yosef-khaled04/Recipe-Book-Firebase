package com.example.testapplication.utils;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.UUID;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SupabaseManager {

    // بيانات مشروع Supabase
    private static final String PROJECT_URL = "https://npxzvbayiflhvypvxara.supabase.co";
    private static final String API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im5weHp2YmF5aWZsaHZ5cHZ4YXJhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODQ3MDUzNDYsImV4cCI6MjEwMDI4MTM0Nn0.3s8ORoPjMLHlXkBJhzHtNKMHO0vO-0RG3iyrrQgoB7Y";
    private static final String BUCKET_NAME = "images";

    public interface UploadCallback {
        void onSuccess(String imageUrl);
        void onFailure(String error);
    }

    public static void uploadImage(Context context, Uri fileUri, UploadCallback callback) {
        new Thread(() -> {
            try {
                InputStream inputStream = context.getContentResolver().openInputStream(fileUri);
                byte[] bytes = getBytes(inputStream);
                
                // اسم فريد للملف
                String fileName = UUID.randomUUID().toString() + ".jpg";
                // الرابط الصحيح للرفع (يجب أن ينتهي باسم الملف)
                String uploadUrl = PROJECT_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + fileName;

                OkHttpClient client = new OkHttpClient();
                RequestBody body = RequestBody.create(bytes, MediaType.parse("image/jpeg"));

                Request request = new Request.Builder()
                        .url(uploadUrl)
                        .post(body)
                        .addHeader("Authorization", "Bearer " + API_KEY)
                        .addHeader("apikey", API_KEY)
                        .addHeader("Content-Type", "image/jpeg")
                        .addHeader("x-upsert", "true") // للسماح بالتحديث إذا لزم الأمر
                        .build();

                Response response = client.newCall(request).execute();
                String responseBody = response.body() != null ? response.body().string() : "";

                if (response.isSuccessful()) {
                    // رابط الوصول العام للصورة
                    String publicUrl = PROJECT_URL + "/storage/v1/object/public/" + BUCKET_NAME + "/" + fileName;
                    new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(publicUrl));
                } else {
                    Log.e("Supabase", "Error Code: " + response.code() + " Body: " + responseBody);
                    new Handler(Looper.getMainLooper()).post(() -> callback.onFailure("Status: " + response.code() + " - " + responseBody));
                }
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onFailure(e.getMessage()));
            }
        }).start();
    }

    private static byte[] getBytes(InputStream inputStream) throws Exception {
        ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
        int bufferSize = 1024;
        byte[] buffer = new byte[bufferSize];
        int len;
        while ((len = inputStream.read(buffer)) != -1) {
            byteBuffer.write(buffer, 0, len);
        }
        return byteBuffer.toByteArray();
    }
}
