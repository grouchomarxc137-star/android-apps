package com.lovissimi.widgets;
import android.appwidget.*;import android.content.*;
public class WidgetPinReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent intent){
  if(!"com.lovissimi.PIN_LIST".equals(intent.getAction()))return;
  int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);String list=intent.getStringExtra("list");
  AppWidgetManager manager=AppWidgetManager.getInstance(c);AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);
  if(info==null||!new ComponentName(c,CustomList.class).equals(info.provider)||!Lists.valid(c,list))return;
  Lists.bind(c,id,list);Groceries.render(c,manager,id,CustomList.class);manager.notifyAppWidgetViewDataChanged(id,R.id.list);
 }
}
