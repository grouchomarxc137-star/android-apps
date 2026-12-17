package com.lovissimi.widgets;
import android.content.*;import java.util.*;import org.json.*;
final class Lists{
 static ArrayList<String> all(Context c){ArrayList<String> a=new ArrayList<>(Arrays.asList("groceries","todo"));try{JSONArray j=new JSONArray(c.getSharedPreferences("lovi_lists",0).getString("ids","[]"));for(int i=0;i<j.length();i++){String s=j.getString(i);if(s.matches("custom_[a-f0-9]{32}")&&!a.contains(s))a.add(s);}}catch(Exception ignored){}return a;}
 static boolean valid(Context c,String id){return id!=null&&all(c).contains(id);}
 static String create(Context c,String name){String id="custom_"+UUID.randomUUID().toString().replace("-","");ArrayList<String> a=all(c);a.remove("todo");a.remove("groceries");a.add(id);Style.prefs(c,id).edit().putString("name",name).apply();c.getSharedPreferences("lovi_lists",0).edit().putString("ids",new JSONArray(a).toString()).apply();return id;}
 static String forWidget(Context c,int id){String s=c.getSharedPreferences("lovi_bindings",0).getString(""+id,"");return valid(c,s)?s:null;}
 static void bind(Context c,int id,String list){if(valid(c,list))c.getSharedPreferences("lovi_bindings",0).edit().putString(""+id,list).apply();}
 static void unbind(Context c,int id){c.getSharedPreferences("lovi_bindings",0).edit().remove(""+id).apply();}
}