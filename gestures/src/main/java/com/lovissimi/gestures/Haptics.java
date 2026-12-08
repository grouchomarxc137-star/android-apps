package com.lovissimi.gestures;
import android.content.Context;
import android.os.*;
import android.provider.Settings;
import android.view.View;
import android.view.HapticFeedbackConstants;

final class Haptics {
 static String last="Not tested";
 static boolean play(Context c,View view,boolean longer){
  if(!Prefs.get(c).getBoolean("haptic",true)){last="Disabled in Lovi";return false;}
  if(Settings.System.getInt(c.getContentResolver(),Settings.System.HAPTIC_FEEDBACK_ENABLED,1)==0){last="System touch feedback disabled";return false;}
  int strength=Prefs.get(c).getInt("haptic_strength",2);
  if(strength<3&&view!=null&&view.performHapticFeedback(strength==1?HapticFeedbackConstants.CLOCK_TICK:longer?HapticFeedbackConstants.CONFIRM:HapticFeedbackConstants.VIRTUAL_KEY)){last="View haptic requested";return true;}
  try{
   Vibrator v=Build.VERSION.SDK_INT>=31?c.getSystemService(VibratorManager.class).getDefaultVibrator():(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);
   if(v==null||!v.hasVibrator()){last="No vibrator available";return false;}
   int amplitude=v.hasAmplitudeControl()?(strength==1?85:strength==2?155:255):VibrationEffect.DEFAULT_AMPLITUDE;
   VibrationEffect effect=VibrationEffect.createOneShot(strength==1?16:strength==2?28:longer?55:42,amplitude);
   if(Build.VERSION.SDK_INT>=33)v.vibrate(effect,new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_TOUCH).build());
   else v.vibrate(effect,new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());
   last="Touch vibration requested ("+(strength==3?"Strong":strength==2?"Normal":"Soft")+")";return true;
  }catch(Exception e){last="Vibration error: "+e.getClass().getSimpleName();return false;}
 }
}
