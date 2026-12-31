package com.lovi.kitchen;
import android.app.*;import android.content.*;import android.os.*;
public class TimerReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent in){NotificationManager nm=c.getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("timers","Kitchen timers",NotificationManager.IMPORTANCE_HIGH));Intent open=new Intent(c,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);Notification n=new Notification.Builder(c,"timers").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Kitchen timer").setContentText(in.getStringExtra("label")+" is ready!").setContentIntent(pi).setAutoCancel(true).setCategory(Notification.CATEGORY_ALARM).build();try{nm.notify(in.getIntExtra("id",1),n);}catch(SecurityException ignored){}}
}
