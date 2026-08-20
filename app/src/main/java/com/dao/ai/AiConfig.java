package com.dao.ai;

import android.content.Context;
import android.content.SharedPreferences;

public final class AiConfig {
    private AiConfig() {}

    private static final String PREFS = "dao_ai_config";
    private static final String KEY_ENDPOINT = "chat_endpoint";

    public static String getChatEndpoint(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getString(KEY_ENDPOINT, "");
    }

    public static void setChatEndpoint(Context context, String endpoint) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ENDPOINT, endpoint == null ? "" : endpoint.trim())
                .apply();
    }
}
