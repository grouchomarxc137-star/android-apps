package com.lovissimi.widgets;
import android.appwidget.*;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

/** Exercise the real Android widget framework and a re-used installed widget layout. */
@RunWith(AndroidJUnit4.class)
public class WidgetRebuildTest{
 @Test public void actualWidgetHostAndUndoGrace()throws Exception{
  WorkspaceRebuildTest.seed();
  Context c=WorkspaceRebuildTest.context();String list=WorkspaceRebuildTest.S,item=WorkspaceRebuildTest.I;
  AppWidgetManager manager=AppWidgetManager.getInstance(c);
  AppWidgetHost host=new AppWidgetHost(c,901);
  int id=host.allocateAppWidgetId();
  try(ActivityScenario<WorkspaceActivity> scenario=ActivityScenario.launch(WorkspaceActivity.class)){
   Bundle size=new Bundle();size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,220);size.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,250);
   assertTrue("Real widget bind on emulator",manager.bindAppWidgetIdIfAllowed(id,new ComponentName(c,CustomList.class),size));
   Lists.bind(c,id,list);
   AtomicReference<AppWidgetHostView> holder=new AtomicReference<>();
   scenario.onActivity(a->{host.startListening();AppWidgetHostView h=host.createView(a,id,manager.getAppWidgetInfo(id));holder.set(h);((FrameLayout)a.web.getParent()).addView(h,new FrameLayout.LayoutParams(-1,500));});
   Groceries.render(c,manager,id,CustomList.class);
   boolean seen=false;
   for(int n=0;n<40&&!seen;n++){AtomicReference<String> label=new AtomicReference<>("");scenario.onActivity(a->{View v=holder.get().findViewById(R.id.title);if(v instanceof TextView)label.set(((TextView)v).getText().toString());});seen=label.get().contains("Shared planning")&&label.get().contains("👥");if(!seen)SystemClock.sleep(250);}
   assertTrue("Real widget host inflated shared title",seen);
   Style.setLoviLayout(c,list,false);Groceries.render(c,manager,id,CustomList.class);
   WidgetPending.toggle(c,list,item,false);
   assertTrue(WidgetPending.pending(c,list,item));assertEquals(1,LoviData.items(c,list,false).size());
   SystemClock.sleep(700);WidgetPending.toggle(c,list,item,true);
   SystemClock.sleep(2400);
   assertFalse(WidgetPending.pending(c,list,item));assertEquals("Undo must retain original task",item,LoviData.items(c,list,false).get(0).optString("id"));
   WidgetPending.toggle(c,list,item,false);assertTrue(WidgetPending.pending(c,list,item));
   boolean complete=false;for(int n=0;n<30;n++){if(LoviData.items(c,list,true).stream().anyMatch(x->item.equals(x.optString("id")))){complete=true;break;}SystemClock.sleep(200);}
   assertTrue("Completion commits after grace period",complete);
   assertFalse(WidgetPending.pending(c,list,item));
   assertTrue("Next repeating occurrence exists",LoviData.items(c,list,false).stream().anyMatch(x->!item.equals(x.optString("id"))));
  }finally{host.stopListening();host.deleteAppWidgetId(id);}
 }
}
