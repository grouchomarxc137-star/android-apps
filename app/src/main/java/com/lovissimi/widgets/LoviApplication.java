package com.lovissimi.widgets;

import android.app.Application;
import android.content.Context;
import android.os.Build;
import java.io.*;
import java.util.List;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;

/** Local-only crash detail, with no exception messages, list content or credentials. */
public class LoviApplication extends Application{
 @Override public void onCreate(){
  super.onCreate();
  final Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   try{record(this,error,true);}catch(Throwable ignored){}
   if(previous!=null)previous.uncaughtException(thread,error);else android.os.Process.killProcess(android.os.Process.myPid());
  });
 }
 static void record(Context c,Throwable failure){record(c,failure,false);}
 static void record(Context c,Throwable failure,boolean fatal){
  try(FileWriter out=new FileWriter(new File(c.getFilesDir(),"lovi_last_crash.txt"),false)){
   out.write("Lovi Widget diagnostic ("+(fatal?"uncaught crash":"handled background error")+")\nAndroid API "+Build.VERSION.SDK_INT+"\n");
   for(int cause=0;failure!=null&&cause<4;cause++,failure=failure.getCause()){
    out.write(failure.getClass().getName()+"\n");
    StackTraceElement[] frames=failure.getStackTrace();
    for(int i=0;i<Math.min(28,frames.length);i++)out.write("  "+frames[i].getClassName()+"."+frames[i].getMethodName()+":"+frames[i].getLineNumber()+"\n");
   }
  }catch(Exception ignored){}
 }
 static String report(Context c){
  StringBuilder b=new StringBuilder("Lovi Widget | Android API "+Build.VERSION.SDK_INT+"\n");
  try{b.append("App ").append(c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName).append("\n");}catch(Exception ignored){}
  if(Build.VERSION.SDK_INT>=30)try{
   ActivityManager m=c.getSystemService(ActivityManager.class);
   List<ApplicationExitInfo> exits=m.getHistoricalProcessExitReasons(c.getPackageName(),0,5);
   for(ApplicationExitInfo info:exits){int reason=info.getReason();if(reason==ApplicationExitInfo.REASON_CRASH||reason==ApplicationExitInfo.REASON_CRASH_NATIVE||reason==ApplicationExitInfo.REASON_ANR){b.append("Previous exit: reason ").append(reason).append(", status ").append(info.getStatus()).append("\n");break;}}
  }catch(Exception ignored){}
  File f=new File(c.getFilesDir(),"lovi_last_crash.txt");
  if(f.isFile())try(BufferedReader r=new BufferedReader(new FileReader(f))){String line;int n=0;while((line=r.readLine())!=null&&n++<120)b.append(line).append("\n");}catch(Exception ignored){}
  else b.append("No Java crash trace saved in this version.\n");
  return b.toString();
 }
}
