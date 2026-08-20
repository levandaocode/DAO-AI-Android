package com.dao.ai;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ChatHistoryStore {

    private static final String PREFS = "dao_ai_history";
    private static final String KEY = "messages";

    public static void save(Context context, List<ChatMessage> messages) {
        JSONArray arr = new JSONArray();
        try {
            for (ChatMessage m : messages) {
                JSONObject o = new JSONObject();
                o.put("role", m.role);
                o.put("content", m.content);
                arr.put(o);
            }
        } catch (Exception ignored) {}

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, arr.toString())
                .apply();
    }

    public static List<ChatMessage> load(Context context) {
        List<ChatMessage> result = new ArrayList<>();
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY, "[]");

        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                result.add(new ChatMessage(
                        o.optString("role", "user"),
                        o.optString("content", "")
                ));
            }
        } catch (Exception ignored) {}

        return result;
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY).apply();
    }
}
