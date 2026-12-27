package com.lovissimi.widgets;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.Drawable;
final class WidgetIcons{
 static Bitmap tint(Context c,int resource,int color,int dp){
  int size=Math.max(1,Math.round(dp*c.getResources().getDisplayMetrics().density));
  Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);Drawable d=c.getDrawable(resource).mutate();d.setTint(color);d.setBounds(0,0,size,size);d.draw(new Canvas(b));return b;
 }
}
