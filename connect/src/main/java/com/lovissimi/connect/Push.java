package com.lovissimi.connect;
import android.app.*;import android.content.*;import android.os.*;import com.google.firebase.messaging.*;import java.util.Map;
public class Push extends FirebaseMessagingService {
 static void registerToken(Context c,String token){new Thread(()->{try{if(Api.linked(c)){Api.call(c,"/push",Api.obj("token",token));Api.prefs(c).edit().putBoolean("push_registered",true).apply();}}catch(Exception e){Api.prefs(c).edit().putBoolean("push_registered",false).apply();}}).start();}
 @Override public void onNewToken(String token){registerToken(this,token);}
 @Override public void onMessageReceived(RemoteMessage msg){if(!Api.linked(this))return;Map<String,String> d=msg.getData();String kind=d.get("kind"),id=d.get("id");if(kind==null||id==null)return;
  if(kind.equals("ring")&&!Api.prefs(this).getBoolean("allow_ring",false))return;if((kind.equals("nudge")||kind.equals("love"))&&!Api.prefs(this).getBoolean("allow_nudge",true))return;
  String channel=kind.equals("ring")?"ring":kind.equals("nudge")||kind.equals("love")?"nudge":"drops";
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
  String text=kind.equals("ring")?"Your partner is ringing you":kind.equals("nudge")?"A little nudge from your partner":kind.equals("love")?"A little love from your partner":"Your partner sent a drop";
  Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
  PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  Notification n=new Notification.Builder(this,channel).setSmallIcon(R.drawable.lovi).setContentTitle("Lovi Connect ♡").setContentText(text).setColor(0xffE8893A).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).build();
  getSystemService(NotificationManager.class).notify(id.hashCode(),n);
 }
}
