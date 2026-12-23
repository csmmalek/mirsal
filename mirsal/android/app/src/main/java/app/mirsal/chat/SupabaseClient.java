package app.mirsal.chat;

import android.content.Context;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class SupabaseClient {
    public interface Callback { void success(JSONObject data); void failure(String message); }
    public static final String URL_BASE = "https://rykfnkdyxodqyttwheux.supabase.co";
    public static final String KEY = "sb_publishable_LLqHlVl09l42B81wMbeLFw_J1wYW8qL";
    private final Context context;
    private static final String PREF = "mirsal_session";

    public SupabaseClient(Context c) { context = c.getApplicationContext(); }

    public void auth(String email, String password, boolean signup, Callback cb) {
        new Thread(() -> {
            try {
                JSONObject b = new JSONObject();
                b.put("email", email);
                b.put("password", password);
                JSONObject result = request("POST", signup ? "/auth/v1/signup" : "/auth/v1/token?grant_type=password", b);
                cb.success(result);
            } catch (Exception e) { cb.failure(e.getMessage() == null ? "تعذر الاتصال" : e.getMessage()); }
        }).start();
    }

    private JSONObject request(String method, String path, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(URL_BASE + path).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("apikey", KEY);
        c.setRequestProperty("Content-Type", "application/json");
        if (body != null) {
            c.setDoOutput(true);
            try (OutputStream out = c.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        }
        int status = c.getResponseCode();
        InputStream in = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder data = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line; while ((line = reader.readLine()) != null) data.append(line);
        }
        c.disconnect();
        JSONObject json = data.length() == 0 ? new JSONObject() : new JSONObject(data.toString());
        if (status < 200 || status >= 300)
            throw new Exception(json.optString("msg", json.optString("message", json.optString("error_description", "خطأ " + status))));
        return json;
    }

    public void save(JSONObject data) throws Exception {
        context.getSharedPreferences(PREF, 0).edit()
            .putString("access", data.getString("access_token"))
            .putString("refresh", data.optString("refresh_token", "")).apply();
    }
    public boolean hasSession() { return !context.getSharedPreferences(PREF, 0).getString("access", "").isEmpty(); }
    public void clear() { context.getSharedPreferences(PREF, 0).edit().clear().apply(); }
}