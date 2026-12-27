package com.lovissimi.widgets;
import android.content.Context;import org.json.JSONObject;import java.util.*;
final class Store {
 static ArrayList<String> read(Context c,String list){ArrayList<String> a=new ArrayList<>();for(JSONObject i:LoviData.items(c,list,false))a.add(i.optString("text"));return a;}
 static void add(Context c,String list,String s){if(Lists.valid(c,list)){LoviData.add(c,list,s);LoviSync.changed(c);}}
 static void remove(Context c,String list,String s){removeId(c,list,null,s);}
 static void removeId(Context c,String list,String id,String text){if(Lists.valid(c,list)&&LoviData.complete(c,list,id,text))LoviSync.changed(c);}
 static ArrayList<String> history(Context c,String list){ArrayList<String>a=new ArrayList<>();for(JSONObject i:LoviData.items(c,list,true))a.add(i.optString("text"));return a;}
 static void resolveId(Context c,String list,String id,boolean restore){if(Lists.valid(c,list))try{LoviData.resolve(c,list,id,restore);LoviSync.changed(c);}catch(Exception ignored){}}
 static void resolve(Context c,String list,int index,boolean restore){ArrayList<JSONObject> h=LoviData.items(c,list,true);if(index>=0&&index<h.size())resolveId(c,list,h.get(index).optString("id"),restore);}
}
