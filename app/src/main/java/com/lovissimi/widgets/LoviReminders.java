package com.lovissimi.widgets;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.util.*;

final class LoviReminders {
 static final String CHANNEL="lovi_list_reminders",ALARM="com.lovissimi.widgets.LOVI_ALARM",COMPLETE="com.lovissimi.widgets.LOVI_COMPLETE",SNOOZE="com.lovissimi.widgets.LOVI_SNOOZE";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("lovi_reminder_delivery",0);}
 static boolean permitted(Context c){return Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;}
 static String key(JSONObject item,JSONObject rem){return item.optString("id")+"_"+rem.optString("id")+"_"+rem.optLong("at");}
 static long due(Context c,JSONObject item,JSONObject rem){String key=key(item,rem);long snooze=prefs(c).getLong("s_"+key,0);if(snooze>0)return snooze;return prefs(c).contains("d_"+key)?0:rem.optLong("at");}
 static boolean forMe(String actor,JSONObject reminder){return actor.equals("local")||reminder.optString("to").equals(actor)||reminder.optString("to").equals("both");}
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,21240,new Intent(c,LoviReminderReceiver.class).setAction(ALARM),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 static synchronized void plan(Context c){
  AlarmManager alarms=c.getSystemService(AlarmManager.class);if(alarms==null)return;PendingIntent pi=alarm(c);alarms.cancel(pi);
  JSONObject state=LoviData.snapshot(c);String actor=state.optString("actor");long now=System.currentTimeMillis(),next=Long.MAX_VALUE;
  boolean notify=permitted(c);
  for(JSONObject l:LoviData.objects(LoviData.array(state,"lists")))for(JSONObject i:LoviData.objects(LoviData.array(l,"items"))){
   long completed=i.optLong("completedAt");if(completed>0){next=Math.min(next,completed+LoviData.DAY);continue;}
   if(notify)for(JSONObject r:LoviData.objects(LoviData.array(i,"reminders")))if(forMe(actor,r)){long time=due(c,i,r);if(time>0&&time>now-LoviData.DAY)next=Math.min(next,time);}
  }
  if(next==Long.MAX_VALUE)return;long when=Math.max(now+700,next);
  try{if(Build.VERSION.SDK_INT<31||alarms.canScheduleExactAlarms())alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
  catch(SecurityException e){alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
 }
 static void channel(Context c){NotificationManager nm=c.getSystemService(NotificationManager.class);if(nm!=null)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"List reminders",NotificationManager.IMPORTANCE_HIGH));}
 static PendingIntent action(Context c,String action,String list,String item,String key,int nid){
  Intent i=new Intent(c,LoviReminderReceiver.class).setAction(action).setData(Uri.parse("lovi://reminder/"+action+"/"+key)).putExtra("list",list).putExtra("item",item).putExtra("key",key).putExtra("notification",nid);
  return PendingIntent.getBroadcast(c,nid,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static synchronized void deliver(Context c){
  long now=System.currentTimeMillis();boolean removed=LoviData.prune(c);
  if(removed)try{Groceries.refresh(c);}catch(Exception ignored){}
  SharedPreferences p=prefs(c);SharedPreferences.Editor clean=p.edit();for(Map.Entry<String,?> e:p.getAll().entrySet())if(e.getValue() instanceof Long&&(Long)e.getValue()<now-2*LoviData.DAY)clean.remove(e.getKey());clean.apply();
  if(permitted(c)){
   channel(c);NotificationManager nm=c.getSystemService(NotificationManager.class);JSONObject state=LoviData.snapshot(c);String actor=state.optString("actor");
   for(JSONObject l:LoviData.objects(LoviData.array(state,"lists")))for(JSONObject i:LoviData.objects(LoviData.array(l,"items")))if(i.optLong("completedAt")==0)for(JSONObject r:LoviData.objects(LoviData.array(i,"reminders"))){
    if(!forMe(actor,r))continue;long due=due(c,i,r);if(due<=0||due>now||due<=now-LoviData.DAY)continue;String key=key(i,r);int nid=key.hashCode()&0x7fffffff;
    PendingIntent open=PendingIntent.getActivity(c,nid,new Intent(c,WorkspaceActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(i.optString("text")).setContentText(l.optString("name")).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(open)
      .addAction(new Notification.Action.Builder(0,"Complete",action(c,COMPLETE,l.optString("id"),i.optString("id"),key,nid)).build())
      .addAction(new Notification.Action.Builder(0,"Snooze 15 min",action(c,SNOOZE,l.optString("id"),i.optString("id"),key,nid)).build()).build();
    try{nm.notify(nid,n);p.edit().putLong("d_"+key,now).remove("s_"+key).commit();}catch(SecurityException ignored){}
   }
  }
  plan(c);
 }
 static void handle(Context c,Intent intent){
  String action=intent.getAction(),key=intent.getStringExtra("key"),list=intent.getStringExtra("list"),item=intent.getStringExtra("item");
  if(ALARM.equals(action)){deliver(c);return;}
  if(COMPLETE.equals(action)||SNOOZE.equals(action)){
   if(!LoviData.validId(list,"custom")||!LoviData.validId(item,"i")||key==null)return;
   JSONObject l=LoviData.find(LoviData.array(LoviData.snapshot(c),"lists"),list),i=l==null?null:LoviData.find(LoviData.array(l,"items"),item);
   if(i!=null&&i.optLong("completedAt")==0){
    if(COMPLETE.equals(action)){try{LoviData.mutate(c,LoviData.operation("item.complete",list,item,LoviData.obj()));LoviSync.changed(c);}catch(Exception ignored){}}
    else{boolean valid=false;for(JSONObject r:LoviData.objects(LoviData.array(i,"reminders")))if(key.equals(key(i,r)))valid=true;if(valid)prefs(c).edit().putLong("s_"+key,System.currentTimeMillis()+900000).commit();}
   }
   c.getSystemService(NotificationManager.class).cancel(intent.getIntExtra("notification",0));plan(c);return;
  }
  if(Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)||"android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)){deliver(c);LoviSync.schedule(c);LoviSync.kick(c);}
 }
}
