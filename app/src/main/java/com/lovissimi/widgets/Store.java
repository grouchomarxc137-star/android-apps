package com.lovissimi.widgets;
import android.content.*; import org.json.*; import java.util.*;
final class Store {
 static synchronized ArrayList<String> read(Context c){ArrayList<String> a=new ArrayList<>();try{JSONArray j=new JSONArray(c.getSharedPreferences("groceries",0).getString("items","[]"));for(int i=0;i<j.length();i++)a.add(j.getString(i));}catch(JSONException e){}return a;}
 static synchronized void add(Context c,String s){ArrayList<String>a=read(c);a.add(s);save(c,a);}
 static synchronized void remove(Context c,String s){ArrayList<String>a=read(c);a.remove(s);save(c,a);}
 static void save(Context c,ArrayList<String>a){c.getSharedPreferences("groceries",0).edit().putString("items",new JSONArray(a).toString()).apply();}
}