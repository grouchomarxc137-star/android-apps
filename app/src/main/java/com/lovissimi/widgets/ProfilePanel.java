package com.lovissimi.widgets;

import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.PersistableBundle;
import android.view.WindowManager;
import android.widget.Toast;
import org.json.JSONObject;

/** Inline account controls. A sign-in secret is never cached in WebView storage or logged. */
final class ProfilePanel {
 static final int CONFIRM=411;
 final WorkspaceActivity a;
 String visible="";
 boolean busy,authPending;
 int request;
 final Runnable hideLater=()->hide();
 ProfilePanel(WorkspaceActivity activity){a=activity;}
 boolean active(){return a.foreground&&!a.quick&&!a.recovering&&a.web!=null&&!a.isFinishing()&&!a.isDestroyed();}
 void event(String payload){
  if(a.web!=null&&!a.isDestroyed())try{a.web.evaluateJavascript("window.loviProfileCodeResult?.("+payload+")",null);}catch(RuntimeException ignored){}
 }
 void requestCode(){
  if(!active()||busy)return;
  boolean saved;
  try{saved=LoviSync.hasAccessCode(a);}catch(RuntimeException e){fail("Could not read the saved code");return;}
  if(saved){
   KeyguardManager km=a.getSystemService(KeyguardManager.class);
   try{if(km!=null&&km.isDeviceSecure()){
    Intent confirm=km.createConfirmDeviceCredentialIntent("Reveal Lovi profile code","Confirm your screen lock");
    if(confirm!=null){authPending=true;busy=true;a.startActivityForResult(confirm,CONFIRM);return;}
   }}catch(RuntimeException e){authPending=false;busy=false;fail("Could not confirm your phone lock");return;}
  }
  load();
 }
 void result(int result){
  authPending=false;busy=false;
  if(result==android.app.Activity.RESULT_OK)a.handler.postDelayed(()->{if(active())load();else fail("Try again");},200);
  else fail("Reveal cancelled");
 }
 void load(){
  if(!active())return;busy=true;final int id=++request;
  Context c=a.getApplicationContext();
  new Thread(()->{
   String code="",error=null;long expires=0;boolean temporary=false;
   try{
    if(LoviSync.hasAccessCode(c)){
     try{code=LoviSync.readAccessCode(c);}catch(Exception ignored){}
    }
    if(code.isEmpty()){
     String actor=LoviData.account(c),encrypted=LoviData.encryptedToken(c);
     if(!LoviData.profile(actor)||encrypted.isEmpty())throw new IllegalStateException("Reconnect your profile first");
     JSONObject response=LoviSync.request("access-code",LoviData.obj(),LoviSync.decrypt(encrypted));
     code=response.optString("code");expires=response.optLong("expires");temporary=true;
     if(!actor.equals(response.optString("actor"))||!code.matches("LV-[A-Za-z0-9_-]{24}")||expires<=System.currentTimeMillis())throw new IllegalStateException("Invalid sign-in code");
    }
   }catch(LoviSync.Unauthorized e){error="Your session expired. Reconnect your profile.";}
   catch(Exception e){error="Could not get your code. Try again online.";}
   final String value=code,problem=error;final boolean temp=temporary;final long expiry=expires;
   a.runOnUiThread(()->{
    if(id!=request)return;busy=false;if(!active())return;
    if(problem!=null){fail(problem);return;}
    visible=value;a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    event(LoviData.obj("ok",true,"code",value,"temporary",temp,"expires",expiry).toString());
    a.handler.removeCallbacks(hideLater);a.handler.postDelayed(hideLater,30000);
   });
  },"lovi-profile-code").start();
 }
 void fail(String error){busy=false;event(LoviData.obj("ok",false,"error",error).toString());}
 void copy(){
  if(!active()||visible.isEmpty())return;
  try{ClipboardManager cm=a.getSystemService(ClipboardManager.class);if(cm==null)return;ClipData clip=ClipData.newPlainText("Lovi sign-in code",visible);PersistableBundle meta=new PersistableBundle();meta.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(meta);cm.setPrimaryClip(clip);Toast.makeText(a,"Code copied",Toast.LENGTH_SHORT).show();hide();}
  catch(RuntimeException e){Toast.makeText(a,"Could not copy code",Toast.LENGTH_SHORT).show();}
 }
 void hide(){
  ++request;busy=false;visible="";a.handler.removeCallbacks(hideLater);a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);event("{\"hidden\":true}");
 }
 void pause(){if(!authPending)hide();}
}
