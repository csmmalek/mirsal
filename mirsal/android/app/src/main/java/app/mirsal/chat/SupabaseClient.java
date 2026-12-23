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

    public void auth(String email, String password, boolean signup, Callback cb) { auth(email,password,signup,"","",cb); }
    public void auth(String email,String password,boolean signup,String displayName,String handle,Callback cb) {
        new Thread(() -> {
            try {
                JSONObject b = new JSONObject(); b.put("email", email); b.put("password", password);
                if(signup){JSONObject data=new JSONObject();data.put("display_name",displayName);data.put("handle",handle);b.put("data",data);}
                JSONObject result = request("POST", signup ? "/auth/v1/signup" : "/auth/v1/token?grant_type=password", b, null);
                cb.success(result);
            } catch (Exception e) { cb.failure(message(e)); }
        }).start();
    }
    public void verifyOtp(String email,String token,Callback cb) {
        new Thread(() -> {try{JSONObject b=new JSONObject();b.put("email",email);b.put("token",token);b.put("type","signup");cb.success(request("POST","/auth/v1/verify",b,null));}catch(Exception e){cb.failure(message(e));}}).start();
    }
    public void resetPassword(String email,Callback cb) {
        new Thread(() -> {try{JSONObject b=new JSONObject();b.put("email",email);cb.success(request("POST","/auth/v1/recover",b,null));}catch(Exception e){cb.failure(message(e));}}).start();
    }

    public void get(String path, Callback cb) { run("GET",path,null,cb); }
    public void post(String path, JSONObject body, Callback cb) { run("POST",path,body,cb); }
    public void patch(String path, JSONObject body, Callback cb) { run("PATCH",path,body,cb); }
    public void delete(String path, Callback cb) { run("DELETE",path,null,cb); }
    public void rpc(String function,JSONObject body,Callback cb){run("POST","/rest/v1/rpc/"+function,body,cb);}
    public void signOut(Callback cb){run("POST","/auth/v1/logout",new JSONObject(),cb);}

    private void run(String method,String path,JSONObject body,Callback cb) {
        new Thread(() -> {
            try {
                JSONObject result;
                try { result=request(method,path,body,token()); }
                catch(Exception first) {
                    if(!message(first).contains("401")) throw first;
                    String refresh=context.getSharedPreferences(PREF,0).getString("refresh","");
                    if(refresh.isEmpty()) throw first;
                    JSONObject b=new JSONObject();b.put("refresh_token",refresh);
                    JSONObject renewed=request("POST","/auth/v1/token?grant_type=refresh_token",b,null);
                    save(renewed);
                    result=request(method,path,body,token());
                }
                cb.success(result);
            } catch (Exception e) { cb.failure(message(e)); }
        }).start();
    }

    private String message(Exception e) { return e.getMessage()==null ? "تعذر الاتصال بالخادم" : e.getMessage(); }

    private JSONObject request(String method,String path,JSONObject body,String access) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(URL_BASE+path).openConnection();
        c.setRequestMethod(method); c.setConnectTimeout(15000); c.setReadTimeout(20000);
        c.setRequestProperty("apikey",KEY); c.setRequestProperty("Accept","application/json");
        c.setRequestProperty("Content-Type","application/json");
        if("POST".equals(method)||"PATCH".equals(method)) c.setRequestProperty("Prefer",path.contains("on_conflict")?"resolution=merge-duplicates,return=representation":"return=representation");
        if(access!=null && !access.isEmpty()) c.setRequestProperty("Authorization","Bearer "+access);
        if(body!=null) {
            c.setDoOutput(true);
            try(OutputStream out=c.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        }
        int status=c.getResponseCode();
        InputStream in=status>=200 && status<300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder data=new StringBuilder();
        if(in!=null) try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))) {
            String line; while((line=reader.readLine())!=null) data.append(line);
        }
        c.disconnect();
        String raw=data.toString();
        if(status<200 || status>=300) {
            String msg="خطأ "+status;
            try { JSONObject err=new JSONObject(raw); msg=err.optString("msg",err.optString("message",err.optString("error_description",err.optString("error",msg)))); } catch(Exception ignored) {}
            throw new Exception(status+": "+msg);
        }
        if(raw.startsWith("[")) { JSONObject wrapper=new JSONObject(); wrapper.put("items",new org.json.JSONArray(raw)); return wrapper; }
        return raw.isEmpty()?new JSONObject():new JSONObject(raw);
    }

    public interface BytesCallback { void success(byte[] data); void failure(String message); }

    public void upload(String objectPath,byte[] bytes,String mime,Callback cb) {
        new Thread(() -> {
            HttpURLConnection c=null;
            try {
                String encoded=android.net.Uri.encode(objectPath,"/");
                c=(HttpURLConnection)new URL(URL_BASE+"/storage/v1/object/mirsal-media/"+encoded).openConnection();
                c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(30000);
                c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+token());
                c.setRequestProperty("Content-Type",mime);c.setRequestProperty("x-upsert","false");c.setDoOutput(true);
                try(OutputStream out=c.getOutputStream()){out.write(bytes);}
                int status=c.getResponseCode();
                InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                StringBuilder response=new StringBuilder();
                if(in!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
                    String line;while((line=reader.readLine())!=null)response.append(line);
                }
                if(status<200||status>=300)throw new Exception(status+": "+response);
                cb.success(response.length()==0?new JSONObject():new JSONObject(response.toString()));
            }catch(Exception e){cb.failure(message(e));}
            finally{if(c!=null)c.disconnect();}
        }).start();
    }

    public void uploadAvatar(String objectPath,byte[] bytes,String mime,Callback cb) {
        transferObject("POST","mirsal-avatars",objectPath,bytes,mime,cb,null);
    }
    public void downloadAvatar(String objectPath,BytesCallback cb) {
        transferObject("GET","mirsal-avatars",objectPath,null,null,null,cb);
    }
    public void deleteAvatar(String objectPath,Callback cb) {
        transferObject("DELETE","mirsal-avatars",objectPath,null,null,cb,null);
    }
    public void uploadStatus(String objectPath,byte[] bytes,String mime,Callback cb) {
        transferObject("POST","mirsal-statuses",objectPath,bytes,mime,cb,null);
    }
    public void downloadStatus(String objectPath,BytesCallback cb) {
        transferObject("GET","mirsal-statuses",objectPath,null,null,null,cb);
    }
    public void deleteStatus(String objectPath,Callback cb) {
        transferObject("DELETE","mirsal-statuses",objectPath,null,null,cb,null);
    }
    private void transferObject(String method,String bucket,String objectPath,byte[] bytes,String mime,Callback callback,BytesCallback bytesCallback) {
        new Thread(() -> {
            HttpURLConnection c=null;
            try {
                String encoded=android.net.Uri.encode(objectPath,"/");
                c=(HttpURLConnection)new URL(URL_BASE+"/storage/v1/object/"+("GET".equals(method)?"authenticated/":"")+bucket+"/"+encoded).openConnection();
                c.setRequestMethod(method);c.setConnectTimeout(20000);c.setReadTimeout(30000);
                c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+token());
                if("POST".equals(method)){c.setRequestProperty("Content-Type",mime);c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(bytes);}}
                int status=c.getResponseCode();InputStream in=status>=200&&status<300?c.getInputStream():c.getErrorStream();
                if(status<200||status>=300){StringBuilder error=new StringBuilder();if(in!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)error.append(line);}throw new Exception(status+": "+error);}
                if("GET".equals(method)){try(InputStream stream=in;java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while((n=stream.read(buffer))!=-1)out.write(buffer,0,n);bytesCallback.success(out.toByteArray());}}
                else {String response=in==null?"":readStream(in);callback.success(response.trim().isEmpty()?new JSONObject():new JSONObject(response));}
            }catch(Exception e){if(bytesCallback!=null)bytesCallback.failure(message(e));else if(callback!=null)callback.failure(message(e));}
            finally{if(c!=null)c.disconnect();}
        }).start();
    }
    private String readStream(InputStream in)throws Exception{
        StringBuilder out=new StringBuilder();try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)out.append(line);}return out.toString();
    }

    public void download(String objectPath,BytesCallback cb) {
        new Thread(() -> {
            HttpURLConnection c=null;
            try {
                String encoded=android.net.Uri.encode(objectPath,"/");
                c=(HttpURLConnection)new URL(URL_BASE+"/storage/v1/object/authenticated/mirsal-media/"+encoded).openConnection();
                c.setRequestMethod("GET");c.setConnectTimeout(20000);c.setReadTimeout(30000);
                c.setRequestProperty("apikey",KEY);c.setRequestProperty("Authorization","Bearer "+token());
                int status=c.getResponseCode();
                if(status<200||status>=300)throw new Exception(status+": تعذر تنزيل المرفق");
                try(InputStream in=c.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
                    byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                    cb.success(out.toByteArray());
                }
            }catch(Exception e){cb.failure(message(e));}
            finally{if(c!=null)c.disconnect();}
        }).start();
    }

    public void save(JSONObject data) throws Exception {
        context.getSharedPreferences(PREF,0).edit().putString("access",data.getString("access_token"))
            .putString("refresh",data.optString("refresh_token","")).apply();
    }
    public String token() { return context.getSharedPreferences(PREF,0).getString("access",""); }
    public boolean hasSession() { return !token().isEmpty(); }
    public void clear() { context.getSharedPreferences(PREF,0).edit().clear().apply(); }
}