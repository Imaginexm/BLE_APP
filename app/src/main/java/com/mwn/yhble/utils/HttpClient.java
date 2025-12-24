package com.mwn.yhble.utils;

import android.util.Log;
import org.json.JSONObject;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import java.util.concurrent.TimeUnit;

public class HttpClient {
    private static final String TAG = "HttpClient";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build();

    public interface HttpCallback {
        void onSuccess(String response);
        void onFailure(String error);
    }

    public static void post(String url, String jsonBody, HttpCallback callback) {
        try {
            RequestBody body = RequestBody.create(jsonBody, JSON);
            Request request = new Request.Builder()
                    .url(url)
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    Log.e(TAG, "HTTP请求失败: " + e.getMessage());
                    if (callback != null) {
                        callback.onFailure("网络请求失败: " + e.getMessage());
                    }
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful()) {
                        if (callback != null) {
                            callback.onFailure("服务器响应错误: " + response.code());
                        }
                        return;
                    }

                    String responseBody = response.body().string();
                    Log.d(TAG, "HTTP响应: " + responseBody);
                    if (callback != null) {
                        callback.onSuccess(responseBody);
                    }
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "HTTP请求异常: " + e.getMessage());
            if (callback != null) {
                callback.onFailure("请求异常: " + e.getMessage());
            }
        }
    }
} 