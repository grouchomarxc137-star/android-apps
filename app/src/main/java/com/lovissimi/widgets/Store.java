package com.lovissimi.widgets;
import android.content.*; import org.json.*; import java.util.*;
final class Store {
 static synchronized ArrayList<String> read(Context c,String list){ArrayList<String> a=new ArrayList<>();try{JSONArray j=new JSONArray(c.getSharedPreferences(list,0).getString("items","[]"));for(int i=0;i<j.length();i++)a.add(j.getString(i));}catch(JSONException e){}return a;}
 static synchronized void add(Context c,String list,String s){ArrayList<String>a=read(c,list);a.add(s);save(c,list,a);}
 static synchronized void remove(Context c,String list,String s){ArrayList<String>a=read(c,list);a.remove(s);save(c,list,a);}
 static void save(Context c,String list,ArrayList<String>a){c.getSharedPreferences(list,0).edit().putString("items",new JSONArray(a).toString()).apply();}
}