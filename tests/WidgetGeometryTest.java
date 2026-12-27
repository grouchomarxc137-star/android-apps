package com.lovissimi.widgets;
public class WidgetGeometryTest {
 static void require(boolean good,String message){if(!good)throw new AssertionError(message);}
 public static void main(String[] args){
  require(WidgetGeometry.defaultLovi("groceries")&&WidgetGeometry.defaultLovi("todo")&&WidgetGeometry.defaultLovi("custom_123")&&!WidgetGeometry.defaultLovi("invest"),"Preserve installed defaults");
  WidgetGeometry lovi=new WidgetGeometry(140,167,true,true),standard=new WidgetGeometry(140,167,false,true);
  require(lovi.panelWidth==140&&lovi.panelHeight==140&&lovi.panelTop==5&&lovi.accentTop==153&&lovi.showAccent,"Original Lovi top spacing and decorative line");
  require(standard.panelWidth==140&&standard.panelHeight==140&&standard.panelTop==13.5f&&!standard.showAccent,"Standard centered, no decorative line");
  WidgetGeometry wide=new WidgetGeometry(180,120,false,true);
  require(wide.panelWidth==120&&wide.panelHeight==120&&wide.panelTop==0,"Standard stays square in landscape");
  WidgetGeometry wideLovi=new WidgetGeometry(180,120,true,true);
  require(wideLovi.panelWidth==180&&wideLovi.panelHeight==120&&!wideLovi.showAccent,"Lovi maintains original width rules");
  require(!new WidgetGeometry(140,158,true,true).showAccent,"Line never overflows");
  require(new WidgetGeometry(140,159,true,true).showAccent,"Line fits at threshold");
  require(!new WidgetGeometry(140,170,true,false).showAccent,"Remember decorative line preference");
  require(new WidgetGeometry(140,144,true,true).panelTop==0,"No offset when insufficient space");
  require(!new WidgetGeometry(0,0,true,true).measured&&!new WidgetGeometry(0,0,true,true).showAccent,"Unknown dimensions are safe");
  System.out.println("WidgetGeometry: all cases passed");
 }
}
