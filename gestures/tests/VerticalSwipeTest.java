package com.lovissimi.gestures;
public class VerticalSwipeTest {
 static void eq(int got,int wanted){if(got!=wanted)throw new AssertionError(got+" != "+wanted);}
 static void yes(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] args){
  VerticalSwipe s=new VerticalSwipe(35,125);
  eq(s.update(1,-8),-1);eq(s.update(3,-40),0);eq(s.finish(5,-55),0);yes(!s.isLong(-55));
  s.reset();eq(s.update(4,14),-1);eq(s.update(8,150),2);yes(s.isLong(150));
  s.reset();eq(s.update(24,2),-1);eq(s.finish(80,100),-1);
  s.reset();eq(s.finish(75,12),-1);
  s.reset();eq(s.update(4,12),-1);eq(s.update(15,42),2);eq(s.finish(28,52),2);
  s.reset();eq(s.update(0,20),-1);eq(s.finish(0,29),-1);
  s.reset();eq(s.finish(0,-150),0);s.reset();eq(s.finish(0,50),2);
  s.reset();eq(s.update(5,-50),0);eq(s.finish(4,-5),-1);
  for(int i=0;i<1000;i++){s.reset();eq(s.finish(4,(i%2==0?1:-1)*60),i%2==0?2:0);}
  System.out.println("Vertical swipe regression checks passed");
 }
}
