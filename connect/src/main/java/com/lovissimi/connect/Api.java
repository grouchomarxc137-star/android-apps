package com.lovissimi.connect;
import android.content.*;import android.os.*;import java.net.*;import java.io.*;import java.nio.charset.StandardCharsets;import javax.net.ssl.HttpsURLConnection;import org.json.*;
final class Api {
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("connect",0);}
 static JSONObject obj(Object... pairs){JSONObject j=new JSONObject();try{for(int i=0;i<pairs.length;i+=2)j.put((String)pairs[i],pairs[i+1]);}catch(Exception e){throw new IllegalArgumentException(e);}return j;}
 static String endpoint(String raw)throws Exception{URI u=new URI(raw.trim());if(!"https".equals(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||!(u.getPath().isEmpty()||u.getPath().equals("/")))throw new Exception("Enter a trusted HTTPS server address.");return "https://"+u.getAuthority();}
 static JSONObject call(Context c,String path,JSONObject body)throws Exception{
  String base=endpoint(prefs(c).getString("server",""));HttpsURLConnection h=(HttpsURLConnection)new URL(base+path).openConnection();h.setInstanceFollowRedirects(false);h.setConnectTimeout(4000);h.setReadTimeout(5000);h.setRequestProperty("Accept","application/json");
  String token=prefs(c).getString("token","");if(!token.isEmpty())h.setRequestProperty("Authorization","Bearer "+token);
  try{if(body!=null){h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");try(OutputStream out=h.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}}
   int code=h.getResponseCode();InputStream in=code<400?h.getInputStream():h.getErrorStream();ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null)try(InputStream src=in){byte[] buf=new byte[4096];int n;while((n=src.read(buf))!=-1){if(out.size()+n>1000000)throw new IOException("Response too large");out.write(buf,0,n);}}
   JSONObject j=new JSONObject(out.toString("UTF-8"));if(code<200||code>=300)throw new Exception(j.optString("error","Server error "+code));return j;
  }finally{h.disconnect();}
 }
 static boolean linked(Context c){return !prefs(c).getString("token","").isEmpty();}
 static JSONObject send(Context c,String kind,String body)throws Exception{return call(c,"/send",obj("kind",kind,"body",body));}
 static int battery(Context c){BatteryManager b=(BatteryManager)c.getSystemService(Context.BATTERY_SERVICE);return b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);}
}
