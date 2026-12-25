package com.lovissimi.widgets;
import java.util.*;
public class Performance24Test {
 static void require(boolean good,String message){if(!good)throw new AssertionError(message);}
 static Performance24.Point p(long t,double v,double u,double r,double cost){return new Performance24.Point(t,v,u,r,cost);}
 static InvestData.Snapshot snapshot(long t,long account,String cur,boolean demo){InvestData.Snapshot s=new InvestData.Snapshot(1000,10,990,cur,t,demo);s.account=account;return s;}
 public static void main(String[] args){
  long now=4*Performance24.DAY,target=now-Performance24.DAY,m=60000L;
  Performance24.Point before=p(target-30*m,1000,0,0,1000),after=p(target+10*m,1000,0,0,1000);
  require(Performance24.baseline(Arrays.asList(before,after),now)==after,"nearest delayed sample");
  require(Performance24.baseline(Arrays.asList(before,p(target+30*m,1000,0,0,1000)),now)==before,"tie uses older sample");
  require(Performance24.baseline(Arrays.asList(p(target+46*m,1000,0,0,1000),p(now,1000,0,0,1000)),now)==null,"no invented baseline");
  Performance24.Result r=Performance24.calculate(p(target,1000,0,0,1000),p(now,1210,10,0,1200),Arrays.asList(new Performance24.Flow(target+Performance24.DAY/2,200)));
  require(Math.abs(r.profit-10)<0.001&&Math.abs(r.percent-10.0/11)<0.001,"buy capital weighted");
  r=Performance24.calculate(p(target,1000,0,0,1000),p(now,810,0,10,800),Arrays.asList(new Performance24.Flow(target+Performance24.DAY/2,-200)));
  require(Math.abs(r.profit-10)<0.001&&Math.abs(r.percent-10.0/9)<0.001,"sell capital weighted");
  try{Performance24.calculate(p(target,1000,0,0,1000),p(now,1200,0,0,1200),Collections.emptyList());throw new AssertionError("unreconciled data accepted");}catch(IllegalArgumentException expected){}
  InvestData.Snapshot previous=snapshot(target,42,"EUR",false);previous.dailyProfit=10;previous.dailyPercent=1;previous.dailyTime=target;previous.dailyReference=target-Performance24.DAY;
  InvestData.Snapshot pending=snapshot(now,42,"EUR",false);InvestData.retainLastDaily(pending,previous);
  require(pending.value==1000&&pending.dailyProfit==10&&pending.dailyPercent==1&&pending.dailyTime==target&&pending.dailyReference==previous.dailyReference&&pending.dailyStale,"keep cached pair and original timestamp");
  InvestData.Snapshot next=snapshot(now+m,42,"EUR",false);InvestData.retainLastDaily(next,pending);
  require(next.dailyStale&&next.dailyTime==target,"repeated failure must not reset cache age");
  InvestData.Snapshot fresh=snapshot(now,42,"EUR",false);fresh.dailyProfit=-1;fresh.dailyPercent=-.1;fresh.dailyTime=now;InvestData.retainLastDaily(fresh,previous);
  require(!fresh.dailyStale&&fresh.dailyProfit==-1&&fresh.dailyTime==now,"fresh result replaces cache");
  for(InvestData.Snapshot other:Arrays.asList(snapshot(now,43,"EUR",false),snapshot(now,42,"USD",false),snapshot(now,42,"EUR",true),snapshot(now,-1,"EUR",false),snapshot(target-1,42,"EUR",false))){
   InvestData.retainLastDaily(other,previous);require(Double.isNaN(other.dailyPercent)&&!other.dailyStale,"no cross-account or invalid-time fallback");
  }
  System.out.println("PASS: delayed references, buy/sell, reconciliation, cached results, fresh recovery, account isolation.");
 }
}
