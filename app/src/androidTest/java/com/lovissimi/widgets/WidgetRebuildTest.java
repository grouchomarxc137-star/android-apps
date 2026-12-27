package com.lovissimi.widgets;
import android.app.UiAutomation;
import android.appwidget.*;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

/** Inflate actual Android RemoteViews in both layouts and exercise pending completion. */
@RunWith(AndroidJUnit4.class)
public class WidgetRebuildTest{
 static class TestRows extends Rows{void attach(Context c){attachBaseContext(c);}}
 static String label(View root,int id){View v=root.findViewById(id);assertTrue(v instanceof TextView);return ((TextView)v).getText().toString();}
 static View inflateRow(RemoteViewsService.RemoteViewsFactory rows,WorkspaceActivity a){
  rows.onDataSetChanged();assertTrue(rows.getCount()>0);
  return rows.getViewAt(0).apply(a,new FrameLayout(a));
 }
 @Test public void actualWidgetLayoutsAndUndoGrace()throws Exception{
  WorkspaceRebuildTest.seed();
  Context c=WorkspaceRebuildTest.context();String list=WorkspaceRebuildTest.S,item=WorkspaceRebuildTest.I;
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  TestRows service=new TestRows();service.attach(c);
  RemoteViewsService.RemoteViewsFactory rows=service.onGetViewFactory(new Intent().putExtra("list",list));
  rows.onCreate();
  AppWidgetHost host=new AppWidgetHost(c,901);
  int id=host.allocateAppWidgetId();
  try(ActivityScenario<WorkspaceActivity> scenario=ActivityScenario.launch(WorkspaceActivity.class)){
   Bundle size=new Bundle();size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,220);size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,250);
   ComponentName provider=new ComponentName(c,CustomList.class);
   boolean bound=manager.bindAppWidgetIdIfAllowed(id,provider,size);
   if(!bound){
    UiAutomation ui=InstrumentationRegistry.getInstrumentation().getUiAutomation();
    try{ui.adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET");bound=manager.bindAppWidgetIdIfAllowed(id,provider,size);}catch(RuntimeException ignored){}finally{ui.dropShellPermissionIdentity();}
   }
   if(bound){
    Lists.bind(c,id,list);
    AtomicReference<AppWidgetHostView> holder=new AtomicReference<>();
    scenario.onActivity(a->{host.startListening();AppWidgetHostView h=host.createView(a,id,manager.getAppWidgetInfo(id));holder.set(h);((FrameLayout)a.web.getParent()).addView(h,new FrameLayout.LayoutParams(-1,500));});
    Groceries.render(c,manager,id,CustomList.class);
    boolean seen=false;
    for(int n=0;n<40&&!seen;n++){AtomicReference<String> title=new AtomicReference<>("");scenario.onActivity(a->{View v=holder.get().findViewById(R.id.title);if(v instanceof TextView)title.set(((TextView)v).getText().toString());});seen=title.get().contains("Shared planning")&&title.get().contains("👥");if(!seen)SystemClock.sleep(250);}
    assertTrue("Real widget host inflated shared title",seen);
    android.util.Log.i("LoviWidgetTest","Real host binding passed");
   }else{
    // Some CI images deny third-party launcher binding despite shell grants.
    // Always exercise the actual Android RemoteViews engine as well, below.
    android.util.Log.w("LoviWidgetTest","Emulator denied test host binding; verifying framework RemoteViews directly");
   }
   scenario.onActivity(a->{
    for(boolean lovi:new boolean[]{true,false}){
     RemoteViews widget=Groceries.views(a,id,CustomList.class,list,new WidgetGeometry(220,250,lovi,true),512);
     View v=widget.apply(a,new AppWidgetHostView(a));
     assertTrue(label(v,R.id.title).contains("👥 Shared planning"));
     RemoteViews personal=Groceries.views(a,id,Groceries.class,"groceries",new WidgetGeometry(220,250,lovi,true),512);
     assertFalse(label(personal.apply(a,new AppWidgetHostView(a)),R.id.title).contains("👥"));
    }
    View row=inflateRow(rows,a);assertTrue(label(row,R.id.item_due).contains("↻ Weekly"));
    assertEquals(View.VISIBLE,row.findViewById(R.id.item_star).getVisibility());
    assertEquals("Synthetic repeat",label(row,R.id.item));
   });
   WidgetPending.toggle(c,list,item,false);
   assertTrue(WidgetPending.pending(c,list,item));assertEquals(1,LoviData.items(c,list,false).size());
   scenario.onActivity(a->{View row=inflateRow(rows,a);assertEquals("✓",label(row,R.id.item_check));assertTrue(((TextView)row.findViewById(R.id.item)).getText() instanceof android.text.Spanned);});
   SystemClock.sleep(500);WidgetPending.toggle(c,list,item,true);
   SystemClock.sleep(2500);
   assertFalse(WidgetPending.pending(c,list,item));assertEquals("Undo must retain original task",item,LoviData.items(c,list,false).get(0).optString("id"));
   WidgetPending.toggle(c,list,item,false);assertTrue(WidgetPending.pending(c,list,item));
   SystemClock.sleep(1000);assertTrue("Still reversible after one second",WidgetPending.pending(c,list,item));
   boolean complete=false;for(int n=0;n<30;n++){if(LoviData.items(c,list,true).stream().anyMatch(x->item.equals(x.optString("id")))){complete=true;break;}SystemClock.sleep(200);}
   assertTrue("Completion commits after grace period",complete);
   for(int n=0;n<20&&WidgetPending.pending(c,list,item);n++)SystemClock.sleep(100);
   assertFalse(WidgetPending.pending(c,list,item));
   assertTrue("Next repeating occurrence exists",LoviData.items(c,list,false).stream().anyMatch(x->!item.equals(x.optString("id"))));
  }finally{rows.onDestroy();host.stopListening();if(id>0)host.deleteAppWidgetId(id);}
 }
}
