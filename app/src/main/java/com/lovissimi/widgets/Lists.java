package com.lovissimi.widgets;
import android.content.*;import java.util.*;import org.json.*;
final class Lists{
 static ArrayList<String> all(Context c){
  SharedPreferences prefs=c.getSharedPreferences("lovi_lists",0);
  ArrayList<String> a=new ArrayList<>();
  if(!prefs.getBoolean("deleted_groceries",false))a.add("groceries");
  if(!prefs.getBoolean("deleted_todo",false))a.add("todo");
  try{JSONArray j=new JSONArray(prefs.getString("ids","[]"));for(int i=0;i<j.length();i++){String s=j.getString(i);if(s.matches("custom_[a-f0-9]{32}")&&!a.contains(s))a.add(s);}}catch(Exception ignored){}return a;
 }
 static boolean valid(Context c,String id){return id!=null&&all(c).contains(id);}
 static synchronized String create(Context c,String name){String id="custom_"+UUID.randomUUID().toString().replace("-","");ArrayList<String> a=all(c);a.remove("todo");a.remove("groceries");a.add(id);Style.prefs(c,id).edit().putString("name",name).apply();c.getSharedPreferences("lovi_lists",0).edit().putString("ids",new JSONArray(a).toString()).apply();return id;}
 static synchronized boolean delete(Context c,String id){
  if(!valid(c,id))return false;
  ArrayList<String> a=all(c);a.remove(id);a.remove("todo");a.remove("groceries");
  SharedPreferences.Editor e=c.getSharedPreferences("lovi_lists",0).edit().putString("ids",new JSONArray(a).toString());
  if(id.equals("todo")||id.equals("groceries"))e.putBoolean("deleted_"+id,true);
  if(!e.commit())return false;
  c.getSharedPreferences(id,0).edit().clear().commit();Style.prefs(c,id).edit().clear().commit();
  SharedPreferences bindings=c.getSharedPreferences("lovi_bindings",0);
  SharedPreferences.Editor b=bindings.edit();
  for(Map.Entry<String,?> entry:bindings.getAll().entrySet())if(id.equals(entry.getValue()))b.remove(entry.getKey());
  b.apply();return true;
 }
 static String forWidget(Context c,int id){String s=c.getSharedPreferences("lovi_bindings",0).getString(""+id,"");return valid(c,s)?s:null;}
 static String forProvider(Context c,int id,Class<?> provider){
  String chosen=forWidget(c,id);
  if(chosen!=null||provider==CustomList.class)return chosen;
  String fixed=provider==Todo.class?"todo":"groceries";return valid(c,fixed)?fixed:null;
 }
 static void bind(Context c,int id,String list){if(valid(c,list))c.getSharedPreferences("lovi_bindings",0).edit().putString(""+id,list).apply();}
 static void unbind(Context c,int id){c.getSharedPreferences("lovi_bindings",0).edit().remove(""+id).apply();}
}
