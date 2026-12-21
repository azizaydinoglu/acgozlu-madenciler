package com.madenciler.oyun;

import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Android 5.0+ (E-Tab 5 Lollipop) uyumlu, Google Play Servisleri gerektirmeyen
 * hafif Firebase Realtime Database REST API istemcisi.
 */
public class FirebaseClient {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final OkHttpClient httpClient;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private volatile String baseUrl;

    public interface DataCallback {
        void onSuccess(String jsonBody);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    public FirebaseClient(String baseUrl) {
        this.baseUrl = FirebaseConfig.cleanUrl(baseUrl);
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(8, TimeUnit.SECONDS)
                .build();
        this.executor = Executors.newFixedThreadPool(3);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void updateBaseUrl(String newBaseUrl) {
        this.baseUrl = FirebaseConfig.cleanUrl(newBaseUrl);
    }

    private String buildUrl(String path) {
        String cleanPath = path.startsWith("/") ? path.substring(1) : path;
        return baseUrl + "/" + cleanPath + ".json";
    }

    public void get(final String path, final DataCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                Request request = new Request.Builder()
                        .url(buildUrl(path))
                        .get()
                        .build();
                try (Response response = httpClient.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        postError(callback, "HTTP " + response.code());
                        return;
                    }
                    final String body = response.body() != null ? response.body().string() : "null";
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (callback != null) callback.onSuccess(body);
                        }
                    });
                } catch (final IOException e) {
                    postError(callback, friendlyError(e));
                }
            }
        });
    }

    public void put(final String path, final String jsonBody, final SimpleCallback callback) {
        sendWrite("PUT", path, jsonBody, callback);
    }

    public void patch(final String path, final String jsonBody, final SimpleCallback callback) {
        sendWrite("PATCH", path, jsonBody, callback);
    }

    public void delete(final String path, final SimpleCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                Request request = new Request.Builder()
                        .url(buildUrl(path))
                        .delete()
                        .build();
                try (Response response = httpClient.newCall(request).execute()) {
                    if (!response.isSuccessful()) {
                        postSimpleError(callback, "HTTP " + response.code());
                        return;
                    }
                    postSimpleSuccess(callback);
                } catch (IOException e) {
                    postSimpleError(callback, friendlyError(e));
                }
            }
        });
    }

    private void sendWrite(final String method, final String path, final String jsonBody, final SimpleCallback callback) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                RequestBody body = RequestBody.create(JSON, jsonBody);
                Request.Builder builder = new Request.Builder().url(buildUrl(path));
                if ("PATCH".equals(method)) {
                    builder.patch(body);
                } else {
                    builder.put(body);
                }
                try (Response response = httpClient.newCall(builder.build()).execute()) {
                    if (!response.isSuccessful()) {
                        postSimpleError(callback, "HTTP " + response.code());
                        return;
                    }
                    postSimpleSuccess(callback);
                } catch (IOException e) {
                    postSimpleError(callback, friendlyError(e));
                }
            }
        });
    }

    private String friendlyError(IOException e) {
        String msg = e.getMessage();
        if (msg == null) return "Bağlantı hatası";
        if (msg.contains("CertPathValidator") || msg.contains("SSL") || msg.contains("Handshake")) {
            return "SSL hatası (Tabletin tarih/saatini kontrol edin!)";
        }
        if (msg.contains("Unable to resolve host")) {
            return "İnternet veya Firebase adresi hatalı";
        }
        return msg;
    }

    private void postError(final DataCallback cb, final String msg) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onError(msg);
            }
        });
    }

    private void postSimpleSuccess(final SimpleCallback cb) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onSuccess();
            }
        });
    }

    private void postSimpleError(final SimpleCallback cb, final String msg) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (cb != null) cb.onError(msg);
            }
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
