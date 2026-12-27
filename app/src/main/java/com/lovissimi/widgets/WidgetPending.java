package com.lovissimi.widgets;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A widget-only 2.2s grace period. No extra receiver, startup poll or foreground service. */
final class WidgetPending {
 static final String ACTION="com.lovissimi.widgets.WIDGET_COMPLETE_AFTER_GRACE";
 static final long DELAY=2200;
 private static Handler handler;
 private static Runnable wake;
 private static final ExecutorService work=Executors.newSingleThreadExecutor();
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget_pending_v2",0);}
 static String key(String list,String item){return list+"|"+item;}
 static boolean pending(Context c,String list,String item){return prefs(c).getLong(key(list,item),0)>0;}
 static PendingIntent alarm(Context c,boolean create){
  Intent i=new Intent(c,LoviReminderReceiver.class).setAction(ACTION);
  return PendingIntent.getBroadcast(c,21990,i,PendingIntent.FLAG_IMMUTABLE|(create?PendingIntent.FLAG_UPDATE_CURRENT:PendingIntent.FLAG_NO_CREATE));
 }
 static synchronized void schedule(Context context){
  Context c=context.getApplicationContext();
  if(handler!=null&&wake!=null)handler.removeCallbacks(wake);
  long next=Long.MAX_VALUE;
  for(Object v:prefs(c).getAll().values())if(v instanceof Long)next=Math.min(next,(Long)v);
  AlarmManager am=c.getSystemService(AlarmManager.class);
  if(next==Long.MAX_VALUE){wake=null;try{PendingIntent old=alarm(c,false);if(am!=null&&old!=null)am.cancel(old);}catch(RuntimeException ignored){}return;}
  if(handler==null)handler=new Handler(Looper.getMainLooper());
  final long when=Math.max(System.currentTimeMillis()+30,next);
  wake=()->finishDueAsync(c,null);handler.postDelayed(wake,Math.max(30,when-System.currentTimeMillis()));
  try{if(am!=null)am.set(AlarmManager.RTC_WAKEUP,when,alarm(c,true));}catch(RuntimeException ignored){}
 }
 static void recover(Context c){if(!prefs(c).getAll().isEmpty())schedule(c);}
 static void toggle(Context context,String list,String item,boolean undo){
  Context c=context.getApplicationContext();boolean restored=false,changed=false;
  synchronized(WidgetPending.class){
   SharedPreferences p=prefs(c);String k=key(list,item);
   if(p.contains(k)){if(!p.edit().remove(k).commit())throw new IllegalStateException("Could not undo");changed=true;}
   else if(!undo){
    boolean active=false;for(org.json.JSONObject i:LoviData.items(c,list,false))if(item.equals(i.optString("id"))){active=true;break;}
    if(active){if(!p.edit().putLong(k,System.currentTimeMillis()+DELAY).commit())throw new IllegalStateException("Could not save completion");changed=true;}
   }else{
    org.json.JSONObject l=LoviData.list(c,list),i=l==null?null:LoviData.find(LoviData.array(l,"items"),item);
    if(i!=null&&i.optLong("completedAt")>0&&System.currentTimeMillis()-i.optLong("completedAt")<5000L){LoviData.resolve(c,list,item,true);restored=true;}
   }
   schedule(c);
  }
  final boolean sync=restored;
  if(changed||restored)work.execute(()->{try{if(sync)LoviSync.changed(c);else Groceries.refresh(c);}catch(RuntimeException ignored){}});
 }
 static void finishDueAsync(Context context,Runnable done){
  Context c=context.getApplicationContext();
  work.execute(()->{
   try{boolean changed=false,committed=false;
    synchronized(WidgetPending.class){
     SharedPreferences p=prefs(c);long now=System.currentTimeMillis();
     for(Map.Entry<String,?> entry:p.getAll().entrySet()){
      if(!(entry.getValue() instanceof Long)||(Long)entry.getValue()>now)continue;
      String k=entry.getKey();int bar=k.indexOf('|');
      if(bar<1){p.edit().remove(k).commit();continue;}
      try{committed=LoviData.complete(c,k.substring(0,bar),k.substring(bar+1),"")||committed;p.edit().remove(k).commit();changed=true;}
      catch(RuntimeException e){p.edit().putLong(k,now+60000).commit();}
     }
     schedule(c);
    }
    if(committed)LoviSync.changed(c);else if(changed)Groceries.refresh(c);
   }catch(RuntimeException ignored){}finally{if(done!=null)done.run();}
  });
 }
}
