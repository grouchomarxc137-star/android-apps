package com.lovissimi.widgets;
import android.content.*;import java.util.*;
final class Lists{
 static ArrayList<String> all(Context c){return LoviData.all(c);}
 static boolean valid(Context c,String id){return id!=null&&all(c).contains(id);}
 static String create(Context c,String name){String id=LoviData.create(c,name);LoviSync.changed(c);return id;}
 static boolean delete(Context c,String id){if(!valid(c,id))return false;try{LoviData.delete(c,id);LoviSync.changed(c);return true;}catch(Exception e){return false;}}
 static String forWidget(Context c,int id){String s=c.getSharedPreferences("lovi_bindings",0).getString(""+id,"");return valid(c,s)?s:null;}
 static String forProvider(Context c,int id,Class<?> provider){
  String chosen=forWidget(c,id);
  if(chosen!=null||provider==CustomList.class)return chosen;
  String fixed=provider==Todo.class?"todo":"groceries";return valid(c,fixed)?fixed:null;
 }
 static void bind(Context c,int id,String list){if(valid(c,list))c.getSharedPreferences("lovi_bindings",0).edit().putString(""+id,list).apply();}
 static void unbind(Context c,int id){c.getSharedPreferences("lovi_bindings",0).edit().remove(""+id).apply();}
}
