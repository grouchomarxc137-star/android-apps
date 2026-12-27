package com.lovissimi.widgets;
import android.content.*;
import android.graphics.Color;
final class Style {
 static SharedPreferences prefs(Context c,String list){return c.getSharedPreferences("style_"+list,0);}
 static int color(Context c,String list,String key,String fallback){try{return Color.parseColor(prefs(c,list).getString(key,fallback));}catch(Exception e){return Color.parseColor(fallback);}}
 static final int TITLE_FONT_DEFAULT=14,TITLE_FONT_MIN=10,TITLE_FONT_MAX=20;
 static final int COUNT_FONT_DEFAULT=11,COUNT_FONT_MIN=8,COUNT_FONT_MAX=18;
 static int font(Context c,String list){return prefs(c,list).getInt("font",13);}
 static int titleFont(Context c,String list){return Math.max(TITLE_FONT_MIN,Math.min(TITLE_FONT_MAX,prefs(c,list).getInt("title_font",TITLE_FONT_DEFAULT)));}
 static int countFont(Context c,String list){return Math.max(COUNT_FONT_MIN,Math.min(COUNT_FONT_MAX,prefs(c,list).getInt("count_font",COUNT_FONT_DEFAULT)));}
 static int countColor(int foreground){return (foreground&0x00ffffff)|0x80000000;}
 static String symbol(Context c,String list){return prefs(c,list).getString("symbol","○");}
 static String name(Context c,String list){return LoviData.name(c,list,prefs(c,list).getString("name",list.equals("todo")?"To do":list.equals("groceries")?"Groceries":"My list"));}
 static String widgetName(Context c,String list){String local=prefs(c,list).getString("widget_title","").trim();return local.isEmpty()?name(c,list):local;}
 static boolean loviLayout(Context c,String widget){return prefs(c,widget).getBoolean("lovi_layout",WidgetGeometry.defaultLovi(widget));}
 static void setLoviLayout(Context c,String widget,boolean lovi){prefs(c,widget).edit().putBoolean("lovi_layout",lovi).apply();}
 static boolean flag(Context c,String list,String key){return prefs(c,list).getBoolean(key,true);}
 static int radius(Context c,String list){return Math.max(0,Math.min(40,prefs(c,list).getInt("radius",24)));}
 static String header(String list){return list.equals("todo")?"#34483E":"#51463E";}
 static String foreground(String list){return list.equals("todo")?"#C0D8C5":"#DFCDC0";}
 static android.graphics.drawable.GradientDrawable shape(int color,float radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
}