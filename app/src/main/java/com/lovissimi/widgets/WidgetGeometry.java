package com.lovissimi.widgets;

/** Shared geometry, in dp, for both list and investment widgets. */
final class WidgetGeometry {
 final boolean lovi, measured;
 final float width, height, panelWidth, panelHeight, panelTop, accentTop;
 final boolean showAccent;
 static boolean defaultLovi(String widget){return !"invest".equals(widget);}
 WidgetGeometry(float width,float height,boolean lovi,boolean accent){
  this.lovi=lovi;
  measured=Float.isFinite(width)&&width>0;
  this.width=measured?width:140;
  this.height=Float.isFinite(height)&&height>0?height:this.width;
  float side=Math.min(this.width,this.height);
  panelWidth=lovi?this.width:side;
  panelHeight=side;
  float spare=this.height-side;
  // Preserve the original HONOR/Lovi spacing, including its optional line.
  panelTop=lovi?(spare>=5?5:0):spare/2;
  accentTop=side+8+panelTop;
  showAccent=measured&&lovi&&accent&&spare>=14+panelTop;
 }
}
