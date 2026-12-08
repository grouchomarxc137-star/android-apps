package com.lovissimi.gestures;

/** Coordinates are relative to ACTION_DOWN, expressed in dp. */
final class VerticalSwipe {
 static final int NONE=-1, UP=0, DOWN=2;
 final float shortDistance,longDistance;
 boolean horizontal,vertical;
 VerticalSwipe(float shortDistance,float longDistance){
  this.shortDistance=Math.max(15,shortDistance);
  this.longDistance=Math.max(this.shortDistance+20,longDistance);
 }
 void reset(){horizontal=false;vertical=false;}
 int update(float dx,float dy){
  float x=Math.abs(dx),y=Math.abs(dy);
  if(!vertical&&x>=18&&x>y*1.35f)horizontal=true;
  if(horizontal)return NONE;
  if(y>=10&&y>=x*1.3f)vertical=true;
  if(!vertical||y<shortDistance||y<x*1.2f)return NONE;
  return dy<0?UP:DOWN;
 }
 int finish(float dx,float dy){return update(dx,dy);}
 boolean isLong(float dy){return Math.abs(dy)>=longDistance;}
}
