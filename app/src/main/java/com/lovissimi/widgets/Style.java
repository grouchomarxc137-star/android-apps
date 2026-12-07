package com.lovissimi.widgets;
import android.content.*;
import android.graphics.Color;
final class Style {
 static SharedPreferences prefs(Context c,String list){return c.getSharedPreferences("style_"+list,0);}
 static int color(Context c,String list,String key,String fallback){try{return Color.parseColor(prefs(c,list).getString(key,fallback));}catch(Exception e){return Color.parseColor(fallback);}}
 static int font(Context c,String list){return prefs(c,list).getInt("font",10);}
 static String symbol(Context c,String list){return prefs(c,list).getString("symbol","○");}
 static String name(Context c,String list){return prefs(c,list).getString("name",list.equals("todo")?"To do":"Groceries");}
 static boolean flag(Context c,String list,String key){return prefs(c,list).getBoolean(key,true);}
}