package app.mirsal.chat;

import android.content.Context;

final class MirsalTheme {
    static int background=0xFF0F0B1F,surface=0xFF161030,surfaceAlt=0xFF1E1742;
    static int accent=0xFF5D14DB,accentDark=0xFF4D11B6,accentLight=0xFFC4B5FD;
    static int text=0xFFF7F5FF,muted=0xFFAAA6BE,stroke=0xFF38334E;
    private static String current="neon";
    static String buttonStyle="glass";
    static String mode="dark";
    private static boolean systemDark=true;
    static int fontScale=1;
    private MirsalTheme(){}
    static void load(Context c){
        android.content.SharedPreferences p=c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE);
        buttonStyle=p.getString("button_style","glass");mode=p.getString("theme_mode","dark");fontScale=p.getInt("font_scale",1);
        systemDark=(c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;
        apply(p.getString("theme","neon"));
    }
    static String currentName(){return current;}
    static String[] names(){return new String[]{"neon","sky","nature","night","pink","gold","pearl"};}
    static String displayName(String id){
        if("sky".equals(id))return "السماء";if("nature".equals(id))return "الطبيعة";
        if("night".equals(id))return "الليلي";if("pink".equals(id))return "الوردي";
        if("gold".equals(id))return "الذهبي";if("pearl".equals(id))return "لؤلؤ";
        return "نيون";
    }
    static int previewAccent(String n){
        if("sky".equals(n))return 0xFF1267DE;if("nature".equals(n))return 0xFF30C07D;
        if("night".equals(n))return 0xFF3648BA;if("pink".equals(n))return 0xFFD51A78;
        if("gold".equals(n))return 0xFFE1A20E;if("pearl".equals(n))return 0xFF0F766E;
        return 0xFF5D14DB;
    }
    static void select(Context c,String n){c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putString("theme",n).apply();apply(n);}
    static void selectButtonStyle(Context c,String s){buttonStyle=s;c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putString("button_style",s).apply();}
    static void selectMode(Context c,String s){mode=s;systemDark=(c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putString("theme_mode",s).apply();apply(current);}
    static boolean isLightMode(){return "light".equals(mode)||("auto".equals(mode)&&!systemDark);}
    static void selectWallpaper(Context c,String s){c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putString("wallpaper",s).apply();}
    static String wallpaper(Context c){return c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).getString("wallpaper","default");}
    static boolean soundEnabled(Context c){return c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).getBoolean("sound",true);}
    static void setSoundEnabled(Context c,boolean v){c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putBoolean("sound",v).apply();}
    static void selectFontScale(Context c,int s){fontScale=s;c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putInt("font_scale",s).apply();}
    private static void apply(String n){
        current=n;
        if("sky".equals(n)){background=0xFF08101F;surface=0xFF0E1A33;surfaceAlt=0xFF14244A;accent=0xFF1267DE;accentDark=0xFF0F55B8;accentLight=0xFFBFDBFE;text=0xFFF3F7FF;muted=0xFF9DB1CF;stroke=0xFF263B62;}
        else if("nature".equals(n)){background=0xFF07140F;surface=0xFF0D1F17;surfaceAlt=0xFF142D22;accent=0xFF30C07D;accentDark=0xFF289F67;accentLight=0xFF95E4BF;text=0xFFF0FBF5;muted=0xFFA3BCAE;stroke=0xFF294638;}
        else if("night".equals(n)){background=0xFF070912;surface=0xFF0D1020;surfaceAlt=0xFF141932;accent=0xFF3648BA;accentDark=0xFF2D3B9A;accentLight=0xFFC0C6ED;text=0xFFF5F7FF;muted=0xFFA3ABC4;stroke=0xFF303954;}
        else if("pink".equals(n)){background=0xFF1A0B15;surface=0xFF251020;surfaceAlt=0xFF33172C;accent=0xFFD51A78;accentDark=0xFFB11663;accentLight=0xFFF6B6D6;text=0xFFFFF1F7;muted=0xFFC7A6B8;stroke=0xFF51344A;}
        else if("gold".equals(n)){background=0xFF14100A;surface=0xFF1E170D;surfaceAlt=0xFF2B2113;accent=0xFFE1A20E;accentDark=0xFFBB860C;accentLight=0xFFF7D482;text=0xFFFFF9E8;muted=0xFFC5B99A;stroke=0xFF55452B;}
        else if("pearl".equals(n)){background=0xFFF0FDFA;surface=0xFFFFFFFF;surfaceAlt=0xFFCCFBF1;accent=0xFF0F766E;accentDark=0xFF115E59;accentLight=0xFF0F766E;text=0xFF134E4A;muted=0xFF557A76;stroke=0xFFD3E8E4;}
        else{background=0xFF0F0B1F;surface=0xFF161030;surfaceAlt=0xFF1E1742;accent=0xFF5D14DB;accentDark=0xFF4D11B6;accentLight=0xFFC4B5FD;text=0xFFF7F5FF;muted=0xFFAAA6BE;stroke=0xFF38334E;}
        if(isLightMode()){
            background=0xFFF4F6FB;surface=0xFFFFFFFF;surfaceAlt=0xFFE8ECF5;
            text=0xFF182033;muted=0xFF657187;stroke=0xFFDDE3ED;
        }else if(("dark".equals(mode)||("auto".equals(mode)&&systemDark))&&"pearl".equals(n)){
            background=0xFF0B1720;surface=0xFF13232D;surfaceAlt=0xFF1B3340;
            accent=0xFF2CB9A5;accentDark=0xFF167E73;accentLight=0xFF8CE5D8;
            text=0xFFF0FDFA;muted=0xFFA1B9B7;stroke=0xFF2A474D;
        }
    }
}