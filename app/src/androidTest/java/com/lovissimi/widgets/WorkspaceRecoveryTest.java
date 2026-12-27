package com.lovissimi.widgets;

import android.content.Context;
import android.os.SystemClock;
import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.json.JSONObject;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

/** Read, do not overwrite, the fixture created by the newer app before the upgrade. */
@RunWith(AndroidJUnit4.class)
public class WorkspaceRecoveryTest {
 String js(ActivityScenario<WorkspaceActivity> scenario,String script)throws Exception{
  CountDownLatch latch=new CountDownLatch(1);AtomicReference<String> result=new AtomicReference<>();
  scenario.onActivity(a->{WebView w=a.web;if(w==null){latch.countDown();return;}w.evaluateJavascript(script,v->{result.set(v);latch.countDown();});});
  assertTrue("WebView response",latch.await(5,TimeUnit.SECONDS));return result.get();
 }
 @Test public void existingProfileSurvivesActualReplacement() throws Exception{
  Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
  JSONObject state=LoviData.snapshot(c);
  assertEquals("principessa",state.optString("actor"));
  assertEquals(2,LoviData.array(state,"lists").length());
  assertTrue(c.getSharedPreferences("lovi_private_access_v1",0).contains("code"));
  try(ActivityScenario<WorkspaceActivity> scenario=ActivityScenario.launch(WorkspaceActivity.class)){
   boolean ready=false;
   for(int n=0;n<40;n++){if("true".equals(js(scenario,"document.querySelector('.page h1')?.textContent==='My lists'&&document.body.textContent.includes('Shared planning')"))){ready=true;break;}SystemClock.sleep(300);}
   assertTrue("Restored interface opened with newer-version data",ready);
   js(scenario,"document.querySelector('.mobile-top [data-view=settings]').click(); true");
   assertEquals("true",js(scenario,"document.body.textContent.includes('Updates')"));
   SystemClock.sleep(8000);
   assertEquals("true",js(scenario,"document.body.textContent.includes('Updates')"));
   assertEquals(2,LoviData.array(LoviData.snapshot(c),"lists").length());
  }
 }
}
