package app.mirsal.chat;

import android.app.Activity;
import android.app.AlertDialog;
import android.media.MediaRecorder;
import android.media.MediaPlayer;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.BitmapFactory;
import android.content.Intent;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import javax.crypto.SecretKey;

public class MainActivity extends Activity {
    public static volatile boolean isForeground=false;
    private SupabaseClient api;
    private RealtimeClient realtime;
    private LinearLayout currentMessagesView;
    private LinearLayout root, list;
    private EditText email,password,displayNameInput,handleInput,otpInput;
    private Button resetPasswordButton;
    private boolean verificationPending=false;
    private String pendingPassword="",pendingDisplayName="",pendingHandle="";
    private Button submit,toggle;
    private ProgressBar progress;
    private boolean signup=false;
    private String userId="", privateJwk="";
    private String activeConversationId="";
    private javax.crypto.SecretKey activeConversationKey;
    private String statusPrivacy="contacts";
    private SecretKey wrapKey;
    private JSONObject currentProfile=new JSONObject();
    private String currentMail="",activeConversationTitle="",replyPrefix="";
    private String selectedStatusBg="#5D14DB";
    private EditText composer;
    private android.widget.ImageView profileAvatarView;
    private byte[] pendingFileBytes;
    private MediaRecorder audioRecorder;
    private MediaPlayer audioPlayer;
    private java.io.File audioFile;
    private Button recordButton;
    private boolean recordingAudio=false;
    private String pendingFileName="attachment",pendingFileMime="application/octet-stream";
    private boolean isAdmin=false;
    private final ArrayList<JSONObject> selectedGroupMembers=new ArrayList<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); api=new SupabaseClient(this);
        MirsalTheme.load(this);applySystemColors();authScreen();
    }
    private void applySystemColors() {
        getWindow().setStatusBarColor(MirsalTheme.background);
        getWindow().setNavigationBarColor(MirsalTheme.background);
        int flags=0;
        if(MirsalTheme.isLightMode()){
            if(android.os.Build.VERSION.SDK_INT>=23)flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if(android.os.Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }
    @Override protected void onResume(){super.onResume();isForeground=true;}
    @Override protected void onPause(){isForeground=false;if(recordingAudio)stopAudioRecording(false);super.onPause();}
    @Override protected void onDestroy(){releaseAudioRecorder();if(audioPlayer!=null){try{audioPlayer.release();}catch(Exception ignored){}audioPlayer=null;}super.onDestroy();}

    private GradientDrawable bg(int color) {
        int resolved=color;
        if(color==0xFF102B3A)resolved=MirsalTheme.background;
        else if(color==0xFF1D4052)resolved=MirsalTheme.surface;
        else if(color==0xFF159B82)resolved=MirsalTheme.accent;
        else if(color==0xFF176B5E)resolved=MirsalTheme.accentDark;
        GradientDrawable d=new GradientDrawable();d.setColor(resolved);d.setCornerRadius(20);
        d.setStroke(1,MirsalTheme.stroke);return d;
    }
    private TextView label(String value,int size,int color) {
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);
        t.setTextColor(color==Color.WHITE?MirsalTheme.text:((color==0xFF9DB5C1||color==0xFFB9D1DC)?MirsalTheme.muted:color));
        if(MirsalTheme.fontScale==0)t.setTextSize(size*0.92f);else if(MirsalTheme.fontScale==2)t.setTextSize(size*1.12f);
        return t;
    }
    private void styleButton(Button b,boolean primary) {
        b.setAllCaps(false);b.setTextSize(14);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setTextColor(primary?Color.WHITE:MirsalTheme.text);b.setPadding(12,8,12,8);
        b.setGravity(Gravity.CENTER);b.setMinHeight(48);b.setMinimumHeight(48);b.setMinWidth(0);
        b.setSingleLine(true);b.setMaxLines(1);b.setIncludeFontPadding(true);
        if("outline".equals(MirsalTheme.buttonStyle)){
            GradientDrawable outline=new GradientDrawable();outline.setColor(Color.TRANSPARENT);outline.setCornerRadius(18);outline.setStroke(2,primary?MirsalTheme.accent:MirsalTheme.stroke);b.setBackground(outline);b.setTextColor(primary?MirsalTheme.accent:MirsalTheme.text);
        }else if("solid".equals(MirsalTheme.buttonStyle)){
            GradientDrawable solid=new GradientDrawable();solid.setColor(primary?MirsalTheme.accent:MirsalTheme.surfaceAlt);solid.setCornerRadius(18);b.setBackground(solid);
        }else{b.setBackground(bg(primary?0xFF159B82:0xFF1D4052));}
        if(android.os.Build.VERSION.SDK_INT>=21)b.setElevation("glass".equals(MirsalTheme.buttonStyle)?3:0);
    }
    private Button makeButton() {Button b=new Button(this);styleButton(b,false);return b;}
    private void authScreen() {
        // Full-page authentication layout: the form scrolls independently when the keyboard is visible.
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);

        LinearLayout outer=new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setGravity(Gravity.CENTER_HORIZONTAL);
        outer.setPadding(22,16,22,10);
        outer.setBackgroundColor(MirsalTheme.background);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        outer.setFocusableInTouchMode(true);
        setContentView(outer);

        LinearLayout brand=new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setGravity(Gravity.CENTER);
        TextView logo=label("مِرسال",36,Color.WHITE);
        logo.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        logo.setGravity(Gravity.CENTER);
        brand.addView(logo,new LinearLayout.LayoutParams(-1,64));
        TextView subtitle=label("مساحتك الآمنة للتواصل",14,MirsalTheme.muted);
        subtitle.setGravity(Gravity.CENTER);
        brand.addView(subtitle,new LinearLayout.LayoutParams(-1,30));
        outer.addView(brand,new LinearLayout.LayoutParams(-1,-2));

        ScrollView formScroll=new ScrollView(this);
        formScroll.setFillViewport(true);
        formScroll.setClipToPadding(false);
        formScroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollLp=new LinearLayout.LayoutParams(-1,0,1f);
        scrollLp.topMargin=12;
        outer.addView(formScroll,scrollLp);

        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(2,18,2,18);
        panel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        panel.setClipToPadding(false);
        formScroll.addView(panel,new ScrollView.LayoutParams(-1,-2));

        TextView heading=label(verificationPending?"تأكيد البريد الإلكتروني":(signup?"إنشاء حساب جديد":"مرحباً بعودتك"),24,MirsalTheme.text);
        heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        heading.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams headingLp=new LinearLayout.LayoutParams(-1,-2);
        headingLp.bottomMargin=6;
        panel.addView(heading,headingLp);

        TextView hint=label(verificationPending?"أدخل رمز التحقق المرسل إلى بريدك الإلكتروني":(signup?"أدخل بياناتك لإنشاء حساب مِرسال":"سجّل الدخول للمتابعة إلى محادثاتك"),14,MirsalTheme.muted);
        hint.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams hintLp=new LinearLayout.LayoutParams(-1,-2);
        hintLp.bottomMargin=20;
        panel.addView(hint,hintLp);

        root=panel;
        email=input("البريد الإلكتروني",33);
        email.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
        if(verificationPending){
            otpInput=input("رمز التحقق",2);
            otpInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            otpInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        }else{
            password=input("كلمة المرور",129);
            password.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
            if(signup){
                displayNameInput=input("الاسم المعروض",1);
                handleInput=input("اسم المستخدم (بدون @)",1);
            }
        }

        submit=makeButton();
        submit.setText(verificationPending?"تأكيد البريد والمتابعة":(signup?"إنشاء الحساب":"تسجيل الدخول"));
        styleButton(submit,true);
        LinearLayout.LayoutParams submitLp=new LinearLayout.LayoutParams(-1,56);
        submitLp.topMargin=4;
        submitLp.bottomMargin=8;
        panel.addView(submit,submitLp);

        progress=new ProgressBar(this);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progressLp=new LinearLayout.LayoutParams(-2,-2);
        progressLp.gravity=Gravity.CENTER_HORIZONTAL;
        panel.addView(progress,progressLp);
        root=outer;

        toggle=makeButton();
        toggle.setBackgroundColor(Color.TRANSPARENT);
        toggle.setTextColor(MirsalTheme.accentLight);
        toggle.setText(verificationPending?"العودة لتسجيل الدخول":(signup?"لدي حساب بالفعل":"ليس لديك حساب؟ أنشئ حساباً"));
        outer.addView(toggle,new LinearLayout.LayoutParams(-1,48));

        resetPasswordButton=makeButton();
        resetPasswordButton.setText("نسيت كلمة المرور؟");
        resetPasswordButton.setBackgroundColor(Color.TRANSPARENT);
        resetPasswordButton.setTextColor(MirsalTheme.muted);
        if(!signup&&!verificationPending) outer.addView(resetPasswordButton,new LinearLayout.LayoutParams(-1,42));

        submit.setOnClickListener(v->{if(verificationPending)verifyEmailCode();else authenticate();});
        toggle.setOnClickListener(v->{verificationPending=false;signup=!signup;authScreen();});
        resetPasswordButton.setOnClickListener(v->{
            String mail=email.getText().toString().trim().toLowerCase();
            if(!mail.contains("@")){toast("أدخل بريدك الإلكتروني أولاً");return;}
            new AlertDialog.Builder(this).setTitle("استعادة كلمة المرور")
                    .setMessage("تنبيه: تغيير كلمة المرور قد يمنع فتح نسخة مفتاح التشفير الحالية. إعادة تغليف المفتاح بعد الاستعادة لم تُفعّل بعد.")
                    .setNegativeButton("إلغاء",null).setPositiveButton("متابعة",(dialog,which)->{
                        resetPasswordButton.setEnabled(false);
                        api.resetPassword(mail,new SupabaseClient.Callback(){
                            @Override public void success(JSONObject r){runOnUiThread(()->{resetPasswordButton.setEnabled(true);toast("إذا كان البريد مسجلاً فستصلك رسالة استعادة كلمة المرور");});}
                            @Override public void failure(String e){runOnUiThread(()->{resetPasswordButton.setEnabled(true);toast("تعذر إرسال رسالة الاستعادة: "+e);});}
                        });
                    }).show();
        });
        outer.requestFocus();
    }
    private EditText input(String hint,int type) {
        EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextSize(16);
        e.setTextColor(MirsalTheme.text);e.setHintTextColor(MirsalTheme.muted);e.setInputType(type);
        e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
        e.setPadding(16,10,16,10);e.setBackground(bg(0xFF1D4052));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,58);p.bottomMargin=14;root.addView(e,p);return e;
    }
    private void busy(boolean value) {
        submit.setEnabled(!value);toggle.setEnabled(!value);progress.setVisibility(value?View.VISIBLE:View.GONE);
    }
    private void authenticate() {
        String mail=email.getText().toString().trim().toLowerCase(),pass=password.getText().toString();
        String display=signup&&displayNameInput!=null?displayNameInput.getText().toString().trim():"";
        String handle=signup&&handleInput!=null?handleInput.getText().toString().trim().toLowerCase():"";
        if(!mail.contains("@")||pass.length()<8){toast("تحقق من البريد وكلمة المرور (8 أحرف على الأقل)");return;}
        if(signup&&(display.length()<2||display.length()>40||!handle.matches("[a-z0-9_]{3,24}"))){toast("أدخل اسماً من 2 إلى 40 حرفاً واسم مستخدم من 3 إلى 24 حرفاً (إنجليزي وأرقام و _)");return;}
        if(signup){pendingPassword=pass;pendingDisplayName=display;pendingHandle=handle;}
        busy(true);
        api.auth(mail,pass,signup,display,handle,new SupabaseClient.Callback(){
            @Override public void success(JSONObject data) {
                runOnUiThread(()->{
                    busy(false);
                    if(!data.has("access_token")){verificationPending=true;signup=false;authScreen();email.setText(mail);toast("أرسلنا رمز التحقق إلى بريدك الإلكتروني.");return;}
                    try {
                        api.save(data);
                        JSONObject user=data.optJSONObject("user");
                        if(user==null){toast("تعذر قراءة بيانات الحساب");return;}
                        userId=user.getString("id");
                        initializeProfile(mail,pass);
                    } catch(Exception e){toast("تعذر تجهيز الحساب: "+e.getMessage());}
                });
            }
            @Override public void failure(String message){runOnUiThread(()->{busy(false);toast(message);});}
        });
    }
    private void verifyEmailCode() {
        String mail=email.getText().toString().trim().toLowerCase(),code=otpInput.getText().toString().trim();
        if(!mail.contains("@")||!code.matches("[0-9]{6}")){toast("أدخل رمز التحقق المكوّن من 6 أرقام");return;}
        busy(true);
        api.verifyOtp(mail,code,new SupabaseClient.Callback(){
            @Override public void success(JSONObject data){runOnUiThread(()->{busy(false);try{api.save(data);JSONObject user=data.optJSONObject("user");if(user==null){toast("تعذر قراءة بيانات الحساب");return;}userId=user.getString("id");verificationPending=false;initializeProfile(mail,pendingPassword);}catch(Exception e){toast("تعذر تفعيل الحساب: "+e.getMessage());}});}
            @Override public void failure(String e){runOnUiThread(()->{busy(false);toast("رمز التحقق غير صالح أو منتهي: "+e);});}
        });
    }
    private void initializeProfile(String mail,String pass) {
        try { wrapKey=CryptoManager.passwordWrapKey(mail,pass); }
        catch(Exception e){toast("تعذر تهيئة التشفير");return;}
        api.get("/rest/v1/profiles?select=id,uid,handle,display_name,bio,avatar_path,public_key,status_privacy,banned,last_seen&id=eq."+userId,new SupabaseClient.Callback(){
            @Override public void success(JSONObject result) {
                try {
                    JSONArray rows=result.optJSONArray("items");
                    if(rows==null||rows.length()==0){runOnUiThread(()->toast("ملف المستخدم غير موجود؛ أعد المحاولة"));return;}
                    JSONObject profile=rows.getJSONObject(0);
                    currentProfile=profile;currentMail=mail;
                    statusPrivacy=profile.optString("status_privacy","contacts");
                    if(profile.optBoolean("banned")){runOnUiThread(()->toast("تم تقييد هذا الحساب. تواصل مع الدعم الفني."));api.signOut(new SupabaseClient.Callback(){@Override public void success(JSONObject r){api.clear();}@Override public void failure(String e){api.clear();}});return;}
                    JSONObject publicKey=profile.optJSONObject("public_key");
                    if(publicKey==null||!publicKey.has("x")) createIdentity(mail);
                    else loadPrivateKey();
                } catch(Exception e){runOnUiThread(()->toast("تعذر قراءة الملف الشخصي: "+e.getMessage()));}
            }
            @Override public void failure(String message){runOnUiThread(()->toast(message));}
        });
    }
    private void createIdentity(String mail) {
        try {
            JSONObject pair=CryptoManager.newIdentity();
            JSONObject pub=new JSONObject(pair.getString("public"));
            JSONObject encrypted=CryptoManager.encrypt(pair.getString("private"),wrapKey);
            JSONObject update=new JSONObject();update.put("public_key",pub);
            api.patch("/rest/v1/profiles?id=eq."+userId,update,new SupabaseClient.Callback(){
                @Override public void success(JSONObject ignored) {
                    try {
                        JSONObject backup=new JSONObject();backup.put("user_id",userId);
                        backup.put("encrypted_private_key",encrypted.getString("ciphertext"));
                        backup.put("private_key_iv",encrypted.getString("iv"));
                        api.post("/rest/v1/private_user_keys",backup,new SupabaseClient.Callback(){
                            @Override public void success(JSONObject response){privateJwk=pair.optString("private");runOnUiThread(()->home(mail));}
                            @Override public void failure(String message){runOnUiThread(()->toast("تعذر حفظ مفتاح التشفير: "+message));}
                        });
                    } catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
                }
                @Override public void failure(String message){runOnUiThread(()->toast("تعذر حفظ المفتاح العام: "+message));}
            });
        } catch(Exception e){toast("تعذر إنشاء مفاتيح التشفير: "+e.getMessage());}
    }
    private void loadPrivateKey() {
        api.get("/rest/v1/private_user_keys?select=encrypted_private_key,private_key_iv&user_id=eq."+userId,new SupabaseClient.Callback(){
            @Override public void success(JSONObject result) {
                try {
                    JSONArray rows=result.optJSONArray("items");
                    if(rows==null||rows.length()==0){runOnUiThread(()->toast("نسخة مفتاحك الخاص غير موجودة؛ لا يمكن استعادة التشفير بأمان."));return;}
                    JSONObject row=rows.getJSONObject(0);
                    privateJwk=CryptoManager.decrypt(row.getString("encrypted_private_key"),row.getString("private_key_iv"),wrapKey);
                    runOnUiThread(()->home(email.getText().toString().trim()));
                } catch(Exception e){runOnUiThread(()->toast("كلمة المرور لا تفتح نسخة مفتاح التشفير أو أن النسخة تالفة."));}
            }
            @Override public void failure(String message){runOnUiThread(()->toast("تعذر استعادة مفتاح التشفير: "+message));}
        });
    }
    private void home(String mail) {
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(14,12,14,10);
        root.setBackgroundColor(MirsalTheme.background);root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);root.setClipToPadding(false);setContentView(root);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo=label("مِرسال",28,Color.WHITE);logo.setTypeface(null,Typeface.BOLD);
        header.addView(logo,new LinearLayout.LayoutParams(0,52,1));
        Button settings=makeButton();settings.setText("الإعدادات");styleButton(settings,false);
        header.addView(settings,new LinearLayout.LayoutParams(-2,46));settings.setOnClickListener(v->showSettings(mail));
        root.addView(header);root.addView(label(mail,13,MirsalTheme.muted));
        Button profileButton=makeButton();profileButton.setText("ملفي الشخصي  ·  #"+currentProfile.optString("uid","-----"));root.addView(profileButton,new LinearLayout.LayoutParams(-1,44));
        profileButton.setOnClickListener(v->showProfile(mail));
        LinearLayout tabs=new LinearLayout(this);tabs.setPadding(0,14,0,14);
        addTab(tabs,"المحادثات",()->loadConversations());addTab(tabs,"جهات الاتصال",()->showSearch());
        addTab(tabs,"الإشعارات",()->showNotifications());addTab(tabs,"الحالات",()->showStatuses());
        list=new LinearLayout(this);list.setOrientation(1);list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        ScrollView scroll=new ScrollView(this);scroll.addView(list);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        tabs.setBackground(bg(0xFF1D4052));root.addView(tabs,new LinearLayout.LayoutParams(-1,58));
        Button logout=makeButton();logout.setText("تسجيل الخروج");styleButton(logout,false);
        logout.setOnClickListener(v->{if(realtime!=null)realtime.close();api.clear();privateJwk="";wrapKey=null;signup=false;authScreen();});root.addView(logout);
        registerDevice();checkAdmin();
        loadConversations();
    }
    private void addTab(LinearLayout parent,String name,Runnable action) {
        Button b=makeButton();b.setText(name);styleButton(b,false);
        b.setTextSize(11);b.setPadding(2,4,2,4);b.setMinWidth(0);b.setMaxLines(1);b.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tabLp=new LinearLayout.LayoutParams(0,48,1);tabLp.setMargins(2,0,2,0);parent.addView(b,tabLp);
        b.setOnClickListener(v->action.run());
    }
    private void settingHeading(String value) {
        TextView t=label(value,17,MirsalTheme.text);t.setTypeface(null,Typeface.BOLD);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=18;p.bottomMargin=8;list.addView(t,p);
    }
    private void settingNote(String value) {
        TextView t=label(value,12,MirsalTheme.muted);t.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;list.addView(t,p);
    }
    private Button settingAction(String value,Runnable action) {
        Button b=makeButton();b.setText(value);styleButton(b,false);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,48);p.bottomMargin=7;list.addView(b,p);
        b.setOnClickListener(v->action.run());return b;
    }
    private void checkAdmin() {
        try{api.rpc("is_mirsal_admin",new JSONObject(),new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){JSONArray rows=r.optJSONArray("items");boolean value=rows!=null&&rows.length()>0&&rows.optJSONObject(0)!=null&&rows.optJSONObject(0).optBoolean("is_admin");runOnUiThread(()->isAdmin=value);}
            @Override public void failure(String e){isAdmin=false;}
        });}catch(Exception ignored){isAdmin=false;}
    }
    private void showAdmin() {
        if(!isAdmin){toast("هذه اللوحة للمشرف المخوّل فقط");return;}
        list.removeAllViews();TextView title=label("لوحة المطور والإدارة",23,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        settingNote("إجراءات الإدارة محمية بسياسات RLS على Supabase.");
        settingAction("تقارير المستخدمين",()->showAdminReports());
        settingAction("طلبات الدعم والردود",()->showAdminTickets());
        settingAction("إعدادات التطبيق",()->showAdminSettings());
        settingAction("سجل تدقيق الإدارة",()->showAdminAudit());
        settingAction("العودة إلى الإعدادات",()->showSettings(currentMail));
    }
    private void adminAudit(String action,String target,String detail) {
        try{JSONObject row=new JSONObject();row.put("actor_id",userId);row.put("action",action);row.put("target",target);row.put("detail",detail);api.post("/rest/v1/admin_audit",row,new SupabaseClient.Callback(){@Override public void success(JSONObject r){}@Override public void failure(String e){android.util.Log.w("MirsalAdmin","Audit insert failed: "+e);}});}catch(Exception ignored){}
    }
    private void showAdminReports() {
        list.removeAllViews();TextView title=label("تقارير المستخدمين",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        api.get("/rest/v1/reports?select=id,reporter_id,target_user_id,message_id,conversation_id,reason,note,status,created_at&order=created_at.desc&limit=100",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{JSONArray rows=r.optJSONArray("items");if(rows==null||rows.length()==0){settingNote("لا توجد تقارير.");return;}
                for(int i=0;i<rows.length();i++){JSONObject report=rows.optJSONObject(i);if(report==null)continue;String id=report.optString("id");
                    LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(1);card.setPadding(12,10,12,10);card.setBackground(bg(0xFF1D4052));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=8;list.addView(card,lp);
                    card.addView(label("السبب: "+report.optString("reason")+"  ·  "+report.optString("status"),14,MirsalTheme.text));card.addView(label(report.optString("note","لا توجد ملاحظة"),12,MirsalTheme.muted));
                    LinearLayout actions=new LinearLayout(MainActivity.this);card.addView(actions);
                    Button resolve=makeButton();resolve.setText("حل");actions.addView(resolve,new LinearLayout.LayoutParams(0,42,1));
                    Button dismiss=makeButton();dismiss.setText("رفض");actions.addView(dismiss,new LinearLayout.LayoutParams(0,42,1));
                    resolve.setOnClickListener(v->updateReport(id,"resolved"));dismiss.setOnClickListener(v->updateReport(id,"dismissed"));
                }
            });}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل التقارير: "+e));}
        });
        settingAction("رجوع",()->showAdmin());
    }
    private void updateReport(String id,String state) {
        try{JSONObject patch=new JSONObject();patch.put("status",state);patch.put("reviewed_at",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(new java.util.Date()));api.patch("/rest/v1/reports?id=eq."+id,patch,new SupabaseClient.Callback(){@Override public void success(JSONObject r){adminAudit("report_"+state,id,"");runOnUiThread(()->showAdminReports());}@Override public void failure(String e){runOnUiThread(()->toast(e));}});}catch(Exception e){toast(e.getMessage());}
    }
    private void showAdminTickets() {
        list.removeAllViews();TextView title=label("طلبات الدعم",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        api.get("/rest/v1/support_tickets?select=id,user_id,message,reply,status,created_at&order=created_at.desc&limit=100",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{JSONArray rows=r.optJSONArray("items");if(rows==null||rows.length()==0){settingNote("لا توجد طلبات دعم.");return;}
                for(int i=0;i<rows.length();i++){JSONObject ticket=rows.optJSONObject(i);if(ticket==null)continue;String id=ticket.optString("id");
                    LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(1);card.setPadding(12,10,12,10);card.setBackground(bg(0xFF1D4052));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=8;list.addView(card,lp);
                    card.addView(label(ticket.optString("message"),14,MirsalTheme.text));card.addView(label("الحالة: "+ticket.optString("status"),12,MirsalTheme.muted));
                    if(!ticket.isNull("reply"))card.addView(label("الرد: "+ticket.optString("reply"),13,MirsalTheme.accentLight));
                    Button reply=makeButton();reply.setText("كتابة رد");card.addView(reply,new LinearLayout.LayoutParams(-1,44));reply.setOnClickListener(v->replyToTicket(id));
                }
            });}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل طلبات الدعم: "+e));}
        });
        settingAction("رجوع",()->showAdmin());
    }
    private void replyToTicket(String id) {
        EditText reply=new EditText(this);reply.setHint("اكتب رد الدعم الفني");reply.setMinLines(3);
        new AlertDialog.Builder(this).setTitle("الرد على الطلب").setView(reply).setNegativeButton("إلغاء",null).setPositiveButton("إرسال",(d,w)->{
            String value=reply.getText().toString().trim();if(value.length()<2){toast("اكتب رداً صالحاً");return;}
            try{JSONObject patch=new JSONObject();patch.put("reply",value);patch.put("status","answered");patch.put("replied_at",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(new java.util.Date()));api.patch("/rest/v1/support_tickets?id=eq."+id,patch,new SupabaseClient.Callback(){@Override public void success(JSONObject r){adminAudit("support_reply",id,value);runOnUiThread(()->showAdminTickets());}@Override public void failure(String e){runOnUiThread(()->toast(e));}});}catch(Exception e){toast(e.getMessage());}
        }).show();
    }
    private void showAdminSettings() {
        list.removeAllViews();TextView title=label("إعدادات التطبيق",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        api.get("/rest/v1/app_settings?select=key,value,updated_at&order=key.asc",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{JSONArray rows=r.optJSONArray("items");if(rows==null||rows.length()==0){settingNote("لا توجد إعدادات عامة محفوظة بعد.");return;}
                for(int i=0;i<rows.length();i++){JSONObject item=rows.optJSONObject(i);if(item==null)continue;String key=item.optString("key"),value=item.opt("value")==null?"{}":item.opt("value").toString();
                    Button edit=makeButton();edit.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);edit.setText(key+"\n"+value);list.addView(edit,new LinearLayout.LayoutParams(-1,64));edit.setOnClickListener(v->editAppSetting(key,value));
                }
            });}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل إعدادات التطبيق: "+e));}
        });
        settingAction("إضافة إعداد",()->editAppSetting("","{}"));settingAction("رجوع",()->showAdmin());
    }
    private void editAppSetting(String key,String value) {
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);EditText name=new EditText(this);name.setHint("مفتاح الإعداد");name.setText(key);form.addView(name);
        EditText json=new EditText(this);json.setHint("قيمة JSON");json.setText(value);json.setMinLines(4);form.addView(json);
        new AlertDialog.Builder(this).setTitle("تعديل إعداد").setView(form).setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{
            String k=name.getText().toString().trim();if(k.isEmpty()){toast("أدخل مفتاحاً");return;}
            try{JSONObject parsed=new JSONObject(json.getText().toString());JSONObject body=new JSONObject();body.put("key",k);body.put("value",parsed);body.put("updated_at",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(new java.util.Date()));
                api.post("/rest/v1/app_settings?on_conflict=key",body,new SupabaseClient.Callback(){@Override public void success(JSONObject r){adminAudit("app_setting_update",k,"");runOnUiThread(()->showAdminSettings());}@Override public void failure(String e){runOnUiThread(()->toast("تعذر حفظ الإعداد: "+e));}});
            }catch(Exception e){toast("قيمة JSON غير صالحة");}
        }).show();
    }
    private void showAdminAudit() {
        list.removeAllViews();TextView title=label("سجل تدقيق الإدارة",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        api.get("/rest/v1/admin_audit?select=action,target,detail,created_at&order=created_at.desc&limit=100",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{JSONArray rows=r.optJSONArray("items");if(rows==null||rows.length()==0){settingNote("لا توجد أحداث مسجلة.");return;}
                for(int i=0;i<rows.length();i++){JSONObject item=rows.optJSONObject(i);if(item==null)continue;TextView row=label(item.optString("action")+"\n"+item.optString("target")+"\n"+item.optString("detail")+"\n"+item.optString("created_at"),12,MirsalTheme.text);row.setPadding(12,10,12,10);row.setBackground(bg(0xFF1D4052));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=7;list.addView(row,lp);}
            });}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل سجل التدقيق: "+e));}
        });
        settingAction("رجوع",()->showAdmin());
    }
    private void showSettings(String mail) {
        list.removeAllViews();
        TextView title=label("الإعدادات",24,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        settingNote("تحكم كامل بمظهر مِرسال وحسابك وخصوصيتك.");
        settingHeading("الحساب");
        settingAction("الملف الشخصي والبيانات",()->showProfile(mail));
        settingAction("الأشخاص المحظورون",()->showBlocked());
        settingHeading("الخصوصية والحالات");
        LinearLayout privacyRow=new LinearLayout(this);privacyRow.setGravity(Gravity.CENTER_VERTICAL);list.addView(privacyRow);
        TextView privacyLabel=label("من يستطيع رؤية حالاتي؟",13,MirsalTheme.text);privacyRow.addView(privacyLabel,new LinearLayout.LayoutParams(0,48,1));
        Button privacy=makeButton();privacy.setText("contacts".equals(statusPrivacy)?"جهات الاتصال":"لا أحد");styleButton(privacy,true);privacyRow.addView(privacy,new LinearLayout.LayoutParams(120,46));
        privacy.setOnClickListener(v->{
            String next="contacts".equals(statusPrivacy)?"nobody":"contacts";
            try{JSONObject body=new JSONObject();body.put("status_privacy",next);
                api.patch("/rest/v1/profiles?id=eq."+userId,body,new SupabaseClient.Callback(){
                    @Override public void success(JSONObject r){runOnUiThread(()->{statusPrivacy=next;currentProfile=currentProfile;showSettings(mail);toast("تم تحديث خصوصية الحالات");});}
                    @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحديث الخصوصية: "+e));}
                });
            }catch(Exception e){toast(e.getMessage());}
        });
        settingHeading("المظهر والوضع");
        String[] modes={"dark","light","auto"},modeNames={"داكن","فاتح","تلقائي"};
        LinearLayout modeRow=new LinearLayout(this);list.addView(modeRow,new LinearLayout.LayoutParams(-1,48));
        for(int i=0;i<modes.length;i++){final String mode=modes[i];Button b=makeButton();b.setText(modeNames[i]);if(mode.equals(MirsalTheme.mode))styleButton(b,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(3,0,3,0);modeRow.addView(b,p);b.setOnClickListener(v->{MirsalTheme.selectMode(this,mode);applySystemColors();home(mail);showSettings(mail);});}
        settingNote("الثيم لؤلؤ يحافظ على طابعه الفاتح عند اختيار الوضع التلقائي.");
        settingHeading("الثيمات");
        for(String name:MirsalTheme.names()){
            final String chosen=name;LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(12,8,12,8);card.setBackground(bg(0xFF1D4052));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,54);p.bottomMargin=7;list.addView(card,p);
            TextView swatch=label("●",24,MirsalTheme.previewAccent(name));card.addView(swatch,new LinearLayout.LayoutParams(42,-2));
            TextView label=label(MirsalTheme.displayName(name),15,MirsalTheme.text);label.setTypeface(null,Typeface.BOLD);card.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            TextView active=label(name.equals(MirsalTheme.currentName())?"مفعّل":"اختيار",12,MirsalTheme.accentLight);card.addView(active);
            card.setOnClickListener(v->{MirsalTheme.select(this,chosen);applySystemColors();home(mail);showSettings(mail);});
        }
        settingHeading("خلفية المحادثات");
        String[] wallpaperIds={"default","aurora","sunset","mist"},wallpaperNames={"الافتراضية","الشفق","الغروب","الضباب"};
        LinearLayout wpRow=new LinearLayout(this);list.addView(wpRow,new LinearLayout.LayoutParams(-1,48));
        for(int i=0;i<wallpaperIds.length;i++){final String wp=wallpaperIds[i];Button b=makeButton();b.setText(wallpaperNames[i]);if(wp.equals(MirsalTheme.wallpaper(this)))styleButton(b,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(2,0,2,0);wpRow.addView(b,p);b.setOnClickListener(v->{MirsalTheme.selectWallpaper(this,wp);showSettings(mail);});}
        settingHeading("نمط الأزرار");
        String[] styles={"glass","solid","outline"},styleNames={"زجاجي","ممتلئ","إطار"};
        LinearLayout styleRow=new LinearLayout(this);list.addView(styleRow,new LinearLayout.LayoutParams(-1,48));
        for(int i=0;i<styles.length;i++){final String style=styles[i];Button b=makeButton();b.setText(styleNames[i]);if(style.equals(MirsalTheme.buttonStyle))styleButton(b,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(3,0,3,0);styleRow.addView(b,p);b.setOnClickListener(v->{MirsalTheme.selectButtonStyle(this,style);showSettings(mail);});}
        settingHeading("حجم الخط");
        String[] fontNames={"صغير","متوسط","كبير"};
        LinearLayout fontRow=new LinearLayout(this);list.addView(fontRow,new LinearLayout.LayoutParams(-1,48));
        for(int i=0;i<3;i++){final int scale=i;Button b=makeButton();b.setText(fontNames[i]);if(scale==MirsalTheme.fontScale)styleButton(b,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(3,0,3,0);fontRow.addView(b,p);b.setOnClickListener(v->{MirsalTheme.selectFontScale(this,scale);showSettings(mail);});}
        settingHeading("الإشعارات والصوت");
        boolean sound=MirsalTheme.soundEnabled(this);
        settingAction(sound?"الصوت مفعّل  ·  إيقاف الصوت":"الصوت متوقف  ·  تفعيل الصوت",()->{MirsalTheme.setSoundEnabled(this,!MirsalTheme.soundEnabled(this));showSettings(mail);});
        settingAction("سجل الإشعارات",()->showNotifications());
        settingNote("إشعارات الدفع FCM لم تُفعّل بعد؛ سجل الإشعارات داخل التطبيق متاح.");
        settingHeading("الأجهزة والدعم");
        settingAction("الأجهزة المرتبطة",()->showDevices());
        settingAction("الدعم الفني",()->showSupport());
        if(isAdmin){settingHeading("الإدارة");settingAction("لوحة المطور والإدارة",()->showAdmin());}
        settingHeading("الجلسة");
        settingAction("تسجيل الخروج",()->new AlertDialog.Builder(this).setTitle("تسجيل الخروج").setMessage("هل تريد إنهاء جلستك على هذا الجهاز؟").setNegativeButton("إلغاء",null).setPositiveButton("خروج",(d,w)->{
            if(realtime!=null)realtime.close();
            api.signOut(new SupabaseClient.Callback(){
                @Override public void success(JSONObject r){runOnUiThread(()->finishLogout());}
                @Override public void failure(String e){runOnUiThread(()->{finishLogout();toast("تم إنهاء الجلسة محلياً؛ تعذر إبطال الرمز على الخادم.");});}
            });
        }).show());
        settingNote("حذف الحساب نهائياً غير متاح في نسخة Android الحالية؛ لن نعرض إجراءً شكلياً قد لا ينفّذ الحذف من خادم المصادقة.");
    }
    private void finishLogout() {
        api.clear();privateJwk="";wrapKey=null;currentProfile=new JSONObject();isAdmin=false;verificationPending=false;signup=false;authScreen();
    }
    private void showProfile(String mail) {
        list.removeAllViews();TextView title=label("ملفي الشخصي",23,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        LinearLayout avatarRow=new LinearLayout(this);avatarRow.setGravity(Gravity.CENTER_VERTICAL);avatarRow.setPadding(0,10,0,14);list.addView(avatarRow);
        profileAvatarView=new android.widget.ImageView(this);profileAvatarView.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        GradientDrawable avatarBg=new GradientDrawable();avatarBg.setColor(MirsalTheme.accentDark);avatarBg.setShape(GradientDrawable.OVAL);profileAvatarView.setBackground(avatarBg);profileAvatarView.setImageResource(android.R.drawable.ic_menu_myplaces);profileAvatarView.setClipToOutline(true);
        avatarRow.addView(profileAvatarView,new LinearLayout.LayoutParams(82,82));
        LinearLayout avatarActions=new LinearLayout(this);avatarActions.setOrientation(1);avatarActions.setPadding(12,0,0,0);avatarRow.addView(avatarActions,new LinearLayout.LayoutParams(0,-2,1));
        Button changeAvatar=makeButton();changeAvatar.setText("تغيير الصورة الشخصية");avatarActions.addView(changeAvatar,new LinearLayout.LayoutParams(-1,46));
        avatarActions.addView(label("PNG / JPG / WEBP · حتى 2 MB",11,MirsalTheme.muted));
        String avatarPath=currentProfile.optString("avatar_path","");
        if(!avatarPath.isEmpty())api.downloadAvatar(avatarPath,new SupabaseClient.BytesCallback(){@Override public void success(byte[] data){runOnUiThread(()->{if(profileAvatarView!=null)profileAvatarView.setImageBitmap(BitmapFactory.decodeByteArray(data,0,data.length));});}@Override public void failure(String e){android.util.Log.w("Mirsal","Avatar download: "+e);}});
        changeAvatar.setOnClickListener(v->{Intent pick=new Intent(Intent.ACTION_GET_CONTENT);pick.setType("image/*");startActivityForResult(Intent.createChooser(pick,"اختر صورة شخصية"),4104);});
        TextView uid=label("المعرّف الثابت: #"+currentProfile.optString("uid","-----"),13,MirsalTheme.muted);list.addView(uid);
        EditText name=inputForList("الاسم المعروض",currentProfile.optString("display_name",""));
        EditText handle=inputForList("اسم المستخدم (بدون @)",currentProfile.optString("handle",""));handle.setSingleLine(true);
        EditText bio=inputForList("نبذة عنك",currentProfile.optString("bio",""));bio.setSingleLine(false);bio.setMinLines(3);bio.setGravity(Gravity.TOP|Gravity.RIGHT);
        Button save=makeButton();save.setText("حفظ الملف الشخصي");styleButton(save,true);list.addView(save,new LinearLayout.LayoutParams(-1,50));
        save.setOnClickListener(v->{
            String n=name.getText().toString().trim(),h=handle.getText().toString().trim().toLowerCase(),description=bio.getText().toString().trim();
            if(n.length()<1||n.length()>40||description.length()>140||!h.matches("[a-z0-9_]{3,24}")){toast("تحقق من الاسم والنبذة واسم المستخدم (3–24 حرفاً/رقماً/_)");return;}
            try{JSONObject patch=new JSONObject();patch.put("display_name",n);patch.put("handle",h);patch.put("bio",description);
                save.setEnabled(false);api.patch("/rest/v1/profiles?id=eq."+userId,patch,new SupabaseClient.Callback(){
                    @Override public void success(JSONObject r){runOnUiThread(()->{save.setEnabled(true);try{currentProfile.put("display_name",n);currentProfile.put("handle",h);currentProfile.put("bio",description);}catch(Exception ignored){}toast("تم حفظ الملف الشخصي");showProfile(mail);});}
                    @Override public void failure(String e){runOnUiThread(()->{save.setEnabled(true);toast("تعذر الحفظ؛ قد يكون اسم المستخدم مستخدماً: "+e);});}
                });
            }catch(Exception e){toast(e.getMessage());}
        });
        settingAction("العودة إلى الإعدادات",()->showSettings(mail));
    }
    private void publishAvatarImage(Uri uri) {
        new Thread(()->{
            try{
                String mime=getContentResolver().getType(uri);if(mime==null||!mime.startsWith("image/"))throw new Exception("الملف ليس صورة");
                java.io.InputStream in=getContentResolver().openInputStream(uri);if(in==null)throw new Exception("تعذرت قراءة الصورة");
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
                while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>2*1024*1024)throw new Exception("الصورة أكبر من 2 MB");}in.close();
                String old=currentProfile.optString("avatar_path",""),path=userId+"/"+java.util.UUID.randomUUID().toString()+".img";
                api.uploadAvatar(path,out.toByteArray(),mime,new SupabaseClient.Callback(){
                    @Override public void success(JSONObject saved){try{JSONObject patch=new JSONObject();patch.put("avatar_path",path);api.patch("/rest/v1/profiles?id=eq."+userId,patch,new SupabaseClient.Callback(){
                        @Override public void success(JSONObject r){if(!old.isEmpty())api.deleteAvatar(old,new SupabaseClient.Callback(){@Override public void success(JSONObject x){}@Override public void failure(String ignored){}});runOnUiThread(()->{try{currentProfile.put("avatar_path",path);}catch(Exception ignored){}showProfile(currentMail);toast("تم تحديث الصورة الشخصية");});}
                        @Override public void failure(String e){runOnUiThread(()->toast("تعذر حفظ مسار الصورة: "+e));}
                    });}catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}}
                    @Override public void failure(String e){runOnUiThread(()->toast("تعذر رفع الصورة: "+e));}
                });
            }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
        }).start();
    }
    private EditText inputForList(String hint,String value) {
        EditText e=new EditText(this);e.setHint(hint);e.setText(value);e.setTextColor(MirsalTheme.text);e.setHintTextColor(MirsalTheme.muted);
        e.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);e.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG_RTL);
        e.setPadding(14,10,14,10);e.setBackground(bg(0xFF1D4052));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=10;list.addView(e,p);return e;
    }
    private void registerDevice() {
        String saved=getSharedPreferences("mirsal_ui",MODE_PRIVATE).getString("device_user","");
        if(userId.equals(saved)){
            String deviceId=getSharedPreferences("mirsal_ui",MODE_PRIVATE).getString("device_id","");
            if(!deviceId.isEmpty())try{JSONObject activity=new JSONObject();activity.put("last_active",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(new java.util.Date()));api.patch("/rest/v1/devices?id=eq."+deviceId,activity,new SupabaseClient.Callback(){@Override public void success(JSONObject r){}@Override public void failure(String e){}});}catch(Exception ignored){}
            return;
        }
        try{JSONObject body=new JSONObject();body.put("user_id",userId);body.put("device_name","Android · "+android.os.Build.MODEL);body.put("device_type","android");body.put("push_enabled",false);
            api.post("/rest/v1/devices",body,new SupabaseClient.Callback(){
                @Override public void success(JSONObject r){String deviceId="";JSONArray items=r.optJSONArray("items");if(items!=null&&items.length()>0&&items.optJSONObject(0)!=null)deviceId=items.optJSONObject(0).optString("id","");getSharedPreferences("mirsal_ui",MODE_PRIVATE).edit().putString("device_user",userId).putString("device_id",deviceId).apply();}
                @Override public void failure(String e){android.util.Log.w("Mirsal","Device registration: "+e);}
            });
        }catch(Exception e){android.util.Log.w("Mirsal","Device registration",e);}
    }
    private void showDevices() {
        list.removeAllViews();TextView title=label("الأجهزة المرتبطة",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        settingNote("إدارة سجلات الأجهزة. إزالة سجل جهاز لا تُبطل رمز جلسة Supabase على الجهاز البعيد؛ الإبطال البعيد يحتاج خدمة خادمية آمنة.");
        api.get("/rest/v1/devices?select=id,device_name,device_type,last_active,push_enabled&user_id=eq."+userId+"&order=last_active.desc",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{
                list.removeAllViews();list.addView(title);JSONArray rows=r.optJSONArray("items");
                if(rows==null||rows.length()==0){settingNote("لا توجد أجهزة مسجلة بعد.");return;}
                String current=getSharedPreferences("mirsal_ui",MODE_PRIVATE).getString("device_id","");
                for(int i=0;i<rows.length();i++){JSONObject d=rows.optJSONObject(i);if(d==null)continue;String id=d.optString("id");
                    LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(1);card.setPadding(14,12,14,12);card.setBackground(bg(0xFF1D4052));
                    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;list.addView(card,p);
                    TextView name=label(d.optString("device_name","جهاز Android"),15,MirsalTheme.text);name.setTypeface(null,Typeface.BOLD);card.addView(name);
                    card.addView(label("آخر نشاط: "+d.optString("last_active","غير معروف"),12,MirsalTheme.muted));
                    if(id.equals(current)){card.addView(label("هذا الجهاز",12,MirsalTheme.accentLight));}
                    else{Button revoke=makeButton();revoke.setText("إزالة الجهاز من القائمة");card.addView(revoke,new LinearLayout.LayoutParams(-1,44));revoke.setOnClickListener(v->new AlertDialog.Builder(MainActivity.this) .setTitle("إزالة الجهاز").setMessage("سيُحذف سجل الجهاز من القائمة فقط، ولن تُبطل جلسة الدخول على الجهاز البعيد.").setNegativeButton("إلغاء",null).setPositiveButton("إنهاء",(x,y)->api.delete("/rest/v1/devices?id=eq."+id+"&user_id=eq."+userId,new SupabaseClient.Callback(){@Override public void success(JSONObject z){runOnUiThread(()->showDevices());}@Override public void failure(String e){runOnUiThread(()->toast(e));}})).show());}
                }
                settingAction("العودة إلى الإعدادات",()->showSettings(currentMail));
            });}
            @Override public void failure(String e){runOnUiThread(()->showNotice("تعذر تحميل الأجهزة: "+e));}
        });
    }
    private void blockUser(String targetId) {
        try{JSONObject row=new JSONObject();row.put("blocker_id",userId);row.put("blocked_id",targetId);api.post("/rest/v1/user_blocks",row,new SupabaseClient.Callback(){@Override public void success(JSONObject r){runOnUiThread(()->toast("تم حظر المستخدم"));}@Override public void failure(String e){runOnUiThread(()->toast("تعذر حظر المستخدم: "+e));}});}catch(Exception e){toast(e.getMessage());}
    }
    private void showBlocked() {
        list.removeAllViews();TextView title=label("الأشخاص المحظورون",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        api.get("/rest/v1/user_blocks?select=blocked_id,profiles!user_blocks_blocked_id_fkey(display_name,uid)&blocker_id=eq."+userId,new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{
                list.removeAllViews();list.addView(title);JSONArray rows=r.optJSONArray("items");
                if(rows==null||rows.length()==0){settingNote("لا يوجد أشخاص محظورون.");return;}
                for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row==null)continue;String id=row.optString("blocked_id");JSONObject p=row.optJSONObject("profiles");
                    LinearLayout card=new LinearLayout(MainActivity.this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(12,8,12,8);card.setBackground(bg(0xFF1D4052));
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,58);lp.bottomMargin=7;list.addView(card,lp);
                    JSONObject profile=p==null?new JSONObject():p;TextView name=label(profile.optString("display_name","مستخدم")+"  ·  #"+profile.optString("uid",""),14,MirsalTheme.text);card.addView(name,new LinearLayout.LayoutParams(0,-2,1));
                    Button unblock=makeButton();unblock.setText("إلغاء الحظر");card.addView(unblock);unblock.setOnClickListener(v->api.delete("/rest/v1/user_blocks?blocker_id=eq."+userId+"&blocked_id=eq."+id,new SupabaseClient.Callback(){@Override public void success(JSONObject z){runOnUiThread(()->showBlocked());}@Override public void failure(String e){runOnUiThread(()->toast(e));}}));
                }
                settingAction("العودة إلى الإعدادات",()->showSettings(currentMail));
            });}
            @Override public void failure(String e){runOnUiThread(()->showNotice("تعذر تحميل قائمة الحظر: "+e));}
        });
    }
    private void showSupport() {
        list.removeAllViews();TextView title=label("الدعم الفني",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        settingNote("اكتب مشكلتك وسيتم حفظها كتذكرة دعم مرتبطة بحسابك.");
        EditText message=inputForList("اشرح المشكلة أو الاقتراح", "");message.setSingleLine(false);message.setMinLines(4);message.setGravity(Gravity.TOP|Gravity.RIGHT);
        Button send=makeButton();send.setText("إرسال إلى الدعم");styleButton(send,true);list.addView(send,new LinearLayout.LayoutParams(-1,48));
        send.setOnClickListener(v->{String value=message.getText().toString().trim();if(value.length()<8){toast("اكتب تفاصيل أكثر (8 أحرف على الأقل)");return;}
            try{JSONObject body=new JSONObject();body.put("user_id",userId);body.put("message",value);send.setEnabled(false);
                api.post("/rest/v1/support_tickets",body,new SupabaseClient.Callback(){@Override public void success(JSONObject z){runOnUiThread(()->{toast("تم إرسال طلب الدعم");showSupport();});}@Override public void failure(String e){runOnUiThread(()->{send.setEnabled(true);toast("تعذر إرسال الطلب: "+e);});}});
            }catch(Exception e){toast(e.getMessage());}
        });
        settingHeading("طلباتي السابقة");
        api.get("/rest/v1/support_tickets?select=id,message,reply,status,created_at,replied_at&user_id=eq."+userId+"&order=created_at.desc&limit=30",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{JSONArray rows=r.optJSONArray("items");if(rows==null||rows.length()==0){settingNote("لا توجد طلبات سابقة.");return;}
                for(int i=0;i<rows.length();i++){JSONObject item=rows.optJSONObject(i);if(item==null)continue;LinearLayout card=new LinearLayout(MainActivity.this);card.setOrientation(1);card.setPadding(12,10,12,10);card.setBackground(bg(0xFF1D4052));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=8;list.addView(card,lp);
                    card.addView(label(item.optString("message"),14,MirsalTheme.text));card.addView(label("الحالة: "+item.optString("status"),12,MirsalTheme.muted));if(!item.isNull("reply"))card.addView(label("رد الدعم: "+item.optString("reply"),13,MirsalTheme.accentLight));
                }
            });}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل طلبات الدعم: "+e));}
        });
    }

    private android.widget.ImageView avatarView(String name,String path,int size) {
        android.widget.ImageView avatar=new android.widget.ImageView(this);avatar.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        GradientDrawable bg=new GradientDrawable();bg.setColor(MirsalTheme.accentDark);bg.setShape(GradientDrawable.OVAL);avatar.setBackground(bg);avatar.setImageResource(android.R.drawable.ic_menu_myplaces);avatar.setClipToOutline(true);
        if(path!=null&&!path.isEmpty())api.downloadAvatar(path,new SupabaseClient.BytesCallback(){@Override public void success(byte[] data){runOnUiThread(()->avatar.setImageBitmap(BitmapFactory.decodeByteArray(data,0,data.length)));}@Override public void failure(String e){}});
        return avatar;
    }
    private void loadConversations() {
        if(list==null)return;
        list.removeAllViews();list.addView(label("جاري تحميل المحادثات...",15,MirsalTheme.muted));
        api.get("/rest/v1/conversation_members?select=conversation_id,unread_count,last_message_at,conversations(id,title,type,updated_at,conversation_members(user_id,profiles(display_name,avatar_path)))&user_id=eq."+userId+"&order=last_message_at.desc",new SupabaseClient.Callback(){
            @Override public void success(JSONObject result){runOnUiThread(()->{
                list.removeAllViews();JSONArray rows=result.optJSONArray("items");
                if(rows==null||rows.length()==0){list.addView(label("لا توجد محادثات بعد. ابدأ محادثة من جهات الاتصال.",15,MirsalTheme.muted));return;}
                for(int i=0;i<rows.length();i++){
                    JSONObject row=rows.optJSONObject(i),conv=row==null?null:row.optJSONObject("conversations");if(conv==null)continue;
                    String id=conv.optString("id"),title=conv.optString("title","محادثة");
                    LinearLayout item=new LinearLayout(MainActivity.this);item.setGravity(Gravity.CENTER_VERTICAL);item.setPadding(12,8,12,8);item.setBackground(bg(0xFF1D4052));
                    LinearLayout.LayoutParams itemLp=new LinearLayout.LayoutParams(-1,72);itemLp.bottomMargin=8;list.addView(item,itemLp);
                    String avatarPath="";JSONArray members=conv.optJSONArray("conversation_members");
                    if(members!=null)for(int m=0;m<members.length();m++){JSONObject member=members.optJSONObject(m);if(member!=null&&!userId.equals(member.optString("user_id"))){JSONObject profile=member.optJSONObject("profiles");if(profile!=null)avatarPath=profile.optString("avatar_path","");break;}}
                    item.addView(avatarView(title,avatarPath,48),new LinearLayout.LayoutParams(48,48));
                    LinearLayout details=new LinearLayout(MainActivity.this);details.setOrientation(1);details.setPadding(12,0,10,0);item.addView(details,new LinearLayout.LayoutParams(0,-2,1));
                    TextView name=label(title,15,MirsalTheme.text);name.setTypeface(null,Typeface.BOLD);details.addView(name);
                    String time=row.optString("last_message_at","");details.addView(label(time.isEmpty()?"ابدأ محادثة جديدة":"آخر نشاط · "+time,11,MirsalTheme.muted));
                    int unread=row.optInt("unread_count");if(unread>0){TextView badge=label(unread>99?"99+":String.valueOf(unread),12,Color.WHITE);badge.setGravity(Gravity.CENTER);GradientDrawable badgeBg=new GradientDrawable();badgeBg.setColor(MirsalTheme.accent);badgeBg.setCornerRadius(40);badge.setBackground(badgeBg);item.addView(badge,new LinearLayout.LayoutParams(34,34));}
                    item.setOnClickListener(v->openConversation(id,title));
                }
            });}
            @Override public void failure(String message){runOnUiThread(()->{list.removeAllViews();list.addView(label("تعذر تحميل المحادثات: "+message,14,0xFFFFB0A0));});}
        });
    }
    private void showSearch() {
        list.removeAllViews();selectedGroupMembers.clear();
        TextView title=label("جهات الاتصال",22,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        EditText q=inputForList("ابحث بالمعرّف أو اسم المستخدم","");q.setSingleLine(true);
        Button search=makeButton();search.setText("بحث");styleButton(search,true);list.addView(search,new LinearLayout.LayoutParams(-1,48));
        search.setOnClickListener(v->searchUsers(q.getText().toString().trim()));
        settingNote("يمكنك بدء محادثة مباشرة أو اختيار عدة أشخاص لإنشاء مجموعة مشفّرة.");
    }
    private void searchUsers(String query) {
        if(query.isEmpty()){toast("أدخل معرّف المستخدم أو اسم المستخدم");return;}
        list.removeAllViews();list.addView(label("جاري البحث...",14,MirsalTheme.text));
        String normalized=query.replaceFirst("^@","").toLowerCase(java.util.Locale.ROOT);
        String filter=normalized.matches("[0-9]{5}")?"uid=eq."+normalized:"handle=eq."+android.net.Uri.encode(normalized);
        api.get("/rest/v1/profiles?select=id,uid,handle,display_name,public_key,avatar_path&"+filter+"&limit=20",new SupabaseClient.Callback(){
            @Override public void success(JSONObject result){runOnUiThread(()->{
                list.removeAllViews();JSONArray rows=result.optJSONArray("items");
                if(rows==null||rows.length()==0){list.addView(label("لم يتم العثور على مستخدم.",15,MirsalTheme.muted));return;}
                for(int i=0;i<rows.length();i++){
                    JSONObject p=rows.optJSONObject(i);if(p==null||p.optString("id").equals(userId))continue;
                    String id=p.optString("id"),name=p.optString("display_name"),pub=p.optJSONObject("public_key")==null?"{}":p.optJSONObject("public_key").toString();
                    LinearLayout row=new LinearLayout(MainActivity.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(8,5,8,5);row.setBackground(bg(0xFF1D4052));
                    LinearLayout.LayoutParams rowLp=new LinearLayout.LayoutParams(-1,58);rowLp.bottomMargin=7;list.addView(row,rowLp);
                    row.addView(avatarView(name,p.optString("avatar_path",""),40),new LinearLayout.LayoutParams(40,40));
                    TextView user=label(name+"  ·  #"+p.optString("uid"),14,MirsalTheme.text);user.setPadding(8,0,8,0);row.addView(user,new LinearLayout.LayoutParams(0,-2,1));
                    Button direct=makeButton();direct.setText("محادثة");row.addView(direct,new LinearLayout.LayoutParams(92,44));direct.setOnClickListener(v->createDirect(id,name,pub));
                    Button add=makeButton();add.setText("إضافة");row.addView(add,new LinearLayout.LayoutParams(82,44));
                    add.setOnClickListener(v->{JSONObject found=null;for(JSONObject x:selectedGroupMembers)if(id.equals(x.optString("id")))found=x;
                        if(found==null){try{JSONObject x=new JSONObject();x.put("id",id);x.put("name",name);x.put("public_key",pub);selectedGroupMembers.add(x);add.setText("تم");}catch(Exception ignored){}}
                        else{selectedGroupMembers.remove(found);add.setText("إضافة");}
                        toast("أعضاء المجموعة المختارون: "+selectedGroupMembers.size());
                    });
                }
                Button group=makeButton();group.setText("إنشاء مجموعة بالأعضاء المختارين ("+selectedGroupMembers.size()+")");styleButton(group,true);list.addView(group,new LinearLayout.LayoutParams(-1,48));group.setOnClickListener(v->createGroupDialog());
            });}
            @Override public void failure(String message){runOnUiThread(()->{list.removeAllViews();toast(message);});}
        });
    }
    private void createGroupDialog() {
        if(selectedGroupMembers.size()<2){toast("اختر عضوين على الأقل");return;}
        EditText title=new EditText(this);title.setHint("اسم المجموعة");title.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("مجموعة جديدة").setView(title).setNegativeButton("إلغاء",null).setPositiveButton("إنشاء",(d,w)->{
            String name=title.getText().toString().trim();if(name.length()<2){toast("اسم المجموعة قصير");return;}
            createGroup(name,new ArrayList<>(selectedGroupMembers));
        }).show();
    }
    private void createGroup(String title,ArrayList<JSONObject> selected) {
        try{
            byte[] raw=CryptoManager.randomConversationKey();String cid=java.util.UUID.randomUUID().toString();
            api.get("/rest/v1/profiles?select=public_key&id=eq."+userId,new SupabaseClient.Callback(){
                @Override public void success(JSONObject meRows){try{
                    String mePublic=meRows.getJSONArray("items").getJSONObject(0).getJSONObject("public_key").toString();
                    JSONArray members=new JSONArray();
                    JSONObject own=CryptoManager.wrapConversationKey(raw,privateJwk,mePublic);
                    members.put(new JSONObject().put("user_id",userId).put("wrapped_key",own.getString("ciphertext")).put("wrap_iv",own.getString("iv")));
                    for(JSONObject user:selected){JSONObject wrapped=CryptoManager.wrapConversationKey(raw,privateJwk,user.getString("public_key"));members.put(new JSONObject().put("user_id",user.getString("id")).put("wrapped_key",wrapped.getString("ciphertext")).put("wrap_iv",wrapped.getString("iv")));}
                    JSONObject body=new JSONObject();body.put("p_id",cid);body.put("p_title",title);body.put("p_members",members);
                    api.rpc("create_group",body,new SupabaseClient.Callback(){
                        @Override public void success(JSONObject created){runOnUiThread(()->{selectedGroupMembers.clear();toast("تم إنشاء المجموعة المشفّرة");openConversation(cid,title);});}
                        @Override public void failure(String e){runOnUiThread(()->toast("تعذر إنشاء المجموعة: "+e));}
                    });
                }catch(Exception e){runOnUiThread(()->toast("تعذر تجهيز مفاتيح المجموعة: "+e.getMessage()));}}
                @Override public void failure(String e){runOnUiThread(()->toast(e));}
            });
        }catch(Exception e){toast(e.getMessage());}
    }
    private void createDirect(String otherId,String name,String otherPublic) {
        try{
            byte[] raw=CryptoManager.randomConversationKey();String cid=java.util.UUID.randomUUID().toString();
            api.get("/rest/v1/profiles?select=public_key&id=eq."+userId,new SupabaseClient.Callback(){
                @Override public void success(JSONObject result){try{
                    JSONObject me=result.getJSONArray("items").getJSONObject(0).getJSONObject("public_key");
                    JSONObject own=CryptoManager.wrapConversationKey(raw,privateJwk,me.toString());
                    JSONObject other=CryptoManager.wrapConversationKey(raw,privateJwk,otherPublic);
                    JSONArray members=new JSONArray();
                    members.put(new JSONObject().put("user_id",userId).put("wrapped_key",own.getString("ciphertext")).put("wrap_iv",own.getString("iv")));
                    members.put(new JSONObject().put("user_id",otherId).put("wrapped_key",other.getString("ciphertext")).put("wrap_iv",other.getString("iv")));
                    JSONObject body=new JSONObject();body.put("p_id",cid);body.put("p_title",name);body.put("p_members",members);
                    api.rpc("create_direct",body,new SupabaseClient.Callback(){
                        @Override public void success(JSONObject created){try{JSONObject contact=new JSONObject();contact.put("user_id",userId);contact.put("contact_user_id",otherId);api.post("/rest/v1/contacts",contact,new SupabaseClient.Callback(){@Override public void success(JSONObject saved){runOnUiThread(()->openConversation(cid,name));}@Override public void failure(String ignored){runOnUiThread(()->openConversation(cid,name));}});}catch(Exception ignored){runOnUiThread(()->openConversation(cid,name));}}
                        @Override public void failure(String error){runOnUiThread(()->toast("تعذر إنشاء المحادثة: "+error));}
                    });
                }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}}
                @Override public void failure(String error){runOnUiThread(()->toast(error));}
            });
        }catch(Exception e){toast(e.getMessage());}
    }
    private JSONObject member(String cid,String uid,JSONObject wrapped,String by)throws Exception {
        JSONObject o=new JSONObject();o.put("conversation_id",cid);o.put("user_id",uid);
        o.put("wrapped_key",wrapped.getString("ciphertext"));o.put("wrap_iv",wrapped.getString("iv"));o.put("wrapped_by",by);return o;
    }
    private void openConversation(String id,String title) {
        if(realtime!=null)realtime.close();
        realtime=new RealtimeClient();
        try { JSONObject read=new JSONObject();read.put("unread_count",0);api.patch("/rest/v1/conversation_members?conversation_id=eq."+id+"&user_id=eq."+userId,read,new SupabaseClient.Callback(){@Override public void success(JSONObject r){} @Override public void failure(String e){}}); } catch(Exception ignored) {}
        realtime.connect(id,api.token(),userId,new RealtimeClient.Listener(){
            @Override public void onChange(){runOnUiThread(()->{playNotificationSound();if(currentMessagesView!=null)loadMessages(id,currentMessagesView);});}
            @Override public void onState(String state){}
        });
        activeConversationId=id;activeConversationTitle=title;replyPrefix="";
        list.removeAllViews();
        LinearLayout chatHeader=new LinearLayout(this);chatHeader.setGravity(Gravity.CENTER_VERTICAL);chatHeader.setPadding(4,4,4,8);
        Button back=makeButton();back.setText("رجوع");chatHeader.addView(back,new LinearLayout.LayoutParams(74,44));
        TextView chatTitle=label(title,18,MirsalTheme.text);chatTitle.setTypeface(null,Typeface.BOLD);chatTitle.setGravity(Gravity.CENTER);
        chatHeader.addView(chatTitle,new LinearLayout.LayoutParams(0,48,1));
        Button voice=makeButton();voice.setText("صوت");voice.setEnabled(false);voice.setAlpha(0.45f);voice.setContentDescription("المكالمات الصوتية غير متاحة حتى اكتمال WebRTC وTURN");chatHeader.addView(voice,new LinearLayout.LayoutParams(54,44));
        Button video=makeButton();video.setText("فيديو");video.setEnabled(false);video.setAlpha(0.45f);video.setContentDescription("المكالمات المرئية غير متاحة حتى اكتمال WebRTC وTURN");chatHeader.addView(video,new LinearLayout.LayoutParams(58,44));
        Button info=makeButton();info.setText("معلومات");chatHeader.addView(info,new LinearLayout.LayoutParams(74,44));
        list.addView(chatHeader);back.setOnClickListener(v->{if(realtime!=null)realtime.close();activeConversationId="";loadConversations();});
        info.setOnClickListener(v->showConversationInfo(id,title));
        TextView callNotice=label("المكالمات الصوتية والمرئية غير مفعّلة بعد",10,MirsalTheme.muted);callNotice.setGravity(Gravity.CENTER);list.addView(callNotice,new LinearLayout.LayoutParams(-1,22));
        LinearLayout messages=new LinearLayout(this);messages.setOrientation(1);messages.setPadding(10,12,10,12);messages.setBackground(chatWallpaper());currentMessagesView=messages;
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(messages);
        list.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        composer=inputForList("اكتب رسالة مشفّرة...", "");composer.setSingleLine(true);
        LinearLayout actions=new LinearLayout(this);actions.setGravity(Gravity.CENTER_VERTICAL);
        Button attach=makeButton();attach.setText("مرفق");
        recordButton=makeButton();recordButton.setText("صوت");
        Button send=makeButton();send.setText("إرسال");styleButton(send,true);
        actions.addView(attach,new LinearLayout.LayoutParams(68,48));
        actions.addView(recordButton,new LinearLayout.LayoutParams(64,48));
        actions.addView(composer,new LinearLayout.LayoutParams(0,50,1));
        actions.addView(send,new LinearLayout.LayoutParams(76,48));list.addView(actions);
        attach.setOnClickListener(v->showAttachmentChooser());
        recordButton.setOnClickListener(v->{if(recordingAudio)stopAudioRecording(true);else startAudioRecording();});
        send.setOnClickListener(v->{String value=composer.getText().toString().trim();if(!value.isEmpty()){sendMessage(id,replyPrefix+value);composer.setText("");replyPrefix="";}});
        loadMessages(id,messages);
    }
    private void startAudioRecording() {
        if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},4201);return;
        }
        try{
            audioFile=new java.io.File(getCacheDir(),"mirsal-audio-"+System.currentTimeMillis()+".m4a");
            audioRecorder=new MediaRecorder();audioRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            audioRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);audioRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            audioRecorder.setAudioEncodingBitRate(96000);audioRecorder.setAudioSamplingRate(44100);audioRecorder.setOutputFile(audioFile.getAbsolutePath());
            audioRecorder.prepare();audioRecorder.start();recordingAudio=true;recordButton.setText("إيقاف");
            toast("بدأ التسجيل الصوتي");
        }catch(Exception e){releaseAudioRecorder();toast("تعذر بدء التسجيل: "+e.getMessage());}
    }
    private void stopAudioRecording(boolean send) {
        if(!recordingAudio)return;recordingAudio=false;
        try{audioRecorder.stop();}catch(Exception e){send=false;toast("التسجيل قصير جداً أو غير صالح");}
        releaseAudioRecorder();if(recordButton!=null)recordButton.setText("صوت");
        if(send&&audioFile!=null&&audioFile.exists())publishFileAttachment(Uri.fromFile(audioFile));
        else if(audioFile!=null)audioFile.delete();
    }
    private void releaseAudioRecorder() {
        if(audioRecorder!=null){try{audioRecorder.reset();}catch(Exception ignored){}try{audioRecorder.release();}catch(Exception ignored){}audioRecorder=null;}
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==4201){if(grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED)startAudioRecording();else toast("يلزم السماح بالميكروفون لتسجيل رسالة صوتية");}
    }
    private void playNotificationSound() {
        if(!MirsalTheme.soundEnabled(this))return;
        try{
            ToneGenerator tone=new ToneGenerator(AudioManager.STREAM_NOTIFICATION,55);
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2,130);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(tone::release,260);
        }catch(Exception ignored){}
    }
    private void showAttachmentChooser() {
        new AlertDialog.Builder(this).setTitle("إرسال مرفق").setItems(new String[]{"صورة","ملف أو مستند"},(d,w)->{
            Intent pick=new Intent(Intent.ACTION_GET_CONTENT);pick.addCategory(Intent.CATEGORY_OPENABLE);
            if(w==0){pick.setType("image/*");startActivityForResult(Intent.createChooser(pick,"اختر صورة"),4102);}
            else{pick.setType("*/*");startActivityForResult(Intent.createChooser(pick,"اختر ملفاً"),4105);}
        }).show();
    }
    private String displayName(Uri uri) {
        String name=uri.getLastPathSegment()==null?"attachment":uri.getLastPathSegment();
        if("file".equals(uri.getScheme())){java.io.File file=new java.io.File(uri.getPath());return file.getName();}
        try(android.database.Cursor cursor=getContentResolver().query(uri,null,null,null,null)){
            if(cursor!=null&&cursor.moveToFirst()){int index=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(index>=0)name=cursor.getString(index);}
        }catch(Exception ignored){}return name;
    }
    private void publishFileAttachment(Uri uri) {
        if(activeConversationKey==null||activeConversationId.isEmpty()){toast("افتح المحادثة أولاً");return;}
        new Thread(()->{
            try{
                java.io.InputStream in=getContentResolver().openInputStream(uri);if(in==null)throw new Exception("تعذرت قراءة الملف");
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
                while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>15*1024*1024)throw new Exception("حجم الملف أكبر من 15 MB");}in.close();
                byte[] plain=out.toByteArray();JSONObject encrypted=CryptoManager.encryptBytes(plain,activeConversationKey);
                byte[] cipher=Base64.decode(encrypted.getString("ciphertext"),Base64.NO_WRAP);
                String path=activeConversationId+"/"+userId+"/"+java.util.UUID.randomUUID().toString()+".enc";
                String name=displayName(uri),mime=getContentResolver().getType(uri);if(mime==null&&name.toLowerCase().endsWith(".m4a"))mime="audio/mp4";if(mime==null)mime="application/octet-stream";final String fileMime=mime;
                api.upload(path,cipher,"application/octet-stream",new SupabaseClient.Callback(){
                    @Override public void success(JSONObject upload){try{
                        JSONObject payload=new JSONObject();payload.put("kind","file");payload.put("storage_path",path);payload.put("file_iv",encrypted.getString("iv"));payload.put("file_name",name);payload.put("mime",fileMime);
                        JSONObject outer=CryptoManager.encrypt(payload.toString(),activeConversationKey);
                        JSONObject row=new JSONObject();row.put("conversation_id",activeConversationId);row.put("sender_id",userId);row.put("type",fileMime.startsWith("audio/")?"audio":"file");row.put("ciphertext",outer.getString("ciphertext"));row.put("iv",outer.getString("iv"));
                        api.post("/rest/v1/messages",row,new SupabaseClient.Callback(){@Override public void success(JSONObject r){runOnUiThread(()->{toast("تم إرسال الملف مشفّراً");loadMessages(activeConversationId,currentMessagesView);});}@Override public void failure(String e){runOnUiThread(()->toast("تعذر إرسال الملف: "+e));}});
                    }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}}
                    @Override public void failure(String e){runOnUiThread(()->toast("تعذر رفع الملف: "+e));}
                });
            }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
        }).start();
    }
    private void playAudioAttachment(String path,String iv,String name,String mime,SecretKey key) {
        if(audioPlayer!=null){try{audioPlayer.stop();}catch(Exception ignored){}audioPlayer.release();audioPlayer=null;}
        api.download(path,new SupabaseClient.BytesCallback(){
            @Override public void success(byte[] encrypted){try{
                byte[] plain=CryptoManager.decryptBytes(encrypted,iv,key);java.io.File file=new java.io.File(getCacheDir(),"mirsal-play-"+System.currentTimeMillis()+".m4a");
                try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){out.write(plain);}
                runOnUiThread(()->{try{audioPlayer=new MediaPlayer();audioPlayer.setDataSource(file.getAbsolutePath());audioPlayer.setOnPreparedListener(player->{player.start();toast("تشغيل الرسالة الصوتية");});audioPlayer.setOnCompletionListener(player->{player.release();audioPlayer=null;file.delete();});audioPlayer.setOnErrorListener((player,what,extra)->{player.release();audioPlayer=null;file.delete();toast("تعذر تشغيل التسجيل الصوتي");return true;});audioPlayer.prepareAsync();}catch(Exception e){toast("تعذر تشغيل الصوت: "+e.getMessage());}});
            }catch(Exception e){runOnUiThread(()->toast("تعذر فك الرسالة الصوتية"));}}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تنزيل التسجيل: "+e));}
        });
    }
    private void downloadFileAttachment(String path,String iv,String name,String mime,SecretKey key) {
        api.download(path,new SupabaseClient.BytesCallback(){
            @Override public void success(byte[] encrypted){try{byte[] plain=CryptoManager.decryptBytes(encrypted,iv,key);pendingFileBytes=plain;pendingFileName=name;pendingFileMime=mime;
                runOnUiThread(()->{Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT);create.addCategory(Intent.CATEGORY_OPENABLE);create.setType(mime);create.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(create,4106);});
            }catch(Exception e){runOnUiThread(()->toast("تعذر فك تشفير الملف"));}}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تنزيل الملف: "+e));}
        });
    }
    private void loadMessages(String conversationId,LinearLayout target) {
        target.removeAllViews();target.addView(label("جاري تحميل الرسائل...",13,0xFF9DB5C1));
        api.get("/rest/v1/conversation_members?select=wrapped_key,wrap_iv,wrapped_by&conversation_id=eq."+conversationId+"&user_id=eq."+userId,new SupabaseClient.Callback(){
            @Override public void success(JSONObject memberRows) {
                try {
                    JSONObject member=memberRows.getJSONArray("items").getJSONObject(0);
                    api.get("/rest/v1/profiles?select=public_key&id=eq."+member.getString("wrapped_by"),new SupabaseClient.Callback(){
                        @Override public void success(JSONObject profileRows) {
                            try {
                                String wrapper=profileRows.getJSONArray("items").getJSONObject(0).getJSONObject("public_key").toString();
                                byte[] raw=CryptoManager.unwrapConversationKey(member.getString("wrapped_key"),member.getString("wrap_iv"),privateJwk,wrapper);
                                javax.crypto.SecretKey key=new javax.crypto.spec.SecretKeySpec(raw,"AES");
                                activeConversationKey=key;
                                api.get("/rest/v1/messages?select=id,sender_id,type,ciphertext,iv,status,edited_at,deleted_at,created_at&conversation_id=eq."+conversationId+"&order=created_at.asc&limit=100",new SupabaseClient.Callback(){
                                    @Override public void success(JSONObject messageRows) {
                                        runOnUiThread(()->{
                                            target.removeAllViews();JSONArray rows=messageRows.optJSONArray("items");
                                            if(rows==null||rows.length()==0){target.addView(label("لا توجد رسائل بعد. ابدأ المحادثة.",14,0xFF9DB5C1));return;}
                                            for(int i=0;i<rows.length();i++){
                                                JSONObject m=rows.optJSONObject(i);if(m==null)continue;
                                                try {
                                                    boolean mine=userId.equals(m.optString("sender_id"));
                                                    if(!m.isNull("deleted_at")){
                                                        TextView removed=label("تم حذف هذه الرسالة",12,MirsalTheme.muted);removed.setPadding(12,9,12,9);target.addView(removed);continue;
                                                    }
                                                    String json=CryptoManager.decrypt(m.getString("ciphertext"),m.getString("iv"),key);
                                                    JSONObject payload=new JSONObject(json);
                                                    if("file".equals(payload.optString("kind"))) {
                                                        String fileMimeType=payload.optString("mime","");TextView file=label((fileMimeType.startsWith("audio/")?"رسالة صوتية · ":"ملف · ")+payload.optString("file_name","مرفق")+"\nاضغط لتنزيل المرفق المشفّر",14,MirsalTheme.text);
                                                        file.setPadding(14,12,14,12);file.setBackground(bg(mine?0xFF176B5E:0xFF1D4052));
                                                        file.setOnLongClickListener(v->{showMessageActions(m,mine,key);return true;});
                                                        String path=payload.optString("storage_path"),iv=payload.optString("file_iv"),name=payload.optString("file_name","attachment");
                                                        file.setOnClickListener(v->{if(fileMimeType.startsWith("audio/"))playAudioAttachment(path,iv,name,fileMimeType,key);else downloadFileAttachment(path,iv,name,fileMimeType,key);});
                                                        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.bottomMargin=8;target.addView(file,fp);
                                                    } else if("image".equals(payload.optString("kind"))) {
                                                        TextView imageLabel=label((mine?"أنت: ":"الطرف الآخر: ")+"صورة — اضغط للعرض",14,Color.WHITE);
                                                        imageLabel.setPadding(14,12,14,12);imageLabel.setBackground(bg(mine?0xFF176B5E:0xFF1D4052));
                                                        imageLabel.setOnLongClickListener(v->{showMessageActions(m,mine,key);return true;});
                                                        String objectPath=payload.getString("storage_path"),fileIv=payload.getString("file_iv");
                                                        imageLabel.setOnClickListener(v->api.download(objectPath,new SupabaseClient.BytesCallback(){
                                                            @Override public void success(byte[] encryptedBytes){
                                                                try {
                                                                    byte[] plain=CryptoManager.decryptBytes(encryptedBytes,fileIv,key);
                                                                    runOnUiThread(()->{
                                                                        android.widget.ImageView image=new android.widget.ImageView(MainActivity.this);
                                                                        image.setImageBitmap(BitmapFactory.decodeByteArray(plain,0,plain.length));
                                                                        image.setAdjustViewBounds(true);image.setMaxHeight(520);
                                                                        target.addView(image,new LinearLayout.LayoutParams(-1,-2));
                                                                    });
                                                                }catch(Exception e){runOnUiThread(()->toast("تعذر فك الصورة"));}
                                                            }
                                                            @Override public void failure(String error){runOnUiThread(()->toast(error));}
                                                        }));
                                                        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;target.addView(imageLabel,p);
                                                    } else {
                                                        String body=payload.optString("text","[مرفق]")+(m.isNull("edited_at")?"":"  ·  معدّلة");
                                                        TextView bubble=label((mine?"أنت: ":"الطرف الآخر: ")+body,15,MirsalTheme.text);
                                                        bubble.setPadding(14,12,14,12);bubble.setBackground(bg(mine?0xFF176B5E:0xFF1D4052));
                                                        bubble.setGravity(mine?Gravity.RIGHT:Gravity.LEFT);
                                                        bubble.setOnLongClickListener(v->{showMessageActions(m,mine,key);return true;});
                                                        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;target.addView(bubble,p);
                                                    }
                                                }catch(Exception ignored){}
                                            }
                                        });
                                    }
                                    @Override public void failure(String error){runOnUiThread(()->{target.removeAllViews();target.addView(label("تعذر تحميل الرسائل: "+error,14,0xFFFFB0A0));});}
                                });
                            }catch(Exception e){runOnUiThread(()->toast("تعذر فتح مفتاح المحادثة: "+e.getMessage()));}
                        }
                        @Override public void failure(String error){runOnUiThread(()->toast(error));}
                    });
                }catch(Exception e){runOnUiThread(()->toast("تعذر تحميل مفتاح المحادثة: "+e.getMessage()));}
            }
            @Override public void failure(String error){runOnUiThread(()->toast(error));}
        });
    }
    private android.graphics.drawable.Drawable chatWallpaper() {
        String wp=MirsalTheme.wallpaper(this);
        int[] colors;
        if("aurora".equals(wp))colors=new int[]{0xFF0F766E,0xFF312E81,0xFF0F172A};
        else if("sunset".equals(wp))colors=new int[]{0xFF312E81,0xFF9D174D,0xFF7C2D12};
        else if("mist".equals(wp))colors=new int[]{0xFF475569,0xFF1E293B,0xFF0B1120};
        else return new android.graphics.drawable.ColorDrawable(MirsalTheme.background);
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);
    }
    private void showConversationInfo(String id,String title) {
        api.get("/rest/v1/conversation_members?select=user_id,role,profiles(display_name,uid)&conversation_id=eq."+id,new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{
                StringBuilder details=new StringBuilder(title).append("\n\nالأعضاء:");String otherId="";
                JSONArray rows=r.optJSONArray("items");if(rows!=null)for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row==null)continue;JSONObject p=row.optJSONObject("profiles");details.append("\n• ").append(p==null?"مستخدم":p.optString("display_name","مستخدم")).append("  #").append(p==null?"":p.optString("uid","")).append(" · ").append(row.optString("role","member"));if(!userId.equals(row.optString("user_id")))otherId=row.optString("user_id");}
                final String targetUser=otherId;AlertDialog.Builder dialog=new AlertDialog.Builder(MainActivity.this).setTitle("معلومات المحادثة").setMessage(details.toString()).setPositiveButton("إغلاق",null);
                if(rows!=null&&rows.length()==2&&!targetUser.isEmpty())dialog.setNegativeButton("حظر المستخدم",(d,w)->blockUser(targetUser));dialog.show();
            });}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل معلومات المحادثة: "+e));}
        });
    }
    private void showMessageActions(JSONObject message,boolean mine,SecretKey key) {
        String[] actions=mine?new String[]{"رد","تعديل الرسالة","حذف للجميع"}:new String[]{"رد","إبلاغ عن الرسالة"};
        new AlertDialog.Builder(this).setTitle("خيارات الرسالة").setItems(actions,(dialog,which)->{
            if(which==0){try{JSONObject payload=new JSONObject(CryptoManager.decrypt(message.getString("ciphertext"),message.getString("iv"),key));String text=payload.optString("text","رسالة");replyPrefix="↪ "+text.substring(0,Math.min(70,text.length()))+"\n";if(composer!=null){composer.setText("");composer.setHint("اكتب ردك...");composer.requestFocus();}}catch(Exception e){toast("تعذر تجهيز الرد");}}
            else if(mine&&which==1){try{JSONObject payload=new JSONObject(CryptoManager.decrypt(message.getString("ciphertext"),message.getString("iv"),key));EditText edit=new EditText(this);edit.setText(payload.optString("text",""));new AlertDialog.Builder(this).setTitle("تعديل الرسالة").setView(edit).setNegativeButton("إلغاء",null).setPositiveButton("حفظ",(d,w)->{
                try{JSONObject encrypted=CryptoManager.encrypt(new JSONObject().put("text",edit.getText().toString()).toString(),key);JSONObject patch=new JSONObject();patch.put("ciphertext",encrypted.getString("ciphertext"));patch.put("iv",encrypted.getString("iv"));patch.put("edited_at",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(new java.util.Date()));api.patch("/rest/v1/messages?id=eq."+message.optString("id")+"&sender_id=eq."+userId,patch,new SupabaseClient.Callback(){@Override public void success(JSONObject r){runOnUiThread(()->loadMessages(activeConversationId,currentMessagesView));}@Override public void failure(String e){runOnUiThread(()->toast("تعذر تعديل الرسالة: "+e));}});
                }catch(Exception e){toast(e.getMessage());}
            }).show();}catch(Exception e){toast("تعذر قراءة الرسالة");}}
            else if(mine){new AlertDialog.Builder(this).setTitle("حذف الرسالة").setMessage("هل تريد حذف هذه الرسالة للجميع؟").setNegativeButton("إلغاء",null).setPositiveButton("حذف",(d,w)->{try{JSONObject patch=new JSONObject();patch.put("deleted_at",new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",java.util.Locale.US).format(new java.util.Date()));api.patch("/rest/v1/messages?id=eq."+message.optString("id")+"&sender_id=eq."+userId,patch,new SupabaseClient.Callback(){@Override public void success(JSONObject r){runOnUiThread(()->loadMessages(activeConversationId,currentMessagesView));}@Override public void failure(String e){runOnUiThread(()->toast("تعذر حذف الرسالة: "+e));}});}catch(Exception e){toast(e.getMessage());}}).show();}
            else{try{JSONObject report=new JSONObject();report.put("reporter_id",userId);report.put("target_user_id",message.optString("sender_id"));report.put("message_id",message.optString("id"));report.put("conversation_id",activeConversationId);report.put("reason","other");report.put("note","بلاغ من تطبيق Android");api.post("/rest/v1/reports",report,new SupabaseClient.Callback(){@Override public void success(JSONObject r){runOnUiThread(()->toast("تم إرسال البلاغ للمراجعة"));}@Override public void failure(String e){runOnUiThread(()->toast("تعذر إرسال البلاغ: "+e));}});}catch(Exception e){toast(e.getMessage());}}
        }).show();
    }
    private void sendMessage(String conversationId,String plain) {
        if(plain.trim().isEmpty())return;
        try {
            // The sender unwraps their own copy of the conversation key using the creator's public key.
            api.get("/rest/v1/conversation_members?select=wrapped_key,wrap_iv,wrapped_by&conversation_id=eq."+conversationId+"&user_id=eq."+userId,new SupabaseClient.Callback(){
                @Override public void success(JSONObject rows){
                    try {
                        JSONObject m=rows.getJSONArray("items").getJSONObject(0);
                        api.get("/rest/v1/profiles?select=public_key&id=eq."+m.getString("wrapped_by"),new SupabaseClient.Callback(){
                            @Override public void success(JSONObject p){
                                try {
                                    String pub=p.getJSONArray("items").getJSONObject(0).getJSONObject("public_key").toString();
                                    byte[] raw=CryptoManager.unwrapConversationKey(m.getString("wrapped_key"),m.getString("wrap_iv"),privateJwk,pub);
                                    javax.crypto.SecretKey key=new javax.crypto.spec.SecretKeySpec(raw,"AES");
                                    JSONObject encrypted=CryptoManager.encrypt(new JSONObject().put("text",plain).toString(),key);
                                    JSONObject row=new JSONObject();row.put("conversation_id",conversationId);row.put("sender_id",userId);
                                    row.put("type","text");row.put("ciphertext",encrypted.getString("ciphertext"));row.put("iv",encrypted.getString("iv"));
                                    api.post("/rest/v1/messages",row,new SupabaseClient.Callback(){
                                        @Override public void success(JSONObject saved){runOnUiThread(()->{toast("تم إرسال الرسالة المشفّرة.");openConversation(conversationId,activeConversationTitle.isEmpty()?"المحادثة":activeConversationTitle);});}
                                        @Override public void failure(String error){runOnUiThread(()->toast("تعذر الإرسال: "+error));}
                                    });
                                }catch(Exception e){runOnUiThread(()->toast("تعذر فك مفتاح المحادثة: "+e.getMessage()));}
                            }
                            @Override public void failure(String error){runOnUiThread(()->toast(error));}
                        });
                    }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
                }
                @Override public void failure(String error){runOnUiThread(()->toast(error));}
            });
        }catch(Exception e){toast(e.getMessage());}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        if(requestCode==4103){publishStatusImage(data.getData());return;}
        if(requestCode==4104){publishAvatarImage(data.getData());return;}
        if(requestCode==4105){publishFileAttachment(data.getData());return;}
        if(requestCode==4106){if(pendingFileBytes!=null){try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new Exception("تعذر فتح الملف للحفظ");out.write(pendingFileBytes);pendingFileBytes=null;toast("تم حفظ الملف");}catch(Exception e){toast("تعذر حفظ الملف: "+e.getMessage());}}return;}
        if(requestCode!=4102)return;
        if(activeConversationKey==null||activeConversationId.isEmpty()){toast("افتح المحادثة أولاً");return;}
        Uri uri=data.getData();
        new Thread(()->{
            try {
                java.io.InputStream in=getContentResolver().openInputStream(uri);
                if(in==null)throw new Exception("تعذر قراءة الصورة");
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>15*1024*1024)throw new Exception("حجم الصورة أكبر من 15 MB");}
                in.close();byte[] original=out.toByteArray();
                JSONObject encrypted=CryptoManager.encryptBytes(original,activeConversationKey);
                byte[] cipherBytes=Base64.decode(encrypted.getString("ciphertext"),Base64.NO_WRAP);
                String path=activeConversationId+"/"+userId+"/"+java.util.UUID.randomUUID().toString()+".enc";
                api.upload(path,cipherBytes,"application/octet-stream",new SupabaseClient.Callback(){
                    @Override public void success(JSONObject response){
                        try {
                            JSONObject payload=new JSONObject();payload.put("kind","image");payload.put("storage_path",path);
                            payload.put("file_iv",encrypted.getString("iv"));payload.put("file_name","image");
                            JSONObject outer=CryptoManager.encrypt(payload.toString(),activeConversationKey);
                            JSONObject row=new JSONObject();row.put("conversation_id",activeConversationId);row.put("sender_id",userId);
                            row.put("type","image");row.put("ciphertext",outer.getString("ciphertext"));row.put("iv",outer.getString("iv"));
                            api.post("/rest/v1/messages",row,new SupabaseClient.Callback(){
                                @Override public void success(JSONObject saved){runOnUiThread(()->toast("تم إرسال الصورة المشفّرة."));}
                                @Override public void failure(String error){runOnUiThread(()->toast("تعذر إرسال الصورة: "+error));}
                            });
                        }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
                    }
                    @Override public void failure(String error){runOnUiThread(()->toast("تعذر رفع الصورة: "+error));}
                });
            }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
        }).start();
    }

    private void showNotifications() {
        list.removeAllViews();list.addView(label("الإشعارات",20,Color.WHITE));
        api.get("/rest/v1/notifications?select=id,title,body,is_read,created_at&user_id=eq."+userId+"&order=created_at.desc&limit=50",new SupabaseClient.Callback(){
            @Override public void success(JSONObject result){runOnUiThread(()->{
                list.removeAllViews();JSONArray rows=result.optJSONArray("items");
                if(rows==null||rows.length()==0){list.addView(label("لا توجد إشعارات.",15,0xFFB9D1DC));return;}
                for(int i=0;i<rows.length();i++){
                    JSONObject n=rows.optJSONObject(i);if(n==null)continue;
                    String id=n.optString("id");
                    TextView item=label(n.optString("title")+"\n"+n.optString("body"),15,Color.WHITE);
                    item.setPadding(14,12,14,12);item.setBackground(bg(n.optBoolean("is_read")?0xFF1D4052:0xFF176B5E));
                    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=8;list.addView(item,p);
                    if(!n.optBoolean("is_read"))try{
                        JSONObject read=new JSONObject();read.put("is_read",true);
                        api.patch("/rest/v1/notifications?id=eq."+id,read,new SupabaseClient.Callback(){
                            @Override public void success(JSONObject ignored){}
                            @Override public void failure(String error){}
                        });
                    }catch(Exception ignored){}
                }
            });}
            @Override public void failure(String error){runOnUiThread(()->toast("تعذر تحميل الإشعارات: "+error));}
        });
    }
    private void showStatuses() {
        list.removeAllViews();TextView title=label("الحالات",23,MirsalTheme.text);title.setTypeface(null,Typeface.BOLD);list.addView(title);
        settingNote("شارك تحديثاً نصياً أو صورة تختفي تلقائياً بعد 24 ساعة.");
        EditText text=inputForList("اكتب ما يدور في بالك...","");
        LinearLayout colors=new LinearLayout(this);list.addView(colors,new LinearLayout.LayoutParams(-1,48));
        String[] palette={"#5D14DB","#0F766E","#BE185D","#0369A1","#B45309","#334155"};
        for(String color:palette){TextView dot=label("●",25,android.graphics.Color.parseColor(color));dot.setGravity(Gravity.CENTER);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,48,1);colors.addView(dot,p);dot.setOnClickListener(v->{selectedStatusBg=color;toast("تم اختيار لون الحالة");});}
        LinearLayout publishRow=new LinearLayout(this);list.addView(publishRow,new LinearLayout.LayoutParams(-1,48));
        Button publish=makeButton();publish.setText("نشر نص");styleButton(publish,true);publishRow.addView(publish,new LinearLayout.LayoutParams(0,48,1));
        Button image=makeButton();image.setText("نشر صورة");publishRow.addView(image,new LinearLayout.LayoutParams(0,48,1));
        publish.setOnClickListener(v->{
            String value=text.getText().toString().trim();if(value.isEmpty()){toast("اكتب نص الحالة أولاً");return;}
            try{JSONObject row=new JSONObject();row.put("user_id",userId);row.put("type","text");row.put("text",value);row.put("bg",selectedStatusBg);
                publish.setEnabled(false);api.post("/rest/v1/statuses",row,new SupabaseClient.Callback(){
                    @Override public void success(JSONObject r){runOnUiThread(()->{publish.setEnabled(true);text.setText("");toast("تم نشر الحالة لمدة 24 ساعة");showStatuses();});}
                    @Override public void failure(String e){runOnUiThread(()->{publish.setEnabled(true);toast("تعذر نشر الحالة: "+e);});}
                });
            }catch(Exception e){toast(e.getMessage());}
        });
        image.setOnClickListener(v->{Intent pick=new Intent(Intent.ACTION_GET_CONTENT);pick.setType("image/*");startActivityForResult(Intent.createChooser(pick,"اختر صورة للحالة"),4103);});
        settingHeading("خصوصية الحالة");
        Button privacy=makeButton();privacy.setText("contacts".equals(statusPrivacy)?"تظهر لجهات الاتصال":"مخفية عن الجميع");list.addView(privacy,new LinearLayout.LayoutParams(-1,46));
        privacy.setOnClickListener(v->{String next="contacts".equals(statusPrivacy)?"nobody":"contacts";try{JSONObject p=new JSONObject();p.put("status_privacy",next);api.patch("/rest/v1/profiles?id=eq."+userId,p,new SupabaseClient.Callback(){@Override public void success(JSONObject r){runOnUiThread(()->{statusPrivacy=next;showStatuses();});}@Override public void failure(String e){runOnUiThread(()->toast(e));}});}catch(Exception e){toast(e.getMessage());}});
        settingHeading("الحالات الحديثة");
        loadStatuses();
    }
    private void publishStatusImage(Uri uri) {
        new Thread(()->{
            try{
                String mime=getContentResolver().getType(uri);if(mime==null||!mime.startsWith("image/"))throw new Exception("الملف ليس صورة");
                java.io.InputStream in=getContentResolver().openInputStream(uri);if(in==null)throw new Exception("تعذرت قراءة الصورة");
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[8192];int n;
                while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>8*1024*1024)throw new Exception("حجم الصورة أكبر من 8 MB");}in.close();
                String objectPath=userId+"/"+java.util.UUID.randomUUID().toString()+".img";
                api.uploadStatus(objectPath,out.toByteArray(),mime,new SupabaseClient.Callback(){
                    @Override public void success(JSONObject upload){try{JSONObject row=new JSONObject();row.put("user_id",userId);row.put("type","image");row.put("text","");row.put("bg",selectedStatusBg);row.put("image_path",objectPath);api.post("/rest/v1/statuses",row,new SupabaseClient.Callback(){@Override public void success(JSONObject saved){runOnUiThread(()->{toast("تم نشر الصورة لمدة 24 ساعة");showStatuses();});}@Override public void failure(String e){runOnUiThread(()->toast("تعذر حفظ الحالة: "+e));}});}catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}}
                    @Override public void failure(String e){runOnUiThread(()->toast("تعذر رفع الصورة: "+e));}
                });
            }catch(Exception e){runOnUiThread(()->toast(e.getMessage()));}
        }).start();
    }
    private void openStatus(JSONObject status) {
        String id=status.optString("id");boolean mine=userId.equals(status.optString("user_id"));
        if("image".equals(status.optString("type"))&&!status.optString("image_path").isEmpty()){
            api.downloadStatus(status.optString("image_path"),new SupabaseClient.BytesCallback(){
                @Override public void success(byte[] bytes){runOnUiThread(()->{android.widget.ImageView image=new android.widget.ImageView(MainActivity.this);image.setImageBitmap(BitmapFactory.decodeByteArray(bytes,0,bytes.length));image.setAdjustViewBounds(true);AlertDialog.Builder dialog=new AlertDialog.Builder(MainActivity.this).setView(image).setPositiveButton("إغلاق",null).setNegativeButton(mine?"حذف الحالة":"إبلاغ",(d,w)->{if(mine)deleteStatus(id);else toast("يمكنك الإبلاغ عن محتوى غير مناسب من خلال الدعم الفني");});if(mine)dialog.setNeutralButton("المشاهدات",(d,w)->showStatusViewers(id));dialog.show();});}
                @Override public void failure(String e){runOnUiThread(()->toast("تعذر عرض صورة الحالة: "+e));}
            });
        }else{
            TextView body=label(status.optString("text"),20,MirsalTheme.text);body.setGravity(Gravity.CENTER);body.setPadding(24,50,24,50);
            try{body.setBackgroundColor(android.graphics.Color.parseColor(status.optString("bg","#5D14DB")));}catch(Exception ignored){}
            AlertDialog.Builder dialog=new AlertDialog.Builder(this).setView(body).setPositiveButton("إغلاق",null);
            if(mine){dialog.setNegativeButton("حذف الحالة",(d,w)->deleteStatus(id));dialog.setNeutralButton("المشاهدات",(d,w)->showStatusViewers(id));}
            dialog.show();
        }
        if(!mine)try{JSONObject view=new JSONObject();view.put("status_id",id);view.put("viewer_id",userId);api.post("/rest/v1/status_views",view,new SupabaseClient.Callback(){@Override public void success(JSONObject r){}@Override public void failure(String ignored){}});}catch(Exception ignored){}
    }
    private void showStatusViewers(String id) {
        api.get("/rest/v1/status_views?select=viewer_id,viewed_at,profiles(display_name,uid)&status_id=eq."+id+"&order=viewed_at.desc",new SupabaseClient.Callback(){
            @Override public void success(JSONObject r){runOnUiThread(()->{StringBuilder text=new StringBuilder("مشاهدو الحالة");JSONArray rows=r.optJSONArray("items");if(rows==null||rows.length()==0)text.append("\nلم يشاهدها أحد بعد.");else for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row==null)continue;JSONObject p=row.optJSONObject("profiles");text.append("\n• ").append(p==null?"مستخدم":p.optString("display_name","مستخدم")).append("  #").append(p==null?"":p.optString("uid",""));}new AlertDialog.Builder(MainActivity.this).setTitle("مشاهدو الحالة").setMessage(text.toString()).setPositiveButton("إغلاق",null).show();});}
            @Override public void failure(String e){runOnUiThread(()->toast("تعذر تحميل المشاهدات: "+e));}
        });
    }
    private void deleteStatus(String id) {
        new AlertDialog.Builder(this).setTitle("حذف الحالة").setMessage("هل تريد حذف هذه الحالة؟").setNegativeButton("إلغاء",null).setPositiveButton("حذف",(d,w)->{
            api.get("/rest/v1/statuses?select=image_path&id=eq."+id+"&user_id=eq."+userId,new SupabaseClient.Callback(){
                @Override public void success(JSONObject rows){String imagePath="";JSONArray items=rows.optJSONArray("items");if(items!=null&&items.length()>0)imagePath=items.optJSONObject(0).optString("image_path","");final String object=imagePath;
                    api.delete("/rest/v1/statuses?id=eq."+id+"&user_id=eq."+userId,new SupabaseClient.Callback(){
                        @Override public void success(JSONObject r){if(!object.isEmpty())api.deleteStatus(object,new SupabaseClient.Callback(){@Override public void success(JSONObject x){}@Override public void failure(String ignored){}});runOnUiThread(()->showStatuses());}
                        @Override public void failure(String e){runOnUiThread(()->toast(e));}
                    });
                }
                @Override public void failure(String e){runOnUiThread(()->toast("تعذر قراءة الحالة: "+e));}
            });
        }).show();
    }
    private void loadStatuses() {
        api.get("/rest/v1/statuses?select=id,user_id,type,text,bg,image_path,created_at,expires_at,profiles(display_name,uid)&order=created_at.desc&limit=100",new SupabaseClient.Callback(){
            @Override public void success(JSONObject result){runOnUiThread(()->{
                JSONArray rows=result.optJSONArray("items");
                if(rows==null||rows.length()==0){list.addView(label("لا توجد حالات متاحة حالياً.",14,MirsalTheme.muted));return;}
                for(int i=0;i<rows.length();i++){
                    JSONObject s=rows.optJSONObject(i);if(s==null)continue;JSONObject profile=s.optJSONObject("profiles");
                    String name=profile==null?"مستخدم":profile.optString("display_name","مستخدم");
                    LinearLayout card=new LinearLayout(MainActivity.this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(14,10,14,10);
                    int color=MirsalTheme.surface;try{if(!s.optString("bg").isEmpty())color=android.graphics.Color.parseColor(s.optString("bg"));}catch(Exception ignored){}
                    card.setBackground(bg(0xFF1D4052));
                    LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,64);p.bottomMargin=8;list.addView(card,p);
                    TextView marker=label("●",24,color);card.addView(marker,new LinearLayout.LayoutParams(38,-2));
                    TextView item=label(name+"\n"+("image".equals(s.optString("type"))?"صورة":" "+s.optString("text")),14,MirsalTheme.text);card.addView(item,new LinearLayout.LayoutParams(0,-2,1));
                    TextView kind=label("image".equals(s.optString("type"))?"صورة":"نص",11,MirsalTheme.muted);card.addView(kind);
                    card.setOnClickListener(v->openStatus(s));
                }
            });}
            @Override public void failure(String error){runOnUiThread(()->toast("تعذر تحميل الحالات: "+error));}
        });
    }
    private void showNotice(String text){list.removeAllViews();list.addView(label(text,15,0xFFB9D1DC));}
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
}