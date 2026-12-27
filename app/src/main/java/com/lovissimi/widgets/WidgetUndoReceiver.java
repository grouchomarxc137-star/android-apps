package com.lovissimi.widgets;
import android.content.*;
public class WidgetUndoReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent i){try{if("com.lovissimi.WIDGET_UNDO".equals(i.getAction()))WidgetUndo.finishDue(c);}catch(RuntimeException e){LoviApplication.record(c,e);}}
}
