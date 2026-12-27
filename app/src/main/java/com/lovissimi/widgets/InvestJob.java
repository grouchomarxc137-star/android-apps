package com.lovissimi.widgets;
import android.app.job.*;
public class InvestJob extends JobService{
 @Override public boolean onStartJob(JobParameters p){InvestData.WORK.execute(()->{try{InvestData.refresh(this);InvestWidget.refresh(this);}catch(RuntimeException e){LoviApplication.record(this,e);}finally{jobFinished(p,false);}});return true;}
 @Override public boolean onStopJob(JobParameters p){return false;}
}