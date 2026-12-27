package com.lovissimi.widgets;
import android.app.Activity;import android.content.*;import android.os.Build;import android.view.*;
final class LoviTheme{
 static boolean light(Context c){return c.getSharedPreferences("lovi_interface",0).getBoolean("light",false);}
 static void set(Context c,boolean light){c.getSharedPreferences("lovi_interface",0).edit().putBoolean("light",light).apply();}
 static int base(Context c){return light(c)?0xffF5F3EE:0xff151716;}
 static int surface(Context c){return light(c)?0xffFFFEFC:0xff242725;}
 static int ink(Context c){return light(c)?0xff252C27:0xffF1EFEB;}
 static int muted(Context c){return light(c)?0xff68756B:0xffA4AAA5;}
 static int sage(Context c){return light(c)?0xff315C48:0xffBCD5C1;}
 static int actionBg(Context c){return light(c)?0xffE4EBE3:0xff303A33;}
 static void bars(Activity a,boolean transparent){
  Window w=a.getWindow();boolean light=light(a);int color=transparent?0:base(a);w.setStatusBarColor(color);w.setNavigationBarColor(transparent?0:base(a));
  if(Build.VERSION.SDK_INT>=29){w.setNavigationBarContrastEnforced(false);w.setStatusBarContrastEnforced(false);}
  if(Build.VERSION.SDK_INT>=30){WindowInsetsController c=w.getInsetsController();if(c!=null){int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;c.setSystemBarsAppearance(light?mask:0,mask);}}
  else {View d=w.getDecorView();int flags=d.getSystemUiVisibility()&~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);if(light)flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;d.setSystemUiVisibility(flags);}
 }
}
