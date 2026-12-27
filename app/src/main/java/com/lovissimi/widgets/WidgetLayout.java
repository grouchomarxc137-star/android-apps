package com.lovissimi.widgets;

import android.appwidget.AppWidgetManager;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Both providers use the same host dimensions and layout rules. */
final class WidgetLayout {
 interface Renderer { RemoteViews build(WidgetGeometry geometry,int bitmapLimit); }
 static RemoteViews build(AppWidgetManager manager,int id,boolean lovi,boolean accent,int panelId,int accentId,Renderer renderer){
  Bundle options=manager.getAppWidgetOptions(id);
  if(!lovi&&Build.VERSION.SDK_INT>=31){
   // Match Trading 212's existing responsive centered-square layout.
   ArrayList<SizeF> sizes=options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
   if(sizes!=null&&!sizes.isEmpty()&&sizes.size()<=16){
    Map<SizeF,RemoteViews> variants=new LinkedHashMap<>();
    // Bound the combined bitmap memory for launchers reporting many sizes.
    int bitmapLimit=Math.min(512,(int)(1024/Math.sqrt(sizes.size())));
    for(SizeF size:sizes){
     if(size==null||!Float.isFinite(size.getWidth())||!Float.isFinite(size.getHeight())||size.getWidth()<=0||size.getHeight()<=0)continue;
     WidgetGeometry g=new WidgetGeometry(size.getWidth(),size.getHeight(),false,false);
     variants.put(size,apply(renderer.build(g,bitmapLimit),g,panelId,accentId));
    }
    if(!variants.isEmpty())return new RemoteViews(variants);
   }
  }
  // Lovi retains the original portrait (min width / max height) calculation.
  // This is also a fallback on launchers that do not supply responsive sizes.
  WidgetGeometry g=new WidgetGeometry(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0),
    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,0),lovi,accent);
  return apply(renderer.build(g,512),g,panelId,accentId);
 }
 private static RemoteViews apply(RemoteViews v,WidgetGeometry g,int panel,int accent){
  v.setViewVisibility(accent,View.GONE);
  if(Build.VERSION.SDK_INT>=31&&g.measured){
   if(!g.lovi)v.setViewLayoutWidth(panel,g.panelWidth,TypedValue.COMPLEX_UNIT_DIP);
   v.setViewLayoutHeight(panel,g.panelHeight,TypedValue.COMPLEX_UNIT_DIP);
   if(g.lovi){
    v.setViewLayoutMargin(panel,RemoteViews.MARGIN_TOP,g.panelTop,TypedValue.COMPLEX_UNIT_DIP);
    if(g.showAccent){
     v.setViewLayoutMargin(accent,RemoteViews.MARGIN_TOP,g.accentTop,TypedValue.COMPLEX_UNIT_DIP);
     v.setViewVisibility(accent,View.VISIBLE);
    }
   }
  }
  return v;
 }
}
