package com.lovissimi.widgets;
import android.app.*;import android.os.*;import android.content.*;import android.content.pm.*;import android.net.Uri;import android.provider.Settings;import android.widget.*;import android.view.*;
/** Signed update flow, separate from widget appearance. */
public class UpdateActivity extends Activity {
 TextView status, updateAction; boolean busy=false,waiting=false; LoviUpdater.Release available;
 int INK,MUTED,CARD,BASE,SAGE;
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 TextView label(String t,int size,int color){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);return v;}
 void gap(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);INK=LoviTheme.ink(this);MUTED=LoviTheme.muted(this);CARD=LoviTheme.surface(this);BASE=LoviTheme.base(this);SAGE=LoviTheme.sage(this);LoviTheme.bars(this,false);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(14),dp(20),dp(20));root.setBackgroundColor(BASE);
  root.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+in.left,dp(14)+in.top,dp(20)+in.right,dp(20)+in.bottom);}else v.setPadding(dp(20)+i.getSystemWindowInsetLeft(),dp(14)+i.getSystemWindowInsetTop(),dp(20)+i.getSystemWindowInsetRight(),dp(20)+i.getSystemWindowInsetBottom());return i;});
  TextView back=label("‹  Settings",16,SAGE);back.setPadding(0,dp(10),0,dp(14));root.addView(back);back.setOnClickListener(v->finish());
  TextView title=label("Updates",32,INK);title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));root.addView(title);gap(root,20);
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(18),dp(20),dp(18),dp(20));card.setBackground(Style.shape(CARD,dp(22)));root.addView(card);
  ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.lovi_icon);logo.setBackground(Style.shape(CARD,dp(15)));logo.setClipToOutline(true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(54),dp(54));card.addView(logo,lp);gap(card,12);
  String version="";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
  TextView name=label("Lovi Widget",20,INK);name.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));card.addView(name);gap(card,4);card.addView(label("Installed version "+version,14,MUTED));gap(card,18);
  updateAction=label("Check for updates  ›",16,LoviTheme.light(this)?0xffffffff:0xff192d20);updateAction.setGravity(Gravity.CENTER);updateAction.setPadding(dp(14),dp(14),dp(14),dp(14));updateAction.setBackground(Style.shape(SAGE,dp(15)));card.addView(updateAction);updateAction.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);if(available!=null)download();else check();});gap(card,12);status=label("",14,MUTED);card.addView(status);
  gap(root,20);TextView report=label("Copy crash details",15,SAGE);report.setGravity(Gravity.CENTER);report.setPadding(dp(12),dp(12),dp(12),dp(12));root.addView(report);report.setOnClickListener(v->{try{ClipboardManager cm=getSystemService(ClipboardManager.class);if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("Lovi crash details",LoviApplication.report(this)));Toast.makeText(this,"Crash details copied",Toast.LENGTH_SHORT).show();}}catch(RuntimeException ignored){}});
  setContentView(root);root.requestApplyInsets();check();
 }
 void check(){
  if(busy)return;
  busy=true; available=null; updateAction.setText("Checking…");
  status.setText("Checking for updates…");
  new Thread(()->{
   try {
    PackageInfo localInfo=getPackageManager().getPackageInfo(getPackageName(),0);
    long local=Build.VERSION.SDK_INT>=28?localInfo.getLongVersionCode():localInfo.versionCode;
    LoviUpdater.Release release=LoviUpdater.find("grouchomarxc137-star/android-apps","build-","Lovissimi-Widgets.apk",local);
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     busy=false; available=release;
     updateAction.setText(release!=null?"Install update  ›":"Check for updates  ›");
     status.setText(release!=null?release.name+" is available.":"You are up to date.");
    });
   } catch(Exception e){
    runOnUiThread(()->{if(isFinishing()||isDestroyed())return;busy=false;updateAction.setText("Check for updates  ›");status.setText("Unable to check for updates. Try again.");});
   }
  }).start();
 }
 void download(){
  if(busy||available==null)return;
  if(!getPackageManager().canRequestPackageInstalls()){
   waiting=true;
   new AlertDialog.Builder(this).setTitle("Allow updates")
    .setMessage("Allow Lovi Widget to install its own signed updates in Android settings.")
    .setNegativeButton("Later",(d,w)->waiting=false)
    .setPositiveButton("Settings",(d,w)->startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName()))))
    .setOnCancelListener(d->waiting=false).show();
   return;
  }
  busy=true; status.setText("Downloading and verifying…");updateAction.setText("Updating…");
  final LoviUpdater.Release release=available;
  new Thread(()->{
   try {
    LoviUpdater.install(this,release,UpdateInstallActivity.class);
    runOnUiThread(()->{if(isFinishing()||isDestroyed())return;busy=false;updateAction.setText("Install update  ›");status.setText("Installing… Confirm if Android asks.");});
   }catch(Exception e){
    runOnUiThread(()->{if(isFinishing()||isDestroyed())return;busy=false;updateAction.setText("Install update  ›");status.setText("Update not installed. Try again.");});
   }
  }).start();
 }
 @Override protected void onResume(){super.onResume();if(waiting&&getPackageManager().canRequestPackageInstalls()){waiting=false;download();}}
}
