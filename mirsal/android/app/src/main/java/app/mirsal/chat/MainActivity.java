package app.mirsal.chat;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;

public class MainActivity extends Activity {
    public static volatile boolean isForeground = false;
    private SupabaseClient api;
    private LinearLayout root;
    private EditText email, password;
    private Button submit, toggle;
    private ProgressBar progress;
    private boolean signup = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        api = new SupabaseClient(this);
        getWindow().setStatusBarColor(0xFF102B3A);
        getWindow().setNavigationBarColor(0xFF102B3A);
        authScreen();
    }

    private GradientDrawable bg(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(22); return d;
    }
    private TextView label(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); return t;
    }
    private void authScreen() {
        root = new LinearLayout(this); root.setOrientation(1); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(26, 42, 26, 24); root.setBackgroundColor(0xFF102B3A); setContentView(root);
        TextView logo = label("مِرسال", 34, Color.WHITE); logo.setTypeface(null, Typeface.BOLD); logo.setGravity(Gravity.CENTER);
        root.addView(logo, new LinearLayout.LayoutParams(-1, 80));
        TextView heading = label(signup ? "إنشاء حساب" : "تسجيل الدخول", 23, Color.WHITE);
        heading.setGravity(Gravity.CENTER); root.addView(heading, new LinearLayout.LayoutParams(-1, 54));
        email = input("البريد الإلكتروني", 33);
        password = input("كلمة المرور", 129);
        submit = new Button(this); submit.setText(signup ? "إنشاء الحساب" : "دخول"); submit.setAllCaps(false);
        submit.setTextColor(Color.WHITE); submit.setBackground(bg(0xFF159B82));
        root.addView(submit, new LinearLayout.LayoutParams(-1, 54));
        toggle = new Button(this); toggle.setAllCaps(false); toggle.setBackgroundColor(Color.TRANSPARENT);
        toggle.setTextColor(0xFFB9D1DC); toggle.setText(signup ? "لدي حساب بالفعل" : "إنشاء حساب جديد");
        root.addView(toggle, new LinearLayout.LayoutParams(-1, 52));
        progress = new ProgressBar(this); progress.setVisibility(View.GONE); root.addView(progress);
        submit.setOnClickListener(v -> authenticate());
        toggle.setOnClickListener(v -> { signup = !signup; authScreen(); });
    }
    private EditText input(String hint, int type) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint); e.setTextSize(16);
        e.setTextColor(Color.WHITE); e.setHintTextColor(0xFF9DB5C1); e.setInputType(type);
        e.setPadding(18, 10, 18, 10); e.setBackground(bg(0xFF1D4052));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, 58); p.bottomMargin = 14; root.addView(e,p); return e;
    }
    private void authenticate() {
        String mail = email.getText().toString().trim(), pass = password.getText().toString();
        if (!mail.contains("@") || pass.length() < 8) {
            Toast.makeText(this, "تحقق من البريد وكلمة المرور (8 أحرف على الأقل)", Toast.LENGTH_LONG).show(); return;
        }
        submit.setEnabled(false); toggle.setEnabled(false); progress.setVisibility(View.VISIBLE);
        api.auth(mail, pass, signup, new SupabaseClient.Callback() {
            @Override public void success(JSONObject data) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE); submit.setEnabled(true); toggle.setEnabled(true);
                    if (!data.has("access_token")) {
                        Toast.makeText(MainActivity.this, "تم إنشاء الحساب. تحقق من بريدك ثم سجّل الدخول.", Toast.LENGTH_LONG).show();
                        signup = false; authScreen(); return;
                    }
                    try { api.save(data); home(mail); }
                    catch (Exception e) { Toast.makeText(MainActivity.this, "تعذر حفظ الجلسة", Toast.LENGTH_LONG).show(); }
                });
            }
            @Override public void failure(String message) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE); submit.setEnabled(true); toggle.setEnabled(true);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
    @Override protected void onResume() { super.onResume(); isForeground = true; }
    @Override protected void onPause() { isForeground = false; super.onPause(); }

    private void home(String mail) {
        root = new LinearLayout(this); root.setOrientation(1); root.setPadding(22,30,22,20);
        root.setBackgroundColor(0xFF102B3A); setContentView(root);
        TextView logo = label("مِرسال", 30, Color.WHITE); logo.setTypeface(null,Typeface.BOLD); root.addView(logo);
        root.addView(label(mail,14,0xFF9DB5C1));
        TextView tabs = label("المحادثات                         الحالات                         المكالمات",15,Color.WHITE);
        tabs.setGravity(Gravity.CENTER); tabs.setPadding(0,24,0,24); root.addView(tabs);
        TextView state = label("تم الاتصال بحسابك بنجاح.\n\nيجري تجهيز الملف الشخصي ومفاتيح التشفير والمحادثات.",16,0xFFB9D1DC);
        state.setGravity(Gravity.CENTER); root.addView(state,new LinearLayout.LayoutParams(-1,0,1));
        Button out = new Button(this); out.setText("تسجيل الخروج"); out.setAllCaps(false);
        out.setOnClickListener(v -> { api.clear(); signup=false; authScreen(); }); root.addView(out);
    }
}