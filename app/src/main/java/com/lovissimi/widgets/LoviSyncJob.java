package com.lovissimi.widgets;
import android.app.job.*;
public class LoviSyncJob extends JobService {
 @Override public boolean onStartJob(JobParameters p){LoviSync.WORK.execute(()->{try{LoviSync.sync(getApplicationContext());}catch(RuntimeException e){LoviApplication.record(this,e);}finally{jobFinished(p,false);}});return true;}
 @Override public boolean onStopJob(JobParameters p){return true;}
}
