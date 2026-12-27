package com.lovissimi.widgets;
import android.content.*;
public class WidgetUndoReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent i){if("com.lovissimi.WIDGET_UNDO".equals(i.getAction()))WidgetUndo.finishDue(c);}
}
