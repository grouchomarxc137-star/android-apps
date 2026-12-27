package com.lovissimi.widgets;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.Map;

/** Device-local grace period. No completion or recurrence is committed until the undo window ends. */
final class WidgetUndo {
 static final long DELAY=2200L;
 static final Handler HANDLER=new Handler(Looper.getMainLooper());
 static Runnable wake;
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("widget_undo_v1",0);}
 static String key(String list,String item){return list+"|"+item;}
 static boolean pending(Context c,String list,String item){return prefs(c).getLong(key(list,item),0)>0;}
 static PendingIntent alarm(Context c){return PendingIntent.getBroadcast(c,21990,new Intent(c,WidgetUndoReceiver.class).setAction("com.lovissimi.WIDGET_UNDO"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 static synchronized void schedule(Context context){
  Context c=context.getApplicationContext();if(wake!=null)HANDLER.removeCallbacks(wake);
  long next=Long.MAX_VALUE;for(Object value:prefs(c).getAll().values())if(value instanceof Long)next=Math.min(next,(Long)value);
  AlarmManager am=c.getSystemService(AlarmManager.class);
  if(next==Long.MAX_VALUE){wake=null;if(am!=null)try{PendingIntent old=PendingIntent.getBroadcast(c,21990,new Intent(c,WidgetUndoReceiver.class).setAction("com.lovissimi.WIDGET_UNDO"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_NO_CREATE);if(old!=null)am.cancel(old);}catch(RuntimeException ignored){}return;}
  long delay=Math.max(30,next-System.currentTimeMillis());
  wake=()->{try{finishDue(c);}catch(RuntimeException e){LoviApplication.record(c,e);}};HANDLER.postDelayed(wake,delay);
  // Best-effort durable fallback if Android kills the process before the handler fires.
  if(am!=null){try{am.set(AlarmManager.RTC_WAKEUP,Math.max(System.currentTimeMillis()+100,next),alarm(c));}catch(Exception ignored){}}
 }
 static void toggle(Context context,String list,String item,boolean undo){
  Context c=context.getApplicationContext();boolean commit=false,changed=false;
  synchronized(WidgetUndo.class){
   String k=key(list,item);SharedPreferences p=prefs(c);long at=p.getLong(k,0);
   if(at>0){if(at>System.currentTimeMillis()||undo){p.edit().remove(k).commit();changed=true;}else{commit=LoviData.complete(c,list,item,"");p.edit().remove(k).commit();}}
   else if(!undo){boolean active=false;for(org.json.JSONObject i:LoviData.items(c,list,false))if(item.equals(i.optString("id"))){active=true;break;}if(active){if(!p.edit().putLong(k,System.currentTimeMillis()+DELAY).commit())throw new IllegalStateException("Could not save completion");changed=true;}}
   else{
    // A cached launcher row may receive an undo tap just after its final refresh.
    org.json.JSONObject l=LoviData.list(c,list),i=l==null?null:LoviData.find(LoviData.array(l,"items"),item);
    if(i!=null&&i.optLong("completedAt")>0&&System.currentTimeMillis()-i.optLong("completedAt")<5000L){LoviData.resolve(c,list,item,true);commit=true;}
   }
   schedule(c);
  }
  if(commit)LoviSync.changed(c);else if(changed)Groceries.refresh(c);
 }
 static synchronized boolean flush(Context c){
  boolean changed=false;long now=System.currentTimeMillis();SharedPreferences p=prefs(c);
  for(Map.Entry<String,?> entry:p.getAll().entrySet()){
   if(!(entry.getValue() instanceof Long)||(Long)entry.getValue()>now)continue;
   String k=entry.getKey();int bar=k.indexOf('|');if(bar<1){p.edit().remove(k).commit();continue;}
   String list=k.substring(0,bar),item=k.substring(bar+1);
   try{changed=LoviData.complete(c,list,item,"")||changed;p.edit().remove(k).commit();changed=true;}
   catch(Exception failure){p.edit().putLong(k,now+30000).commit();}
  }
  schedule(c);return changed;
 }
 static void finishDue(Context c){if(flush(c))LoviSync.changed(c);}
}
