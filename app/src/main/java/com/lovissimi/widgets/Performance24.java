package com.lovissimi.widgets;
import java.util.*;
final class Performance24 {
 static final long DAY=86400000L, MAX_GAP=45*60000L;
 static final class Point {
  final long time; final double value,unrealized,realized,cost;
  Point(long t,double v,double u,double r,double c){time=t;value=v;unrealized=u;realized=r;cost=c;}
 }
 static final class Flow {final long time;final double amount;Flow(long t,double a){time=t;amount=a;}}
 static final class Result {final double profit,percent;Result(double p,double r){profit=p;percent=r;}}
 static Point baseline(List<Point> points,long now){long target=now-DAY;Point best=null;long gap=MAX_GAP+1;for(Point p:points){if(p.time<=0||p.time>=now)continue;long distance=Math.abs(p.time-target);if(distance<=MAX_GAP&&(distance<gap||(distance==gap&&best!=null&&p.time<best.time))){best=p;gap=distance;}}return best;}
 static Result calculate(Point start,Point end,List<Flow> flows){
  if(end.time<=start.time)throw new IllegalArgumentException("Invalid interval");
  double net=0,weighted=0,gross=0;
  for(Flow f:flows){if(!Double.isFinite(f.amount)||f.time<=start.time||f.time>end.time)throw new IllegalArgumentException("Invalid trade");net+=f.amount;gross+=Math.abs(f.amount);weighted+=f.amount*(end.time-f.time)/(double)(end.time-start.time);}
  double profit=end.value-start.value-net,capital=start.value+weighted;
  // Independently reconcile reported realised and unrealised P/L; if trade history
  // is delayed, corporate actions occur, or data disagree, never invent a return.
  double reported=(end.unrealized-start.unrealized)+(end.realized-start.realized);
  double tolerance=Math.max(2,0.002*gross);
  if(!Double.isFinite(profit)||!Double.isFinite(reported)||Math.abs(profit-reported)>tolerance||(flows.isEmpty()&&Math.abs(end.cost-start.cost)>0.05))throw new IllegalArgumentException("Account and trade history not reconciled");
  return new Result(profit,capital>0?100*profit/capital:Double.NaN);
 }
}
