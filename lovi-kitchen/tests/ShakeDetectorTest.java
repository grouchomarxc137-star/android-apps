package com.lovi.kitchen;
public final class ShakeDetectorTest {
 static void require(boolean value,String msg){if(!value)throw new AssertionError(msg);}
 public static void main(String[] args){
  ShakeDetector d=new ShakeDetector();long t=10000;
  for(int n=0;n<20;n++){require(!d.sample(0,0,9.81f,t),"stationary");t+=20;}
  // A gradual tilt does not count as a shake.
  for(int n=0;n<=40;n++){float a=n*.025f;require(!d.sample((float)(9.81*Math.sin(a)),0,(float)(9.81*Math.cos(a)),t),"slow tilt");t+=20;}
  d.reset();d.sample(0,0,9.81f,t+=20);require(!d.sample(12,0,9.81f,t+=20),"single impulse");
  require(!d.sample(0,0,9.81f,t+=80),"settle after bump");
  require(d.sample(-12,0,9.81f,t+=100),"opposite impulse fires");
  require(!d.sample(12,0,9.81f,t+=100),"cooldown");
  for(int i=0;i<100;i++){d.sample(0,0,9.81f,t+=20);}
  require(!d.sample(0,11,9.81f,t+=20),"first vertical impulse");
  require(d.sample(0,-11,9.81f,t+=100),"second shake fires");
  System.out.println("PASS: shake detector stationary/tilt/single impulse/opposite impulse/cooldown and repeat");
 }
}
