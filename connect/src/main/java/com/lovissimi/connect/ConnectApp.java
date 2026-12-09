package com.lovissimi.connect;
import android.app.*;import android.content.*;import android.media.*;import android.net.Uri;import android.os.*;import com.google.firebase.*;import com.google.firebase.messaging.*;import org.json.*;
public class ConnectApp extends Application {
 public void onCreate(){super.onCreate();channels(this);init(this);}
 static void channels(Context c){NotificationManager n=c.getSystemService(NotificationManager.class);
  NotificationChannel ring=new NotificationChannel("ring","Partner ring",NotificationManager.IMPORTANCE_HIGH);ring.setDescription("Audible partner alerts; you control sound and silent mode");ring.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build());ring.enableVibration(true);n.createNotificationChannel(ring);
  NotificationChannel nudge=new NotificationChannel("nudge","Nudges and love",NotificationManager.IMPORTANCE_HIGH);nudge.setSound(null,null);nudge.enableVibration(true);nudge.setVibrationPattern(new long[]{0,150,90,150});n.createNotificationChannel(nudge);
  NotificationChannel drops=new NotificationChannel("drops","Shared drops",NotificationManager.IMPORTANCE_DEFAULT);n.createNotificationChannel(drops);
 }
 static boolean init(Context c){try{if(!FirebaseApp.getApps(c).isEmpty())return true;String raw=Api.prefs(c).getString("firebase","");if(raw.isEmpty())return false;JSONObject j=new JSONObject(raw);FirebaseOptions opts=new FirebaseOptions.Builder().setApplicationId(j.getString("appId")).setApiKey(j.getString("apiKey")).setProjectId(j.getString("projectId")).setGcmSenderId(j.getString("senderId")).build();FirebaseApp.initializeApp(c,opts);return true;}catch(Exception e){return false;}}
 static void register(Context c){if(!Api.linked(c)||!init(c))return;FirebaseMessaging.getInstance().getToken().addOnSuccessListener(t->Push.registerToken(c,t));}
}
