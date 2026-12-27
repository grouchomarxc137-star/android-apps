package com.lovissimi.widgets;

import android.app.job.*;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;

/** Fixed HTTPS destination; the device's session is encrypted with its own Keystore key. */
final class LoviSync {
 static final String ORIGIN="https://lovi-lists-web-apps.up.railway.app",ALIAS="lovi_lists_session_v1";
 static final int PERIODIC=21231,NOW=21232;
 static final ExecutorService WORK=Executors.newSingleThreadExecutor();
 static final AtomicBoolean queued=new AtomicBoolean();
 static final ExecutorService RENDER=Executors.newSingleThreadExecutor();
 static javax.crypto.SecretKey key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias(ALIAS)){KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());g.generateKey();}
  return (javax.crypto.SecretKey)ks.getKey(ALIAS,null);
 }
 static String encrypt(String value)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());return Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+"."+Base64.encodeToString(c.doFinal(value.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);}
 static String decrypt(String value)throws Exception{String[] a=value.split("\\.");Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(a[0],Base64.NO_WRAP)));return new String(c.doFinal(Base64.decode(a[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);}
 static final class Unauthorized extends IOException{}
 static JSONObject request(String path,JSONObject body,String token)throws Exception{
  if(!path.equals("login")&&!path.equals("sync")&&!path.equals("access-code"))throw new IOException("Invalid request");
  HttpsURLConnection h=(HttpsURLConnection)new URL(ORIGIN+"/api/"+path).openConnection();
  try{
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(7000);h.setReadTimeout(12000);h.setUseCaches(false);h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");h.setRequestProperty("Accept","application/json");
   if(!token.isEmpty())h.setRequestProperty("Authorization","Bearer "+token);
   byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);if(bytes.length>1024*1024)throw new IOException("Too many pending changes");h.setFixedLengthStreamingMode(bytes.length);
   try(OutputStream out=h.getOutputStream()){out.write(bytes);}
   int status=h.getResponseCode();if(status==401)throw new Unauthorized();if(status!=200)throw new IOException("Service unavailable");
   String type=h.getContentType();if(type==null||!type.startsWith("application/json"))throw new IOException("Invalid response");
   try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>8*1024*1024)throw new IOException("Response too large");out.write(b,0,n);}JSONObject result=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));if(!result.optBoolean("ok"))throw new IOException("Request failed");return result;}
  }finally{h.disconnect();}
 }
 static SharedPreferences accessPrefs(Context c){return c.getSharedPreferences("lovi_private_access_v1",0);}
 static void saveAccessCode(Context c,String actor,String code)throws Exception{if(!actor.equals(LoviData.account(c)))throw new IOException("Wrong profile");if(!accessPrefs(c).edit().putString("actor",actor).putString("code",encrypt(code)).commit())throw new IOException("Could not save code");}
 static boolean hasAccessCode(Context c){return LoviData.profile(LoviData.account(c))&&LoviData.account(c).equals(accessPrefs(c).getString("actor",""))&&!accessPrefs(c).getString("code","").isEmpty();}
 static String readAccessCode(Context c)throws Exception{if(!hasAccessCode(c))return "";try{return decrypt(accessPrefs(c).getString("code",""));}catch(Exception e){accessPrefs(c).edit().clear().commit();throw e;}}
 interface Saved{void done(String error);}
 static void rememberAccessCode(Context context,String code,Saved callback){
  Context c=context.getApplicationContext();String actor=LoviData.account(c);if(!LoviData.profile(actor)||code==null||code.isEmpty()||code.length()>256){callback.done("Enter a valid code");return;}
  WORK.execute(()->{try{
   JSONObject r=request("login",LoviData.obj("actor",actor,"code",code,"native",true),"");String token=r.optString("token");
   if(!actor.equals(r.optString("actor"))||!token.matches("[A-Za-z0-9_-]{43}"))throw new IOException("Invalid session");
   LoviData.link(c,actor,encrypt(token));if(!r.optBoolean("temporary"))saveAccessCode(c,actor,code);schedule(c);callback.done(null);sync(c);
  }catch(Unauthorized e){callback.done("Incorrect profile code");}catch(Exception e){callback.done("Could not verify the code. Try again online.");}});
 }
 static void connect(Context context,String profile,String code){
  Context c=context.getApplicationContext();if(!LoviData.profile(profile)||code==null||code.isEmpty()||code.length()>256)return;
  String existing=LoviData.account(c);if(!existing.isEmpty()&&!existing.equals(profile)){LoviData.status(c,"Use the original profile",true);return;}
  LoviData.status(c,"Connecting…",false);
  WORK.execute(()->{try{
   JSONObject r=request("login",LoviData.obj("actor",profile,"code",code,"native",true),"");
   String token=r.optString("token");if(!r.optString("actor").equals(profile)||!token.matches("[A-Za-z0-9_-]{43}"))throw new IOException("Invalid session");
   LoviData.link(c,profile,encrypt(token));if(!r.optBoolean("temporary"))try{saveAccessCode(c,profile,code);}catch(Exception ignored){}schedule(c);sync(c);
  }catch(Unauthorized e){LoviData.status(c,"Incorrect profile or access code",true);}catch(IllegalArgumentException e){LoviData.status(c,e.getMessage(),true);}catch(Exception e){LoviData.status(c,"Could not connect. Try again.",true);}finally{refresh(c);}});
 }
 static void kick(Context context){Context c=context.getApplicationContext();if(!queued.compareAndSet(false,true))return;WORK.execute(()->{try{sync(c);}catch(RuntimeException e){LoviApplication.record(c,e);}finally{queued.set(false);}});}
 static void sync(Context c){
  boolean changed=false;
  try{
   changed=WidgetUndo.flush(c);changed=LoviData.prune(c)||changed;
   if(LoviData.account(c).isEmpty())return;
   if(LoviData.snapshot(c).optBoolean("needsAuth"))return;
   String encrypted=LoviData.encryptedToken(c);if(encrypted.isEmpty()){LoviData.status(c,"Sign in again",true);return;}
   String token;try{token=decrypt(encrypted);}catch(Exception e){LoviData.status(c,"Sign in again",true);return;}
   for(int n=0;n<8;n++){
    JSONObject body=LoviData.request(c);
    // Keep requests under the server's bounded body limit even if many lists were imported.
    JSONArray ops=body.optJSONArray("ops");while(body.toString().getBytes(StandardCharsets.UTF_8).length>900000&&ops.length()>1)ops.remove(ops.length()-1);
    JSONObject result=request("sync",body,token);
    changed=LoviData.accept(c,result)||changed;
    if(LoviData.snapshot(c).optInt("pending")==0||result.optJSONArray("acked")==null||result.optJSONArray("acked").length()==0)break;
   }
  }catch(Unauthorized e){LoviData.status(c,"Sign in again",true);}catch(Exception e){try{LoviData.status(c,"Offline · changes saved",false);}catch(RuntimeException storeError){android.util.Log.w("LoviStartup","local state unavailable");}}finally{if(changed)refresh(c);else try{LoviReminders.plan(c);}catch(RuntimeException e){android.util.Log.w("LoviStartup","reminder maintenance deferred");}}
 }
 static void changed(Context context){Context c=context.getApplicationContext();RENDER.execute(()->{try{refresh(c);schedule(c);}catch(RuntimeException e){LoviApplication.record(c,e);}});kick(c);}
 static void refresh(Context c){try{Groceries.refresh(c);}catch(Exception ignored){}try{LoviReminders.plan(c);}catch(Exception ignored){}}
 static void schedule(Context c){
  JobScheduler scheduler=c.getSystemService(JobScheduler.class);if(scheduler==null)return;
  if(LoviData.account(c).isEmpty()){scheduler.cancel(PERIODIC);return;}
  if(scheduler.getPendingJob(PERIODIC)==null)scheduler.schedule(new JobInfo.Builder(PERIODIC,new ComponentName(c,LoviSyncJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(15*60*1000L).setPersisted(true).build());
 }
}
