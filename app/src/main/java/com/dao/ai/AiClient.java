package com.dao.ai;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AiClient {

    public interface ResultCallback {
        void onSuccess(String reply);
        void onError(String message);
    }

    public interface HealthCallback {
        void onResult(boolean ok, String message);
    }

    private final OkHttpClient client = new OkHttpClient();

    public void send(Context context, List<ChatMessage> history, ResultCallback callback) {
        String endpoint = AiConfig.getChatEndpoint(context);

        if (endpoint == null || endpoint.trim().isEmpty()) {
            callback.onError("Chưa cấu hình máy chủ AI.");
            return;
        }

        try {
            JSONArray messages = new JSONArray();

            JSONObject system = new JSONObject();
            system.put("role", "system");
            system.put("content",
                    "Bạn là DAO AI, trợ lý thân thiện, ngắn gọn, hữu ích và nói tiếng Việt.");
            messages.put(system);

            for (ChatMessage m : history) {
                JSONObject o = new JSONObject();
                o.put("role", m.role);
                o.put("content", m.content);
                messages.put(o);
            }

            JSONObject payload = new JSONObject();
            payload.put("messages", messages);

            RequestBody body = RequestBody.create(
                    payload.toString(),
                    MediaType.get("application/json; charset=utf-8")
            );

            Request request = new Request.Builder()
                    .url(endpoint)
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    callback.onError("Không kết nối được máy chủ AI.");
                }

                @Override
                public void onResponse(Call call, Response response) {
                    try (response) {
                        if (!response.isSuccessful() || response.body() == null) {
                            callback.onError("Máy chủ AI trả lỗi: " + response.code());
                            return;
                        }

                        String raw = response.body().string();
                        JSONObject json = new JSONObject(raw);
                        String reply = json.optString("reply", "").trim();

                        if (reply.isEmpty()) {
                            callback.onError("Phản hồi AI không hợp lệ.");
                        } else {
                            callback.onSuccess(reply);
                        }
                    } catch (Exception e) {
                        callback.onError("Không đọc được phản hồi AI.");
                    }
                }
            });
        } catch (Exception e) {
            callback.onError("Địa chỉ máy chủ AI không hợp lệ.");
        }
    }

    public void testHealth(String chatEndpoint, HealthCallback callback) {
        try {
            String healthUrl = chatEndpoint.replaceAll("/api/chat/?$", "/health");

            Request request = new Request.Builder()
                    .url(healthUrl)
                    .get()
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    callback.onResult(false, "Không kết nối được.");
                }

                @Override
                public void onResponse(Call call, Response response) {
                    try (response) {
                        callback.onResult(
                                response.isSuccessful(),
                                response.isSuccessful()
                                        ? "Kết nối thành công."
                                        : "Máy chủ trả lỗi " + response.code()
                        );
                    }
                }
            });
        } catch (Exception e) {
            callback.onResult(false, "Địa chỉ không hợp lệ.");
        }
    }
}
