package com.lovissimi.camera;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.*;
import android.net.Uri;
import android.os.SystemClock;
import androidx.camera.video.*;
import androidx.core.content.ContextCompat;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;

final class LiveCapture {
 final CameraActivity a;
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final ArrayList<Shot> shots=new ArrayList<>();
 Recording rolling;
 File source;
 long since=0,lastShot=0;
 boolean stopping=false,closed=false;
 Runnable afterStop;
 final Runnable rotate=()->{if(rolling!=null&&!stopping){long left=lastShot+1600-SystemClock.elapsedRealtime();if(left>0)a.ui.postDelayed(rotateTask(),left);else stop(null);}};
 Runnable rotateTask(){return rotate;}
 LiveCapture(CameraActivity activity){a=activity;}
 boolean available(){return a.photo!=null&&a.video!=null&&!a.videoMode&&!a.videoOnly;}
 boolean canStart(){return !closed&&a.liveOn&&a.active&&a.ready&&available()&&a.recording==null&&!a.finishingVideo;}
 void start(){if(!canStart()||rolling!=null||stopping)return;try{source=File.createTempFile("motion_buffer_",".mp4",a.getCacheDir());since=0;lastShot=0;shots.clear();FileOutputOptions options=new FileOutputOptions.Builder(source).build();PendingRecording pending=a.video.getOutput().prepareRecording(a,options);if(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)pending=pending.withAudioEnabled();rolling=pending.start(ContextCompat.getMainExecutor(a),event->{if(event instanceof VideoRecordEvent.Start){since=SystemClock.elapsedRealtime();a.status.setText("LIVE · Warming up");a.ui.postDelayed(()->{if(rolling!=null&&!stopping&&since>0)a.status.setText("LIVE");},1550);a.ui.removeCallbacks(rotate);a.ui.postDelayed(rotate,12000);}else if(event instanceof VideoRecordEvent.Finalize){File captured=source;ArrayList<Shot> queued=new ArrayList<>(shots);shots.clear();rolling=null;source=null;since=0;stopping=false;a.ui.removeCallbacks(rotate);VideoRecordEvent.Finalize f=(VideoRecordEvent.Finalize)event;if(captured!=null){if(!f.hasError()&&!queued.isEmpty()&&!worker.isShutdown()){try{worker.execute(()->{try{for(Shot shot:queued)try{File out=trim(captured,shot.at);shot.attach(out);}catch(Exception ignored){}}finally{captured.delete();}});}catch(RejectedExecutionException ignored){captured.delete();}}else captured.delete();}Runnable next=afterStop;afterStop=null;if(next!=null)next.run();else if(canStart())a.ui.postDelayed(()->start(),100);}});}catch(Exception e){if(source!=null)source.delete();source=null;rolling=null;a.status.setText("Live unavailable");a.liveOn=false;}}
 Shot mark(){long now=SystemClock.elapsedRealtime();if(rolling==null||stopping||since==0||now-since<1500||now-since>14000)return null;Shot s=new Shot(now-since);shots.add(s);lastShot=now;a.ui.removeCallbacks(rotate);a.ui.postDelayed(rotate,1600);return s;}
 void stop(Runnable continuation){if(continuation!=null)afterStop=continuation;if(rolling==null){Runnable next=afterStop;afterStop=null;if(next!=null)next.run();return;}if(stopping)return;stopping=true;a.ui.removeCallbacks(rotate);rolling.stop();}
 void destroy(){closed=true;stop(null);worker.shutdown();}
 final class Shot{final long at;Uri photo;File clip;boolean failed=false;Shot(long time){at=time;}synchronized void saved(Uri uri){photo=uri;link();}synchronized void attach(File file){if(failed){file.delete();return;}clip=file;link();}synchronized void fail(){failed=true;if(clip!=null)clip.delete();}void link(){if(photo!=null&&clip!=null&&!failed){a.getSharedPreferences("motion",0).edit().putString(photo.toString(),clip.getName()).apply();}}}
 File clipFor(Uri photo){if(photo==null)return null;String name=a.getSharedPreferences("motion",0).getString(photo.toString(),null);if(name==null)return null;File f=new File(new File(a.getFilesDir(),"motion"),name);return f.isFile()?f:null;}
 File trim(File input,long shutterMs)throws Exception{long requested=Math.max(0,(shutterMs-1500)*1000),end=(shutterMs+1500)*1000;MediaExtractor ex=new MediaExtractor();MediaMuxer mux=null;File result=null;boolean success=false;try{ex.setDataSource(input.getAbsolutePath());int video=-1;for(int i=0;i<ex.getTrackCount();i++){String mime=ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("video/")){video=i;break;}}if(video<0)throw new IOException("No video");ex.selectTrack(video);ex.seekTo(requested,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);long start=ex.getSampleTime();if(start<0||end-start>6000000)throw new IOException("Motion window unavailable");ex.unselectTrack(video);File dir=new File(a.getFilesDir(),"motion");if(!dir.exists()&&!dir.mkdirs())throw new IOException("No motion storage");result=File.createTempFile("live_",".mp4",dir);mux=new MediaMuxer(result.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);MediaMetadataRetriever metadata=new MediaMetadataRetriever();try{metadata.setDataSource(input.getAbsolutePath());String rotation=metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);if(rotation!=null)mux.setOrientationHint(Integer.parseInt(rotation));}finally{metadata.release();}int[] mapping=new int[ex.getTrackCount()];Arrays.fill(mapping,-1);for(int i=0;i<mapping.length;i++){MediaFormat f=ex.getTrackFormat(i);String mime=f.getString(MediaFormat.KEY_MIME);if(mime!=null&&(mime.startsWith("video/")||mime.startsWith("audio/"))){mapping[i]=mux.addTrack(f);ex.selectTrack(i);}}ex.seekTo(start,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);mux.start();ByteBuffer buf=ByteBuffer.allocate(4*1024*1024);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();long lastVideo=-1;while(true){int track=ex.getSampleTrackIndex();long t=ex.getSampleTime();if(track<0||t<0||t>end)break;if(t>=start&&mapping[track]>=0){long size=ex.getSampleSize();if(size>16*1024*1024)throw new IOException("Frame too large");if(size>buf.capacity())buf=ByteBuffer.allocate((int)size);buf.clear();int read=ex.readSampleData(buf,0);if(read<0)break;info.set(0,read,t-start,(ex.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);mux.writeSampleData(mapping[track],buf,info);if(track==video)lastVideo=t;}if(!ex.advance())break;}if(lastVideo<end-350000)throw new IOException("Incomplete motion window");mux.stop();success=true;return result;}finally{ex.release();if(mux!=null)mux.release();if(!success&&result!=null)result.delete();}}
}
