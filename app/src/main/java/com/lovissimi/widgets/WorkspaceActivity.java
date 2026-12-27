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
 String quickList="",quickItem="",quickAction="";boolean quick;int navDp=0;FrameLayout root;
 WebView web;Handler handler=new Handler(Looper.getMainLooper());boolean foreground,ready,recovering;ProfilePanel profilePanel;
 final Runnable startupTimeout=()->{if(!ready&&!isFinishing()&&!isDestroyed())showRecovery();};
 void startupWarning(String stage,Throwable e){android.util.Log.w("LoviStartup",stage+": "+e.getClass().getSimpleName());}
 void backgroundMaintenance(){Context c=getApplicationContext();LoviSync.WORK.execute(()->{try{LoviSync.schedule(c);}catch(RuntimeException e){startupWarning("schedule",e);}try{LoviReminders.plan(c);}catch(RuntimeException e){startupWarning("reminders",e);}});}

 final Runnable poll=new Runnable(){public void run(){if(!foreground)return;LoviSync.kick(WorkspaceActivity.this);handler.postDelayed(this,8000);}};
 @Override public void onCreate(Bundle b){
  super.onCreate(b);quick=this instanceof QuickWidgetActivity;profilePanel=new ProfilePanel(this);
  try{if(quick){
   Intent intent=getIntent();int widgetId=intent.getIntExtra("widgetId",-1);AppWidgetProviderInfo info=AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
   if(info==null){finish();return;}Class<?> cls=info.provider.equals(new ComponentName(this,CustomList.class))?CustomList.class:info.provider.equals(new ComponentName(this,Groceries.class))?Groceries.class:info.provider.equals(new ComponentName(this,Todo.class))?Todo.class:null;
   String local=cls==null?null:Lists.forProvider(this,widgetId,cls);JSONObject list=local==null?null:LoviData.list(this,local);
   if(list==null||!local.equals(intent.getStringExtra("list"))){finish();return;}
   quickList=list.optString("id");quickItem=intent.getStringExtra("itemId");quickAction=intent.getStringExtra("rowAction");
   if("complete".equals(quickAction)||"undo".equals(quickAction)){
    if(LoviData.validId(quickItem,"i"))try{WidgetUndo.toggle(this,local,quickItem,"undo".equals(quickAction));getWindow().getDecorView().performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_SHORT).show();}
    finish();overridePendingTransition(0,0);return;
   }
   if(!"reorder".equals(quickAction)&&!"add".equals(quickAction)&&(!"edit".equals(quickAction)||!LoviData.validId(quickItem,"i")||LoviData.find(LoviData.array(list,"items"),quickItem)==null)){finish();return;}
  }
  // Keep the 2.1 window attachment sequence; OEM launchers and WebView may
  // behave differently when edge-to-edge is forced before the decor exists.
   getWindow().setStatusBarColor(quick?0: LoviTheme.base(this));
   getWindow().setNavigationBarColor(quick?0:LoviTheme.base(this));
   openWorkspace();
  }catch(RuntimeException | LinkageError e){startupWarning("open",e);showRecovery();}
 }
 void openWorkspace(){
  root=new FrameLayout(this);root.setBackgroundColor(quick?0x00000000:LoviTheme.base(this));
  root.setOnApplyWindowInsetsListener((v,i)->{
   if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());android.graphics.Insets ime=i.getInsets(WindowInsets.Type.ime());
    int bottom=i.isVisible(WindowInsets.Type.ime())?Math.max(in.bottom,ime.bottom):in.bottom;navDp=0;v.setPadding(in.left,in.top,in.right,bottom);
   }else{navDp=0;v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());}
   return i;
  });
  web=new WebView(this);web.setBackgroundColor(quick?0x00000000:LoviTheme.base(this));web.setOverScrollMode(View.OVER_SCROLL_NEVER);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);
  web.addJavascriptInterface(new Bridge(),"LoviNative");
  web.setWebViewClient(new WebViewClient(){
   @Override public void onPageFinished(WebView w,String url){if(w==web&&!recovering)pushInsets();}
   @Override public boolean onRenderProcessGone(WebView w,RenderProcessGoneDetail detail){if(w==web){android.util.Log.w("LoviStartup","WebView renderer stopped");showRecovery();}return true;}
   @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){if(w==web&&r.isForMainFrame())showRecovery();}
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return !allowed(r.getUrl());}
   @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
    Uri u=r.getUrl();String path=u.getPath();if(!allowed(u)||!"GET".equals(r.getMethod()))return blocked();
    try{String file=path.equals("/")?"index.html":path.substring(1);return new WebResourceResponse(ASSETS.get(path),"UTF-8",200,"OK",Collections.singletonMap("Cache-Control","no-store"),getAssets().open(file));}catch(Exception e){return blocked();}
   }
  });
  web.setWebChromeClient(new WebChromeClient());root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);root.requestApplyInsets();
  // Schedule slow local maintenance only after the actual UI can start.
  handler.postDelayed(startupTimeout,12000);
  web.loadUrl(ORIGIN+"/");backgroundMaintenance();
 }
 void disposeWeb(){WebView old=web;web=null;if(old!=null){try{if(old.getParent() instanceof android.view.ViewGroup)((android.view.ViewGroup)old.getParent()).removeView(old);old.removeJavascriptInterface("LoviNative");old.destroy();}catch(RuntimeException e){startupWarning("close web",e);}}}
 void showRecovery(){
  if(recovering||isFinishing()||isDestroyed())return;recovering=true;foreground=false;handler.removeCallbacks(startupTimeout);handler.removeCallbacks(poll);disposeWeb();
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setGravity(Gravity.CENTER);int p=Math.round(24*getResources().getDisplayMetrics().density);panel.setPadding(p,p,p,p);panel.setBackgroundColor(LoviTheme.base(this));
  TextView title=new TextView(this);title.setText("Lovi Widget");title.setTextSize(26);title.setTextColor(LoviTheme.ink(this));panel.addView(title);
  TextView note=new TextView(this);note.setText("Could not open the lists. Your saved data has not been erased.");note.setTextColor(LoviTheme.muted(this));note.setTextSize(16);note.setGravity(Gravity.CENTER);note.setPadding(0,p,0,p);panel.addView(note);
  recoveryButton(panel,"Try again",()->recreate());
  recoveryButton(panel,"Check for updates",()->startActivity(new Intent(this,UpdateActivity.class)));
  recoveryButton(panel,"Open webapp",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(LoviSync.ORIGIN+"/")));}catch(Exception e){Toast.makeText(this,"No browser available",Toast.LENGTH_SHORT).show();}});
  setContentView(panel);
 }
 void recoveryButton(LinearLayout panel,String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);panel.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->action.run());}
 void pushInsets(){if(web!=null)try{web.evaluateJavascript("document.documentElement?.style.setProperty('--lovi-bottom','0px')",null);}catch(RuntimeException e){startupWarning("insets",e);}}

 static boolean allowed(Uri u){return "https".equals(u.getScheme())&&"lovi.local".equals(u.getHost())&&u.getPort()==-1&&u.getQuery()==null&&ASSETS.containsKey(u.getPath());}
 static WebResourceResponse blocked(){return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
 @Override protected void onResume(){super.onResume();if(web==null)return;foreground=true;handler.removeCallbacks(poll);handler.post(poll);if(ready)try{web.evaluateJavascript("window.loviRefresh?.()",null);}catch(RuntimeException e){startupWarning("resume",e);showRecovery();}}
 @Override protected void onPause(){foreground=false;if(profilePanel!=null)profilePanel.pause();handler.removeCallbacks(poll);super.onPause();}
 @Override protected void onDestroy(){handler.removeCallbacks(poll);handler.removeCallbacks(startupTimeout);if(profilePanel!=null)profilePanel.hide();disposeWeb();super.onDestroy();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==ProfilePanel.CONFIRM&&profilePanel!=null)profilePanel.result(result);}
 @Override public void onBackPressed(){if(web==null){super.onBackPressed();return;}web.evaluateJavascript("window.loviBack?.()===true",v->{if(!"true".equals(v))finish();});}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] grants){super.onRequestPermissionsResult(r,p,grants);LoviReminders.deliver(this);}
 final class Bridge{
  String lastState;long lastRevision=-1,lastRead;
  @JavascriptInterface public String state(){try{long now=android.os.SystemClock.elapsedRealtime(),revision=LoviData.revision;if(lastState!=null&&lastRevision==revision&&now-lastRead<4000)return lastState;JSONObject snapshot=LoviData.snapshot(WorkspaceActivity.this);LoviData.put(snapshot,"savedCode",LoviSync.hasAccessCode(WorkspaceActivity.this));lastState=snapshot.toString();lastRevision=revision;lastRead=now;return lastState;}catch(Exception e){startupWarning("state",e);return LoviData.obj("error","Could not read local lists").toString();}}
  @JavascriptInterface public void ready(){runOnUiThread(()->{if(!recovering&&web!=null){if(!ready)android.util.Log.i("LoviStartup","Workspace ready");ready=true;handler.removeCallbacks(startupTimeout);}});}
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
  @JavascriptInterface public void themeChanged(String theme){runOnUiThread(()->{if(recovering||isDestroyed())return;try{LoviTheme.set(WorkspaceActivity.this,"light".equals(theme));LoviTheme.bars(WorkspaceActivity.this,quick);if(root!=null&&!quick)root.setBackgroundColor(LoviTheme.base(WorkspaceActivity.this));if(web!=null&&!quick)web.setBackgroundColor(LoviTheme.base(WorkspaceActivity.this));}catch(RuntimeException | LinkageError e){startupWarning("theme",e);}});}
  @JavascriptInterface public void profileAccess(){if(!quick)runOnUiThread(()->profilePanel.requestCode());}
  @JavascriptInterface public void copyProfileCode(){if(!quick)runOnUiThread(()->profilePanel.copy());}
  @JavascriptInterface public void hideProfileCode(){if(!quick)runOnUiThread(()->profilePanel.hide());}
  @JavascriptInterface public void copyWeb(){runOnUiThread(()->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Lovi website",LoviSync.ORIGIN+"/"));Toast.makeText(WorkspaceActivity.this,"Website copied",Toast.LENGTH_SHORT).show();});}
  @JavascriptInterface public void openWeb(){runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(LoviSync.ORIGIN+"/")));}catch(Exception e){Toast.makeText(WorkspaceActivity.this,"No browser available",Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void openSettings(){runOnUiThread(()->startActivity(new Intent(WorkspaceActivity.this,UpdateActivity.class)));}
  @JavascriptInterface public void updates(){openSettings();}
  @JavascriptInterface public String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception e){return "";}}
  @JavascriptInterface public void openInvest(){runOnUiThread(()->startActivity(new Intent(WorkspaceActivity.this,InvestActivity.class)));}
  @JavascriptInterface public void notifications(){runOnUiThread(()->{if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},228);else{LoviReminders.channel(WorkspaceActivity.this);LoviReminders.deliver(WorkspaceActivity.this);Toast.makeText(WorkspaceActivity.this,"Reminders enabled",Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void precise(){runOnUiThread(()->{AlarmManager alarms=getSystemService(AlarmManager.class);if(Build.VERSION.SDK_INT>=31&&!alarms.canScheduleExactAlarms()){try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}catch(Exception e){Toast.makeText(WorkspaceActivity.this,"Exact alarms unavailable on this device",Toast.LENGTH_LONG).show();}}else Toast.makeText(WorkspaceActivity.this,"Precise reminders enabled",Toast.LENGTH_SHORT).show();});}
 }
}
