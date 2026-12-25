package com.lovissimi.widgets;
import android.content.*; import org.json.*; import java.util.*;
final class Store {
 static synchronized ArrayList<String> read(Context c,String list){ArrayList<String> a=new ArrayList<>();try{JSONArray j=new JSONArray(c.getSharedPreferences(list,0).getString("items","[]"));for(int i=0;i<j.length();i++)a.add(j.getString(i));}catch(JSONException e){}return a;}
 static synchronized void add(Context c,String list,String s){if(!Lists.valid(c,list))return;ArrayList<String>a=read(c,list);a.add(s);save(c,list,a);}
 static synchronized void remove(Context c,String list,String s){if(!Lists.valid(c,list))return;ArrayList<String>a=read(c,list);if(a.remove(s)){ArrayList<String> h=history(c,list);h.add(0,s);c.getSharedPreferences(list,0).edit().putString("items",new JSONArray(a).toString()).putString("history",new JSONArray(h).toString()).apply();}}
 static void save(Context c,String list,ArrayList<String>a){c.getSharedPreferences(list,0).edit().putString("items",new JSONArray(a).toString()).apply();} 
 static synchronized ArrayList<String> history(Context c,String list){ArrayList<String> a=new ArrayList<>();try{JSONArray j=new JSONArray(c.getSharedPreferences(list,0).getString("history","[]"));for(int i=0;i<j.length();i++)a.add(j.getString(i));}catch(JSONException e){}return a;}
 static synchronized void resolve(Context c,String list,int index,boolean restore){if(!Lists.valid(c,list))return;ArrayList<String> h=history(c,list);if(index<0||index>=h.size())return;String item=h.remove(index);ArrayList<String> a=read(c,list);if(restore)a.add(item);c.getSharedPreferences(list,0).edit().putString("items",new JSONArray(a).toString()).putString("history",new JSONArray(h).toString()).apply();}
}