package com.lovissimi.widgets;

import android.content.Context;
import android.os.SystemClock;
import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

/** Test fixture only. No account data or network requests to the production service. */
@RunWith(AndroidJUnit4.class)
public class WorkspaceStartupTest {
 static final String A="principessa", L="custom_aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", S="custom_bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", I="i_11111111111111111111111111111111", J="i_22222222222222222222222222222222";
 static final String CODE="synthetic-profile-code-test";
 Context c(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
 void seed() throws Exception {
  Context c=c();long now=System.currentTimeMillis();
  JSONObject item=LoviData.obj("id",I,"text","Synthetic groceries","important",true,"dueAt",now+86400000L,"reminders",new JSONArray().put(LoviData.obj("id","i_33333333333333333333333333333333","at",now+86400000L,"to","both")),"assignee","","repeat","weekly","completedAt",0);
  JSONObject completed=LoviData.obj("id",J,"text","Synthetic history","important",false,"dueAt",0,"reminders",new JSONArray(),"repeat","none","completedAt",now-1000L);
  JSONArray lists=new JSONArray().put(LoviData.obj("id",L,"name","Groceries","owner",A,"shared",false,"items",new JSONArray().put(completed))).put(LoviData.obj("id",S,"name","Shared planning","owner","principe","shared",true,"items",new JSONArray().put(item)));
  LoviData.commit(c,LoviData.obj("base",lists,"pending",new JSONArray(),"failed",new JSONArray(),"mapping",LoviData.obj(L,"groceries",S,S),"account",A,"token","","version","fixture","status","Synced","needsAuth",true));
  LoviSync.saveAccessCode(c,A,CODE);
 }
 String js(ActivityScenario<WorkspaceActivity> scenario,String script)throws Exception{
  CountDownLatch latch=new CountDownLatch(1);AtomicReference<String> result=new AtomicReference<>();
  scenario.onActivity(a->{WebView w=a.web;if(w==null){latch.countDown();return;}w.evaluateJavascript(script,v->{result.set(v);latch.countDown();});});
  assertTrue("WebView response",latch.await(5,TimeUnit.SECONDS));return result.get();
 }
 void await(ActivityScenario<WorkspaceActivity> scenario,String script)throws Exception{
  for(int n=0;n<40;n++){if("true".equals(js(scenario,script)))return;SystemClock.sleep(300);}
  fail("Expected WebView state did not appear");
 }
 @Test public void existingLinkedDataWidgetAndInlineCode() throws Exception{
  seed();
  // Native widget generation against existing shared/repeat data, both layouts.
  WidgetGeometry g=new WidgetGeometry(220f,220f,true,true);
  assertNotNull(Groceries.views(c(),5,CustomList.class,S,g,512));
  assertNotNull(Groceries.views(c(),5,CustomList.class,S,new WidgetGeometry(220f,220f,false,false),512));
  assertNotNull(WidgetIcons.tint(c(),R.drawable.widget_repeat,0xffdddddd,12));
  try(ActivityScenario<WorkspaceActivity> scenario=ActivityScenario.launch(WorkspaceActivity.class)){
   await(scenario,"document.querySelector('.page h1')?.textContent==='My lists'");
   await(scenario,"document.body.textContent.includes('Shared planning')");
   AtomicBoolean ready=new AtomicBoolean(false);
   scenario.onActivity(a->ready.set(a.ready&&!a.recovering));
   assertTrue("Native ready handshake",ready.get());
   js(scenario,"document.querySelector('.mobile-top [data-view=settings]').click(); true");
   await(scenario,"!!document.querySelector('.profile-code-row')");
   await(scenario,"document.querySelector('.profile-code-row').textContent.includes('Saved securely')");
   js(scenario,"document.querySelector('[data-action=profile-access]').click(); true");
   await(scenario,"document.querySelector('.profile-code-value').textContent.includes('synthetic-profile-code-test')");
   js(scenario,"document.querySelector('[data-action=profile-hide]').click(); true");
   await(scenario,"!document.querySelector('.profile-code-value').textContent.includes('synthetic-profile-code-test')");
   js(scenario,"document.querySelector('[data-action=theme]').click(); true");
   await(scenario,"document.documentElement.dataset.theme==='light'||document.documentElement.dataset.theme==='dark'");
   // Leave time for the sync poll and scheduled reminder maintenance.
   SystemClock.sleep(10000);
   scenario.onActivity(a->ready.set(a.ready&&!a.recovering));
   assertTrue("Still running after sync maintenance",ready.get());
   assertEquals(2,LoviData.array(LoviData.snapshot(c()),"lists").length());
  }
 }
}
