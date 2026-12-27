package com.lovissimi.widgets;
import android.content.*;
public class LoviReminderReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent i){try{WidgetUndo.finishDue(c);LoviReminders.handle(c,i);}catch(Exception ignored){}}
}
