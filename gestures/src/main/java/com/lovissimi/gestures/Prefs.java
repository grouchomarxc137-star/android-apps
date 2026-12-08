package com.lovissimi.gestures;
import android.content.*;
final class Prefs {
 static final String[] ACTIONS={"None","Home","Recent apps","Screenshot","Notifications","Quick Settings","Flashlight","Open ChatGPT","Open Gemini","Open camera","Volume control","Previous app","Run MacroDroid macro","Lock screen","Open app","Pause gestures"};
 static final String[] DEFAULTS={"Previous app","Back","Notifications","Open ChatGPT","Home","Volume control","Screenshot","Back","Quick Settings","Open camera","Recent apps","Flashlight"};
 static android.content.SharedPreferences get(Context c){return c.getSharedPreferences("gestures",0);}
 static String key(int side,int length,int direction){return "action_"+side+"_"+length+"_"+direction;}
 static String action(Context c,int s,int l,int d){String a=get(c).getString(key(s,l,d),DEFAULTS[s*6+l*3+d]);return d==1||"Back".equals(a)?"None":a;}
 static String macro(int s,int l,int d){return "com.lovissimi.gestures."+(s==0?"LEFT":"RIGHT")+"_"+(l==0?"SHORT":"LONG")+"_"+new String[]{"UP","STRAIGHT","DOWN"}[d];}
 static int number(Context c,int s,String key,int fallback){return get(c).getInt(s+"_"+key,fallback);}
 static boolean enabled(Context c){return get(c).getBoolean("enabled",false);}
 static void pause(Context c){get(c).edit().putBoolean("enabled",false).apply();}
}
