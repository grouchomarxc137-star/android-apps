package com.lovi.kitchen;

/** Detect two brisk, opposite movement impulses rather than one large spike. */
final class ShakeDetector {
 private float gx,gy,gz,px,py,pz;
 private long lastSample, firstImpulse, lastFire=-2000;
 private boolean initialized, peakArmed=true;
 void reset(){initialized=false;firstImpulse=0;lastSample=0;peakArmed=true;}
 boolean sample(float x,float y,float z,long time){
  if(!initialized||time-lastSample>500){
   gx=x;gy=y;gz=z;lastSample=time;initialized=true;firstImpulse=0;peakArmed=true;return false;
  }
  long dt=Math.max(1,time-lastSample);lastSample=time;
  float alpha=(float)Math.exp(-dt/180.0);
  gx=alpha*gx+(1-alpha)*x;gy=alpha*gy+(1-alpha)*y;gz=alpha*gz+(1-alpha)*z;
  float dx=x-gx,dy=y-gy,dz=z-gz,mag=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
  if(mag<3.6f){peakArmed=true;return false;}
  if(time-lastFire<1700||mag<6.7f)return false;
  float dot=dx*px+dy*py+dz*pz,prev=(float)Math.sqrt(px*px+py*py+pz*pz);
  // Opposite impulses can arrive without a low-magnitude sample between them.
  boolean reverse=firstImpulse>0&&prev>0&&dot<-.20f*mag*prev;
  if(!peakArmed&&!reverse)return false;
  peakArmed=false;
  if(reverse&&time-firstImpulse>=65&&time-firstImpulse<=780){
   firstImpulse=0;lastFire=time;return true;
  }
  if(firstImpulse==0||time-firstImpulse>780||peakArmed){firstImpulse=time;px=dx;py=dy;pz=dz;}
  // If a second movement wasn't opposite, preserve the first peak until the time window expires.
  return false;
 }
}
