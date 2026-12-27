package com.lovissimi.widgets;

import android.Manifest;
import android.app.*;
import android.appwidget.*;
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
 static {ASSETS.put("/","text/html");ASSETS.put("/index.html","text/html");ASSETS.put("/app.mjs","text/javascript");ASSETS.put("/gestures.mjs","text/javascript");ASSETS.put("/appearance.mjs","text/javascript");ASSETS.put("/model.mjs","text/javascript");ASSETS.put("/style.css","text/css");ASSETS.put("/icon.svg","image/svg+xml");ASSETS.put("/manifest.webmanifest","application/manifest+json");}
 String quickList="",quickItem="",quickAction="";boolean quick;
 WebView web;Handler handler=new Handler(Looper.getMainLooper());boolean foreground;ProfileCodeBridge profileCodeBridge;
 final Runnable poll=new Runnable(){public void run(){if(!foreground)return;LoviSync.kick(WorkspaceActivity.this);handler.postDelayed(this,8000);}};
 @Override public void onCreate(Bundle b){
  super.onCreate(b);quick=this instanceof QuickWidgetActivity;
  if(quick){
   Intent intent=getIntent();int widgetId=intent.getIntExtra("widgetId",-1);AppWidgetProviderInfo info=AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
   if(info==null){finish();return;}Class<?> cls=info.provider.equals(new ComponentName(this,CustomList.class))?CustomList.class:info.provider.equals(new ComponentName(this,Groceries.class))?Groceries.class:info.provider.equals(new ComponentName(this,Todo.class))?Todo.class:null;
   String local=cls==null?null:Lists.forProvider(this,widgetId,cls);JSONObject list=local==null?null:LoviData.list(this,local);
   if(list==null||!local.equals(intent.getStringExtra("list"))){finish();return;}
   quickList=list.optString("id");quickItem=intent.getStringExtra("itemId");quickAction=intent.getStringExtra("rowAction");
   if("complete".equals(quickAction)||"undo".equals(quickAction)){
    if(LoviData.validId(quickItem,"i"))try{WidgetPending.toggle(this,local,quickItem,"undo".equals(quickAction));getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show();}
    finish();overridePendingTransition(0,0);return;
   }
   if(!"reorder".equals(quickAction)&&!"add".equals(quickAction)&&(!"edit".equals(quickAction)||!LoviData.validId(quickItem,"i")||LoviData.find(LoviData.array(list,"items"),quickItem)==null)){finish();return;}
   getWindow().setStatusBarColor(0x00000000);getWindow().setNavigationBarColor(0x00000000);
  }else{getWindow().setStatusBarColor(0xff151716);getWindow().setNavigationBarColor(0xff151716);}
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(quick?0x00000000:0xff151716);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(in.left,in.top,in.right,in.bottom);}else v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  web=new WebView(this);web.setBackgroundColor(quick?0x00000000:0xff151716);web.setOverScrollMode(View.OVER_SCROLL_NEVER);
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
 @Override protected void onResume(){super.onResume();if(web==null)return;foreground=true;handler.removeCallbacks(poll);handler.post(poll);LoviReminders.plan(this);if(web!=null)web.evaluateJavascript("window.loviRefresh?.()",null);}
 @Override protected void onPause(){foreground=false;if(profileCodeBridge!=null)profileCodeBridge.hide();handler.removeCallbacks(poll);super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacks(poll);if(profileCodeBridge!=null)profileCodeBridge.hide();if(web!=null){web.removeJavascriptInterface("LoviNative");web.destroy();web=null;}super.onDestroy();}
 @Override public void onBackPressed(){if(web==null){super.onBackPressed();return;}web.evaluateJavascript("window.loviBack?.()===true",v->{if(!"true".equals(v))finish();});}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] grants){super.onRequestPermissionsResult(r,p,grants);LoviReminders.deliver(this);}
 final class Bridge{
  @JavascriptInterface public String state(){try{JSONObject state=LoviData.snapshot(WorkspaceActivity.this);LoviData.put(state,"savedCode",LoviSync.hasAccessCode(WorkspaceActivity.this));return state.toString();}catch(Exception e){return LoviData.obj("actor","local","linked",false,"lists",new JSONArray(),"status","Could not read local lists","pending",0).toString();}}
  @JavascriptInterface public String action(String raw){try{if(raw==null||raw.length()>600000)throw new IllegalArgumentException("Invalid change");LoviData.mutate(WorkspaceActivity.this,new JSONObject(raw));runOnUiThread(()->LoviSync.changed(WorkspaceActivity.this));return LoviData.obj("ok",true).toString();}catch(Exception e){return LoviData.obj("ok",false,"error",e.getMessage()==null?"Could not save item":e.getMessage()).toString();}}
  @JavascriptInterface public void sync(){LoviSync.kick(WorkspaceActivity.this);}
  @JavascriptInterface public void connect(String profile,String code){LoviSync.connect(WorkspaceActivity.this,profile,code);}
  @JavascriptInterface public void haptic(){runOnUiThread(()->{if(web!=null)web.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);});}
  @JavascriptInterface public String quickTarget(){return quick?LoviData.obj("list",quickList,"item",quickItem==null?"":quickItem,"action",quickAction).toString():"";}
  @JavascriptInterface public void closeQuick(){if(quick)runOnUiThread(()->{finish();overridePendingTransition(0,0);});}
  @JavascriptInterface public String appearance(String list){try{return LoviData.obj("ok",true,"value",WidgetAppearance.get(WorkspaceActivity.this,list)).toString();}catch(Exception e){return LoviData.obj("ok",false,"error","List unavailable").toString();}}
  @JavascriptInterface public String setAppearance(String list,String data){try{if(data.length()>3000)throw new IllegalArgumentException("Invalid style");JSONObject result=WidgetAppearance.change(WorkspaceActivity.this,list,data);runOnUiThread(()->Groceries.refresh(WorkspaceActivity.this));return LoviData.obj("ok",true,"value",result).toString();}catch(Exception e){return LoviData.obj("ok",false,"error",e.getMessage()==null?"Could not save":e.getMessage()).toString();}}
  @JavascriptInterface public void pinList(String cloud){runOnUiThread(()->{try{
    String list=WidgetAppearance.local(WorkspaceActivity.this,cloud);AppWidgetManager m=AppWidgetManager.getInstance(WorkspaceActivity.this);
    if(Build.VERSION.SDK_INT<26||!m.isRequestPinAppWidgetSupported()){Toast.makeText(WorkspaceActivity.this,"Use your home screen's Choose any list widget",Toast.LENGTH_LONG).show();return;}
    Intent callback=new Intent(WorkspaceActivity.this,WidgetPinReceiver.class).setAction("com.lovissimi.PIN_LIST").setData(Uri.parse("lovissimi://pin/"+cloud)).putExtra("list",list);
    PendingIntent pi=PendingIntent.getBroadcast(WorkspaceActivity.this,cloud.hashCode(),callback,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
    if(!m.requestPinAppWidget(new ComponentName(WorkspaceActivity.this,CustomList.class),null,pi))Toast.makeText(WorkspaceActivity.this,"Use your home screen's Choose any list widget",Toast.LENGTH_LONG).show();
   }catch(Exception e){Toast.makeText(WorkspaceActivity.this,"Could not add widget. Use home screen widget picker.",Toast.LENGTH_LONG).show();}});}
  @JavascriptInterface public void profileAccess(){if(!quick)runOnUiThread(()->{if(profileCodeBridge==null)profileCodeBridge=new ProfileCodeBridge(WorkspaceActivity.this);profileCodeBridge.load();});}
  @JavascriptInterface public void copyProfileCode(){if(!quick)runOnUiThread(()->{if(profileCodeBridge!=null)profileCodeBridge.copy();});}
  @JavascriptInterface public void hideProfileCode(){if(!quick)runOnUiThread(()->{if(profileCodeBridge!=null)profileCodeBridge.hide();});}
  @JavascriptInterface public void copyWeb(){runOnUiThread(()->{try{ClipboardManager cm=getSystemService(ClipboardManager.class);if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("Lovi website",LoviSync.ORIGIN+"/"));Toast.makeText(WorkspaceActivity.this,"Website copied",Toast.LENGTH_SHORT).show();}}catch(RuntimeException ignored){}});}
  @JavascriptInterface public void openWeb(){runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(LoviSync.ORIGIN+"/")));}catch(Exception e){Toast.makeText(WorkspaceActivity.this,"No browser available",Toast.LENGTH_SHORT).show();}});}
  // Paint only existing safe-area padding; do not opt out of Android's inset handling.
  @JavascriptInterface public void themeChanged(String theme){runOnUiThread(()->{
   if(web==null||isFinishing()||isDestroyed())return;try{
    boolean light="light".equals(theme);
    int base=light?0xfffaf9f6:0xff151716;
    int nav=quick?(light?0xfffffefa:0xff242725):(light?0xfffbfaf7:0xff1b201d);
    if(web.getParent() instanceof FrameLayout){
     FrameLayout root=(FrameLayout)web.getParent();
     root.setBackground(new android.graphics.drawable.Drawable(){
      final android.graphics.Paint paint=new android.graphics.Paint();
      @Override public void draw(android.graphics.Canvas canvas){
       if(!quick)canvas.drawColor(base);
       int padding=root.getPaddingBottom();
       if(padding>0){paint.setColor(nav);canvas.drawRect(0,root.getHeight()-padding,root.getWidth(),root.getHeight(),paint);}
      }
      @Override public void setAlpha(int a){paint.setAlpha(a);}
      @Override public void setColorFilter(android.graphics.ColorFilter f){paint.setColorFilter(f);}
      @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
     });
    }
    if(!quick){web.setBackgroundColor(base);getWindow().setStatusBarColor(base);}
    getWindow().setNavigationBarColor(nav);
    View decor=getWindow().getDecorView();
    int mask=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|(quick?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    decor.setSystemUiVisibility((decor.getSystemUiVisibility()&~mask)|(light?mask:0));
   }catch(RuntimeException ignored){}
  });}
  @JavascriptInterface public void openSettings(){runOnUiThread(()->startActivity(new Intent(WorkspaceActivity.this,UpdateActivity.class)));}
  @JavascriptInterface public void updates(){openSettings();}
  @JavascriptInterface public String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}}
  @JavascriptInterface public void openInvest(){runOnUiThread(()->startActivity(new Intent(WorkspaceActivity.this,InvestActivity.class)));}
  @JavascriptInterface public void notifications(){runOnUiThread(()->{if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},228);else{LoviReminders.channel(WorkspaceActivity.this);LoviReminders.deliver(WorkspaceActivity.this);Toast.makeText(WorkspaceActivity.this,"Reminders enabled",Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void precise(){runOnUiThread(()->{AlarmManager alarms=getSystemService(AlarmManager.class);if(Build.VERSION.SDK_INT>=31&&!alarms.canScheduleExactAlarms()){try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(WorkspaceActivity.this,"Exact alarms unavailable on this device",Toast.LENGTH_LONG).show();}}else Toast.makeText(WorkspaceActivity.this,"Precise reminders enabled",Toast.LENGTH_SHORT).show();});}
 }
}
