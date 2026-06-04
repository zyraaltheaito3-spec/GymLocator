package com.bobis.gymlocator.data.remote;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.bobis.gymlocator.BuildConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class CloudinaryUploader {

    public interface Callback {
        void onSuccess(@NonNull String secureUrl);
        void onError(@NonNull Throwable t);
    }

    private static final MediaType IMAGE = MediaType.parse("image/*");
    private static final OkHttpClient HTTP = new OkHttpClient();
    private static final ExecutorService IO = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void uploadImage(@NonNull Context context,
                                   @NonNull Uri uri,
                                   @NonNull Callback cb) {
        IO.submit(() -> {
            try {
                byte[] bytes = readAllBytes(context.getContentResolver(), uri);
                String cloud = BuildConfig.CLOUDINARY_CLOUD_NAME;
                String preset = BuildConfig.CLOUDINARY_UPLOAD_PRESET;
                if (cloud == null || cloud.isEmpty() || preset == null || preset.isEmpty()) {
                    deliver(cb, new IllegalStateException(
                            "Cloudinary not configured. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET to local.properties."));
                    return;
                }
                String url = "https://api.cloudinary.com/v1_1/" + cloud + "/image/upload";

                RequestBody body = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("upload_preset", preset)
                        .addFormDataPart("file", "gym.jpg",
                                RequestBody.create(bytes, IMAGE))
                        .build();

                Request req = new Request.Builder().url(url).post(body).build();
                HTTP.newCall(req).enqueue(new okhttp3.Callback() {
                    @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                        deliver(cb, e);
                    }
                    @Override public void onResponse(@NonNull Call call, @NonNull Response resp) {
                        try (ResponseBody rb = resp.body()) {
                            String s = rb != null ? rb.string() : "";
                            if (!resp.isSuccessful()) {
                                deliver(cb, new IOException("Cloudinary " + resp.code() + ": " + s));
                                return;
                            }
                            JsonObject json = JsonParser.parseString(s).getAsJsonObject();
                            String secure = json.has("secure_url")
                                    ? json.get("secure_url").getAsString()
                                    : json.get("url").getAsString();
                            MAIN.post(() -> cb.onSuccess(secure));
                        } catch (Throwable t) {
                            deliver(cb, t);
                        }
                    }
                });
            } catch (Throwable t) {
                deliver(cb, t);
            }
        });
    }

    private static byte[] readAllBytes(ContentResolver cr, Uri uri) throws IOException {
        try (InputStream in = cr.openInputStream(uri)) {
            if (in == null) throw new IOException("Cannot open " + uri);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
            return out.toByteArray();
        }
    }

    private static void deliver(Callback cb, Throwable t) {
        MAIN.post(() -> cb.onError(t));
    }

    private CloudinaryUploader() {}
}
