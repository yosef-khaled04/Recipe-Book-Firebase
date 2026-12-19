package com.example.testapplication.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import androidx.exifinterface.media.ExifInterface;

import com.example.testapplication.BuildConfig;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SupabaseManager {

    // بيانات مشروع Supabase: بتيجي من local.properties (على جهازك) أو من GitHub Secrets (على CI)
    private static final String PROJECT_URL = BuildConfig.SUPABASE_URL;
    private static final String API_KEY = BuildConfig.SUPABASE_ANON_KEY;
    private static final String BUCKET_NAME = "images";

    // أقصى طول لضلع الصورة بالبكسل، وجودة ضغط JPEG
    private static final int MAX_SIZE = 1280;
    private static final int JPEG_QUALITY = 80;

    // عميل واحد مشترك بدل ما نعمل عميل جديد مع كل رفع
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    public interface UploadCallback {
        void onSuccess(String imageUrl);
        void onFailure(String error);
    }

    public static void uploadImage(Context context, Uri fileUri, UploadCallback callback) {
        // إذا المفاتيح مش موجودة (مثلاً نسيت تحطها بـ local.properties) بنطلع خطأ واضح
        if (PROJECT_URL.isEmpty() || API_KEY.isEmpty()) {
            callback.onFailure("Supabase URL or key is missing. Add them to local.properties.");
            return;
        }

        new Thread(() -> {
            try {
                // ضغط وتصغير الصورة قبل الرفع (بدل رفع الصورة الأصلية بحجمها الكامل)
                byte[] bytes = compressImage(context, fileUri);

                // اسم فريد للملف
                String fileName = UUID.randomUUID().toString() + ".jpg";
                // الرابط الصحيح للرفع (يجب أن ينتهي باسم الملف)
                String uploadUrl = PROJECT_URL + "/storage/v1/object/" + BUCKET_NAME + "/" + fileName;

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

    // تصغير الصورة لـ MAX_SIZE وضغطها JPEG مع تصحيح اتجاه صور الكاميرا
    private static byte[] compressImage(Context context, Uri uri) throws Exception {
        // 1) قراءة أبعاد الصورة بدون تحميلها كاملة في الذاكرة
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }

        // 2) تحميل نسخة مصغرة تقريبياً (inSampleSize) لتوفير الذاكرة
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= MAX_SIZE || bounds.outHeight / (sample * 2) >= MAX_SIZE) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) throw new Exception("Cannot read image");

        // 3) تصغير دقيق لحد MAX_SIZE
        float scale = Math.min(1f, (float) MAX_SIZE / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);

        // 4) تصحيح الاتجاه حسب بيانات EXIF (صور الكاميرا بتطلع مقلوبة بدونه)
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) matrix.postRotate(90);
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) matrix.postRotate(180);
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) matrix.postRotate(270);
        } catch (Exception ignored) { }

        Bitmap result = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);

        // 5) ضغط JPEG
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        if (result != bitmap) result.recycle();
        bitmap.recycle();
        return out.toByteArray();
    }
}