package com.lovissimi.camera;
import android.content.Context;import android.media.*;import java.io.*;import java.util.Random;
final class ShutterAudio {
 private final SoundPool pool;private int id;private boolean ready;
 ShutterAudio(Context c){pool=new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();try{File f=new File(c.getCacheDir(),"lovi-shutter.wav");int rate=44100,n=rate*105/1000;Random rng=new Random(123);try(DataOutputStream out=new DataOutputStream(new FileOutputStream(f))){out.writeBytes("RIFF");le(out,36+n*2,4);out.writeBytes("WAVEfmt ");le(out,16,4);le(out,1,2);le(out,1,2);le(out,rate,4);le(out,rate*2,4);le(out,2,2);le(out,16,2);out.writeBytes("data");le(out,n*2,4);double last=0;for(int i=0;i<n;i++){double t=i/(double)rate,noise=rng.nextDouble()*2-1,high=noise-last;last=noise;double a=Math.exp(-t*140),b=t>.033?Math.exp(-(t-.033)*185):0;double v=.38*high*(a+.75*b)+.16*Math.sin(2*Math.PI*980*t)*a+.1*Math.sin(2*Math.PI*460*t)*b;le(out,(short)Math.max(-32767,Math.min(32767,v*27000)),2);}}pool.setOnLoadCompleteListener((p,s,status)->{if(status==0)ready=true;});id=pool.load(f.getAbsolutePath(),1);}catch(Exception ignored){}}
 static void le(DataOutputStream o,int v,int n)throws IOException{for(int j=0;j<n;j++)o.writeByte(v>>(8*j));}
 void click(){if(ready)pool.play(id,.8f,.8f,1,0,1f);}
 void release(){pool.release();}
}
