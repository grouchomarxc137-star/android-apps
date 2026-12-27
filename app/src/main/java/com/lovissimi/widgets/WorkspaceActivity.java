package com.lovissimi.widgets;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

/** The same bundled interface as the webapp, with a constrained native bridge for offline data. */
public class WorkspaceActivity extends Activity {
 static final String ORIGIN="https://lovi.local";
 static final Map<String,String> ASSETS=new HashMap<>();
 static {ASSETS.put("/","text/html");ASSETS.put("/index.html","text/html");ASSETS.put("/app.mjs","text/javascript");ASSETS.put("/model.mjs","text/javascript");ASSETS.put("/style.css","text/css");ASSETS.put("/icon.svg","image/svg+xml");ASSETS.put("/manifest.webmanifest","application/manifest+json");}
 WebView web;Handler handler=new Handler(Looper.getMainLooper());boolean foreground;
 final Runnable poll=new Runnable(){public void run(){if(!foreground)return;LoviSync.kick(WorkspaceActivity.this);handler.postDelayed(this,8000);}};
 @Override public void onCreate(Bundle b){
  super.onCreate(b);getWindow().setStatusBarColor(0xff151716);getWindow().setNavigationBarColor(0xff151716);
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(0xff151716);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(in.left,in.top,in.right,in.bottom);}else v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  web=new WebView(this);web.setBackgroundColor(0xff151716);web.setOverScrollMode(View.OVER_SCROLL_NEVER);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);
  web.addJavascriptInterface(new Bridge(),"LoviNative");
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !allowed(r.getUrl());}
   @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
    Uri u=r.getUrl();String path=u.getPath();if(!allowed(u)||!"GET".equals(r.getMethod()))return blocked();
    try{String file=path.equals("/")?"index.html":path.substring(1);return new WebResourceResponse(ASSETS.get(path),"UTF-8",200,"OK",Collections.singletonMap("Cache-Control","no-store"),getAssets().open(file));}catch(Exception e){return blocked();}
   }
  });
  web.setWebChromeClient(new WebChromeClient());root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);root.requestApplyInsets();
  web.loadUrl(ORIGIN+"/");LoviSync.schedule(this);LoviReminders.plan(this);
 }
 static boolean allowed(Uri u){return "https".equals(u.getScheme())&&"lovi.local".equals(u.getHost())&&u.getPort()==-1&&u.getQuery()==null&&ASSETS.containsKey(u.getPath());}
 static WebResourceResponse blocked(){return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
 @Override protected void onResume(){super.onResume();foreground=true;handler.removeCallbacks(poll);handler.post(poll);LoviReminders.plan(this);if(web!=null)web.evaluateJavascript("window.loviRefresh?.()",null);}
 @Override protected void onPause(){foreground=false;handler.removeCallbacks(poll);super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacks(poll);if(web!=null){web.removeJavascriptInterface("LoviNative");web.destroy();web=null;}super.onDestroy();}
 @Override public void onBackPressed(){if(web==null){super.onBackPressed();return;}web.evaluateJavascript("window.loviBack?.()===true",v->{if(!"true".equals(v))finish();});}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] grants){super.onRequestPermissionsResult(r,p,grants);LoviReminders.deliver(this);}
 final class Bridge{
  @JavascriptInterface public String state(){try{return LoviData.snapshot(WorkspaceActivity.this).toString();}catch(Exception e){return LoviData.obj("actor","local","linked",false,"lists",new JSONArray(),"status","Could not read local lists","pending",0).toString();}}
  @JavascriptInterface public String action(String raw){try{if(raw==null||raw.length()>600000)throw new IllegalArgumentException("Invalid change");LoviData.mutate(WorkspaceActivity.this,new JSONObject(raw));runOnUiThread(()->LoviSync.changed(WorkspaceActivity.this));return LoviData.obj("ok",true).toString();}catch(Exception e){return LoviData.obj("ok",false,"error",e.getMessage()==null?"Could not save item":e.getMessage()).toString();}}
  @JavascriptInterface public void sync(){LoviSync.kick(WorkspaceActivity.this);}
  @JavascriptInterface public void connect(String profile,String code){LoviSync.connect(WorkspaceActivity.this,profile,code);}
  @JavascriptInterface public void haptic(){runOnUiThread(()->{if(web!=null)web.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);});}
  @JavascriptInterface public void openSettings(){runOnUiThread(()->startActivity(new Intent(WorkspaceActivity.this,UpdateActivity.class)));}
  @JavascriptInterface public void openInvest(){runOnUiThread(()->startActivity(new Intent(WorkspaceActivity.this,InvestActivity.class)));}
  @JavascriptInterface public void notifications(){runOnUiThread(()->{if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},228);else{LoviReminders.channel(WorkspaceActivity.this);LoviReminders.deliver(WorkspaceActivity.this);Toast.makeText(WorkspaceActivity.this,"Reminders enabled",Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void precise(){runOnUiThread(()->{AlarmManager alarms=getSystemService(AlarmManager.class);if(Build.VERSION.SDK_INT>=31&&!alarms.canScheduleExactAlarms()){try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(WorkspaceActivity.this,"Exact alarms unavailable on this device",Toast.LENGTH_LONG).show();}}else Toast.makeText(WorkspaceActivity.this,"Precise reminders enabled",Toast.LENGTH_SHORT).show();});}
 }
}
