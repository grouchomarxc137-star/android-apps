package com.lovissimi.widgets;
import android.content.*;
public class LoviReminderReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent i){if(WidgetPending.ACTION.equals(i.getAction())){PendingResult result=goAsync();WidgetPending.finishDueAsync(c,result::finish);return;}try{WidgetPending.recover(c);LoviReminders.handle(c,i);}catch(Exception ignored){}}
}
