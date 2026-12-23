package app.mirsal.chat;

import android.content.Context;

final class MirsalTheme {
    static int background=0xFF10101B,surface=0xFF1C1B2B,accent=0xFF8B5CF6,accentDark=0xFF6D3BE8;
    static int accentLight=0xFFC4B5FD,text=0xFFF7F5FF,muted=0xFFAAA6BE,stroke=0xFF38334E;
    private static String current="Neon";
    private MirsalTheme(){}
    static void load(Context c){apply(c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).getString("theme","Neon"));}
    static String currentName(){return current;}
    static String[] names(){return new String[]{"Neon","Sky","Nature","Night","Pink","Gold","Pearl"};}
    static int previewAccent(String n){if("Sky".equals(n))return 0xFF38BDF8;if("Nature".equals(n))return 0xFF34D399;if("Night".equals(n))return 0xFF818CF8;if("Pink".equals(n))return 0xFFF472B6;if("Gold".equals(n))return 0xFFFBBF24;if("Pearl".equals(n))return 0xFF64748B;return 0xFF8B5CF6;}
    static void select(Context c,String n){c.getSharedPreferences("mirsal_ui",Context.MODE_PRIVATE).edit().putString("theme",n).apply();apply(n);}
    private static void apply(String n){
        current=n;
        if("Sky".equals(n)){background=0xFF081724;surface=0xFF102A3D;accent=0xFF0EA5E9;accentDark=0xFF0369A1;accentLight=0xFF7DD3FC;text=0xFFF0F9FF;muted=0xFF9CB9CC;stroke=0xFF24445A;}
        else if("Nature".equals(n)){background=0xFF0C1915;surface=0xFF172B22;accent=0xFF10B981;accentDark=0xFF047857;accentLight=0xFF6EE7B7;text=0xFFF0FDF4;muted=0xFFA7BDB0;stroke=0xFF294638;}
        else if("Night".equals(n)){background=0xFF090D1A;surface=0xFF171D32;accent=0xFF6366F1;accentDark=0xFF4338CA;accentLight=0xFFA5B4FC;text=0xFFF5F7FF;muted=0xFFA3ABC4;stroke=0xFF303954;}
        else if("Pink".equals(n)){background=0xFF1C101B;surface=0xFF302033;accent=0xFFEC4899;accentDark=0xFFBE185D;accentLight=0xFFF9A8D4;text=0xFFFFF1F7;muted=0xFFC7A6B8;stroke=0xFF51344A;}
        else if("Gold".equals(n)){background=0xFF19150D;surface=0xFF302719;accent=0xFFD6A83E;accentDark=0xFF9A6B16;accentLight=0xFFF5D98A;text=0xFFFFF9E8;muted=0xFFC5B99A;stroke=0xFF55452B;}
        else if("Pearl".equals(n)){background=0xFFF2F4F8;surface=0xFFFFFFFF;accent=0xFF52647F;accentDark=0xFF34445D;accentLight=0xFF52647F;text=0xFF172033;muted=0xFF657187;stroke=0xFFD9DFE8;}
        else{background=0xFF10101B;surface=0xFF1C1B2B;accent=0xFF8B5CF6;accentDark=0xFF6D3BE8;accentLight=0xFFC4B5FD;text=0xFFF7F5FF;muted=0xFFAAA6BE;stroke=0xFF38334E;}
    }
}