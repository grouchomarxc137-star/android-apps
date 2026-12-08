package com.lovissimi.gestures;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.hardware.camera2.*;
import android.media.AudioManager;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import java.util.*;

public class EdgeService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
 WindowManager wm; final Handle[] handles=new Handle[2]; final Handler ui=new Handler(Looper.getMainLooper());
 String current="",previous=""; boolean torch=false,connected=false;
 final Runnable refreshTask=()->refresh();
 final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){refresh();}};
 int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
 @Override protected void onServiceConnected(){super.onServiceConnected();wm=(WindowManager)getSystemService(WINDOW_SERVICE);connected=true;Prefs.get(this).registerOnSharedPreferenceChangeListener(this);IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,f);refresh();}
 boolean safe(){KeyguardManager k=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);PowerManager p=(PowerManager)getSystemService(POWER_SERVICE);return connected&&Prefs.enabled(this)&&!k.isKeyguardLocked()&&p.isInteractive()&&!current.equals(getPackageName())&&!Prefs.get(this).getStringSet("excluded",Collections.emptySet()).contains(current)&&!current.equals("com.android.settings")&&!current.contains("packageinstaller")&&!current.contains("permissioncontroller")&&!current.equals("com.android.systemui");}
 void remove(int i){if(handles[i]!=null){try{wm.removeViewImmediate(handles[i]);}catch(Exception ignored){}handles[i]=null;}}
 void refresh(){if(wm==null)return;for(int s=0;s<2;s++){remove(s);if(!safe()||!Prefs.get(this).getBoolean(s+"_active",true))continue;android.graphics.Rect bounds=wm.getCurrentWindowMetrics().getBounds();int screenH=bounds.height(),height=Math.round(screenH*Prefs.number(this,s,"height",43)/100f);int width=dp(Prefs.number(this,s,"width",8));int offset=dp(Prefs.number(this,s,"offset",10));WindowManager.LayoutParams lp=new WindowManager.LayoutParams(width,height,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);lp.gravity=Gravity.TOP|(s==0?Gravity.LEFT:Gravity.RIGHT);lp.x=offset;int available=Math.max(0,screenH-height-dp(96));lp.y=dp(48)+Math.round(available*Prefs.number(this,s,"position",50)/100f);lp.setTitle("Lovi edge "+s);Handle h=new Handle(s);try{wm.addView(h,lp);handles[s]=h;h.post(()->{int cy=h.getHeight()/2,half=Math.min(cy,dp(100));h.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0,cy-half,h.getWidth(),cy+half)));});}catch(Exception e){handles[s]=null;}}}
 @Override public void onSharedPreferenceChanged(SharedPreferences p,String key){ui.removeCallbacks(refreshTask);ui.post(refreshTask);}
 @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);refresh();}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){if(e.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED||e.getPackageName()==null)return;String pkg=e.getPackageName().toString();if(pkg.equals(current))return;if(!pkg.equals(getPackageName())&&!pkg.equals("com.android.systemui")&&!pkg.contains("permissioncontroller")&&!pkg.contains("packageinstaller")&&!current.isEmpty()&&!current.equals(getPackageName())&&!current.equals("com.android.systemui"))previous=current;current=pkg;refresh();}
 @Override public void onInterrupt(){for(int i=0;i<2;i++)remove(i);}
 @Override public void onDestroy(){connected=false;ui.removeCallbacksAndMessages(null);Prefs.get(this).unregisterOnSharedPreferenceChangeListener(this);try{unregisterReceiver(screen);}catch(Exception ignored){}for(int i=0;i<2;i++)remove(i);super.onDestroy();}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void launch(String pkg){if(pkg==null||pkg.isEmpty()){toast("Choose an app in Lovi Gestures first");return;}Intent i=getPackageManager().getLaunchIntentForPackage(pkg);if(i==null){toast("App unavailable");return;}i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}
 void global(int id){if(!performGlobalAction(id))toast("Action unavailable on this device");}
 void flashlight(){if(checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED){toast("Enable camera permission in Lovi Gestures for flashlight");return;}try{CameraManager m=(CameraManager)getSystemService(CAMERA_SERVICE);for(String id:m.getCameraIdList()){CameraCharacteristics c=m.getCameraCharacteristics(id);if(Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))&&Objects.equals(c.get(CameraCharacteristics.LENS_FACING),CameraCharacteristics.LENS_FACING_BACK)){m.setTorchMode(id,!torch);torch=!torch;return;}}toast("No flashlight available");}catch(Exception e){toast("Flashlight unavailable");}}
 void execute(int s,int l,int d){if(!safe())return;String a=Prefs.action(this,s,l,d);if(a.equals("None"))return;if(Prefs.get(this).getBoolean("test",true)){toast((s==0?"Left":"Right")+" · "+(l==0?"Short":"Long")+" · "+new String[]{"Up","Straight","Down"}[d]+" → "+a);return;}try{switch(a){
 case "Back":global(GLOBAL_ACTION_BACK);break;case "Home":global(GLOBAL_ACTION_HOME);break;case "Recent apps":global(GLOBAL_ACTION_RECENTS);break;case "Screenshot":global(GLOBAL_ACTION_TAKE_SCREENSHOT);break;case "Notifications":global(GLOBAL_ACTION_NOTIFICATIONS);break;case "Quick Settings":global(GLOBAL_ACTION_QUICK_SETTINGS);break;case "Lock screen":global(GLOBAL_ACTION_LOCK_SCREEN);break;
 case "Open ChatGPT":launch("com.openai.chatgpt");break;case "Open Gemini":launch("com.google.android.apps.bard");break;case "Open app":launch(Prefs.get(this).getString(Prefs.key(s,l,d)+"_pkg",""));break;case "Previous app":launch(previous);break;
 case "Open camera":startActivity(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));break;case "Volume control":((AudioManager)getSystemService(AUDIO_SERVICE)).adjustVolume(AudioManager.ADJUST_SAME,AudioManager.FLAG_SHOW_UI);break;case "Flashlight":flashlight();break;case "Pause gestures":Prefs.pause(this);break;
 case "Run MacroDroid macro":sendBroadcast(new Intent(Prefs.macro(s,l,d)).setPackage("com.arlosoft.macrodroid"));break;
 }}catch(Exception ex){toast("Unable to run "+a);}}
 class Handle extends View{
 final int side; final Paint paint=new Paint(3);float startX,startY;boolean active=false,longReached=false;int dir=-1;
 Handle(int side){super(EdgeService.this);this.side=side;setContentDescription(side==0?"Left gesture handle":"Right gesture handle");setClickable(true);}
 @Override protected void onDraw(Canvas c){int alpha=Prefs.number(EdgeService.this,side,"opacity",15);paint.setColor(Color.argb(Math.round(alpha*2.55f),170,208,184));if(active)paint.setColor(0xffc7e1cf);c.drawRoundRect(0,0,getWidth(),getHeight(),dp(6),dp(6),paint);}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){switch(e.getActionMasked()){
 case MotionEvent.ACTION_DOWN:if(!safe())return false;startX=e.getRawX();startY=e.getRawY();active=true;dir=-1;longReached=false;invalidate();return true;
 case MotionEvent.ACTION_POINTER_DOWN:active=false;invalidate();return true;
 case MotionEvent.ACTION_MOVE:if(!active)return true;float x=(e.getRawX()-startX)*(side==0?1:-1),y=e.getRawY()-startY;int threshold=dp(Prefs.number(EdgeService.this,side,"short",35)),longDist=dp(Prefs.number(EdgeService.this,side,"long",125));if(x>=threshold){int newDir=Math.abs(y)>x*.48f?(y<0?0:2):1;boolean lng=Math.hypot(x,y)>=Math.max(longDist,threshold+dp(20));if(newDir!=dir||lng!=longReached){dir=newDir;longReached=lng;if(Prefs.get(EdgeService.this).getBoolean("haptic",true))performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}}else{dir=-1;longReached=false;}return true;
 case MotionEvent.ACTION_UP:if(active){float dx=(e.getRawX()-startX)*(side==0?1:-1),dy=e.getRawY()-startY;if(dx>=dp(Prefs.number(EdgeService.this,side,"short",35))){int direction=Math.abs(dy)>dx*.48f?(dy<0?0:2):1;int length=Math.hypot(dx,dy)>=dp(Math.max(Prefs.number(EdgeService.this,side,"long",125),Prefs.number(EdgeService.this,side,"short",35)+20))?1:0;active=false;invalidate();ui.post(()->execute(side,length,direction));}else{active=false;invalidate();}}return true;
 case MotionEvent.ACTION_CANCEL:active=false;invalidate();return true;
 }return true;}
 }
}
