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
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class WorkspaceRebuildTest{
 static final String A="principessa",L="custom_aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",S="custom_bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",I="i_11111111111111111111111111111111",CODE="synthetic-profile-code-test";
 static Context context(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
 static void seed()throws Exception{
  Context c=context();long now=System.currentTimeMillis();
  JSONObject item=LoviData.obj("id",I,"text","Synthetic repeat","important",true,"dueAt",now+86400000L,"reminders",new JSONArray().put(LoviData.obj("id","i_33333333333333333333333333333333","at",now+86400000L,"to","both")),"assignee","","repeat","weekly","completedAt",0);
  JSONArray lists=new JSONArray().put(LoviData.obj("id",L,"name","Groceries","owner",A,"shared",false,"items",new JSONArray())).put(LoviData.obj("id",S,"name","Shared planning","owner","principe","shared",true,"items",new JSONArray().put(item)));
  LoviData.commit(c,LoviData.obj("base",lists,"pending",new JSONArray(),"failed",new JSONArray(),"mapping",LoviData.obj(L,"groceries",S,S),"account",A,"token","","version","fixture","status","Synced","needsAuth",true));
  LoviSync.saveAccessCode(c,A,CODE);
 }
 static String js(ActivityScenario<WorkspaceActivity> scenario,String script)throws Exception{
  CountDownLatch latch=new CountDownLatch(1);AtomicReference<String> result=new AtomicReference<>();
  scenario.onActivity(a->{WebView w=a.web;if(w==null){latch.countDown();return;}w.evaluateJavascript(script,v->{result.set(v);latch.countDown();});});
  assertTrue(latch.await(5,TimeUnit.SECONDS));return result.get();
 }
 static void await(ActivityScenario<WorkspaceActivity> scenario,String script)throws Exception{
  for(int n=0;n<40;n++){if("true".equals(js(scenario,script)))return;SystemClock.sleep(300);}
  fail("Expected WebView state did not appear");
 }
 @Test public void stableStartupAndLazyInlineCode()throws Exception{
  seed();
  try(ActivityScenario<WorkspaceActivity> scenario=ActivityScenario.launch(WorkspaceActivity.class)){
   await(scenario,"document.querySelector('.page h1')?.textContent==='My lists'&&document.body.textContent.includes('Shared planning')");
   scenario.onActivity(a->assertNull("Profile bridge must not be constructed at startup",a.profileCodeBridge));
   js(scenario,"document.querySelector('.mobile-top [data-view=settings]').click(); true");
   await(scenario,"!!document.querySelector('.profile-code-row')");
   js(scenario,"document.querySelector('[data-action=profile-access]').click(); true");
   await(scenario,"document.querySelector('.profile-code-value').textContent.includes('synthetic-profile-code-test')");
   js(scenario,"document.querySelector('[data-action=profile-hide]').click(); true");
   await(scenario,"!document.querySelector('.profile-code-value').textContent.includes('synthetic-profile-code-test')");
   js(scenario,"document.querySelector('[data-action=theme]').click(); true");
   await(scenario,"document.querySelector('.page h1')?.textContent==='Settings'");
   SystemClock.sleep(8000);
   assertEquals("true",js(scenario,"document.querySelector('.page h1')?.textContent==='Settings'"));
  }
 }
}
