package app.mirsal.chat;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import okhttp3.*;
import java.util.concurrent.TimeUnit;

public final class RealtimeClient {
    public interface Listener { void onChange(); void onState(String state); }
    private final OkHttpClient client=new OkHttpClient.Builder()
        .pingInterval(25,TimeUnit.SECONDS).retryOnConnectionFailure(true).build();
    private final Handler handler=new Handler(Looper.getMainLooper());
    private WebSocket socket;
    private String topic,token,userId;
    private Listener listener;
    private int ref=1;
    private boolean closed=false;
    private final Runnable heartbeat=new Runnable(){@Override public void run(){if(!closed&&socket!=null){try{JSONObject p=new JSONObject();JSONObject packet=new JSONObject();packet.put("topic","phoenix");packet.put("event","heartbeat");packet.put("payload",p);packet.put("ref",String.valueOf(ref++));packet.put("join_ref",JSONObject.NULL);socket.send(packet.toString());}catch(Exception ignored){}handler.postDelayed(this,25000);}}};

    public void connect(String conversationId,String accessToken,String uid,Listener callback) {
        close(); closed=false; token=accessToken;userId=uid;listener=callback;
        topic="realtime:conversation:"+conversationId;
        Request request=new Request.Builder().url(SupabaseClient.URL_BASE.replace("https://","wss://")+
            "/realtime/v1/websocket?apikey="+SupabaseClient.KEY+"&vsn=1.0.0").build();
        socket=client.newWebSocket(request,new WebSocketListener(){
            @Override public void onOpen(WebSocket ws,Response response) {
                try {
                    JSONObject config=new JSONObject();
                    config.put("broadcast",new JSONObject().put("ack",false).put("self",false));
                    config.put("presence",new JSONObject().put("enabled",true).put("key",userId));
                    JSONArray changes=new JSONArray();
                    changes.put(new JSONObject().put("event","INSERT").put("schema","public").put("table","messages")
                        .put("filter","conversation_id=eq."+conversationId));
                    config.put("postgres_changes",changes);config.put("private",false);
                    JSONObject payload=new JSONObject();payload.put("config",config);payload.put("access_token",token);
                    send("phx_join",payload);
                    handler.removeCallbacks(heartbeat);handler.postDelayed(heartbeat,25000);
                    if(listener!=null)listener.onState("connected");
                }catch(Exception e){if(listener!=null)listener.onState("join_error");}
            }
            @Override public void onMessage(WebSocket ws,String text) {
                try {
                    JSONObject packet=new JSONObject(text);
                    String event=packet.optString("event");
                    if("postgres_changes".equals(event)) { if(listener!=null)listener.onChange(); }
                    if("phx_error".equals(event)||"phx_close".equals(event)) { if(listener!=null)listener.onState(event); }
                }catch(Exception ignored){}
            }
            @Override public void onFailure(WebSocket ws,Throwable t,Response response) {
                if(!closed&&listener!=null)listener.onState("disconnected");
            }
            @Override public void onClosed(WebSocket ws,int code,String reason) {
                handler.removeCallbacks(heartbeat);
                if(!closed&&listener!=null)listener.onState("closed");
            }
        });
    }
    private void send(String event,JSONObject payload) {
        if(socket==null)return;
        try {
            String n=String.valueOf(ref++);
            JSONObject packet=new JSONObject();packet.put("topic",topic);packet.put("event",event);
            packet.put("payload",payload);packet.put("ref",n);packet.put("join_ref","1");
            socket.send(packet.toString());
        }catch(Exception ignored){}
    }
    public void close() {
        closed=true;handler.removeCallbacks(heartbeat);
        if(socket!=null){try{socket.close(1000,"leave");}catch(Exception ignored){}socket=null;}
    }
}