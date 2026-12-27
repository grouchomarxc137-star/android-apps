package com.lovissimi.widgets;
import android.content.*;import android.graphics.Color;import org.json.*;
/** Only device-local presentation settings pass through this bridge. */
final class WidgetAppearance{
 static String local(Context c,String cloud){
  for(String id:Lists.all(c)){JSONObject l=LoviData.list(c,id);if(l!=null&&l.optString("id").equals(cloud))return id;}
  throw new IllegalArgumentException("List is not available on this device");
 }
 static JSONObject get(Context c,String cloud){
  String id=local(c,cloud);SharedPreferences p=Style.prefs(c,id);
  return LoviData.obj("shared",LoviData.list(c,id).optBoolean("shared"),"name",Style.name(c,id),"widget_title",p.getString("widget_title",""),"header",p.getString("header",Style.header(id)),"background",p.getString("background","#1C1C1E"),"foreground",p.getString("foreground",Style.foreground(id)),"text",p.getString("text","#E0E0DC"),"radius",Style.radius(c,id),"font",Style.font(c,id),"title_font",Style.titleFont(c,id),"count_font",Style.countFont(c,id),"symbol",Style.symbol(c,id),"count",Style.flag(c,id,"count"),"accent",Style.flag(c,id,"accent"),"lovi_layout",Style.loviLayout(c,id));
 }
 static JSONObject change(Context c,String cloud,String raw)throws Exception{
  String id=local(c,cloud);JSONObject data=new JSONObject(raw);SharedPreferences p=Style.prefs(c,id);SharedPreferences.Editor ed=p.edit();
  if(data.optBoolean("reset"))ed.clear();else {
   for(String k:new String[]{"header","background","foreground","text"})if(data.has(k)){String v=data.optString(k);if(!v.matches("#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})"))throw new IllegalArgumentException("Use #RRGGBB or #AARRGGBB");Color.parseColor(v);ed.putString(k,v);}
   if(data.has("widget_title")){String title=data.optString("widget_title").trim();if(title.length()>80)throw new IllegalArgumentException("Title is too long");ed.putString("widget_title",title);}
   if(data.has("symbol")){String v=data.optString("symbol");if(!java.util.Arrays.asList("○","□","◌","–").contains(v))throw new IllegalArgumentException("Invalid checkbox style");ed.putString("symbol",v);}
   for(String k:new String[]{"count","accent","lovi_layout"})if(data.has(k))ed.putBoolean(k,data.getBoolean(k));
   for(String k:new String[]{"radius","font","title_font","count_font"})if(data.has(k)){int min=k.equals("radius")?0:k.equals("count_font")?8:10,max=k.equals("radius")?40:k.equals("title_font")?20:18;ed.putInt(k,Math.max(min,Math.min(max,data.getInt(k))));}
  }
  if(!ed.commit())throw new IllegalStateException("Could not save appearance");
  return get(c,cloud);
 }
}
