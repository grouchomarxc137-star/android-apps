package com.lovissimi.music;
import android.content.Context;import android.net.Uri;import java.io.*;
final class Demo{
 static void word(OutputStream o,int v)throws IOException{o.write(v&255);o.write((v>>8)&255);}
 static void dword(OutputStream o,int v)throws IOException{word(o,v);word(o,v>>16);}
 static void ascii(OutputStream o,String s)throws IOException{o.write(s.getBytes(java.nio.charset.StandardCharsets.US_ASCII));}
 static Track create(Context c)throws IOException{
  File f=new File(c.getFilesDir(),"lovi-original-demo.wav");int rate=22050,n=rate*16;
  if(!f.exists()||f.length()!=44L+n*2){
   File tmp=new File(c.getFilesDir(),"demo.tmp");
   try(OutputStream o=new BufferedOutputStream(new FileOutputStream(tmp))){
    ascii(o,"RIFF");dword(o,36+n*2);ascii(o,"WAVEfmt ");dword(o,16);word(o,1);word(o,1);dword(o,rate);dword(o,rate*2);word(o,2);word(o,16);ascii(o,"data");dword(o,n*2);
    int[][] chords={{48,55,60,64},{45,52,57,60},{41,48,53,57},{43,50,55,62}};
    int[] notes={72,76,79,76,69,72,76,72,65,69,72,69,67,71,74,71};
    for(int i=0;i<n;i++){double t=i/(double)rate,bar=t%4,beat=t%1;int chord=Math.min(3,(int)(t/4));double envelope=Math.min(1,bar*2)*Math.min(1,(4-bar)*2);double sum=0;for(int key:chords[chord]){double hz=440*Math.pow(2,(key-69)/12.0);sum+=Math.sin(2*Math.PI*hz*t)*0.035*envelope;}double hz=440*Math.pow(2,(notes[Math.min(15,(int)t)]-69)/12.0);sum+=Math.sin(2*Math.PI*hz*beat)*0.12*Math.min(1,beat*35)*Math.exp(-4*beat);sum*=Math.min(1,t*3)*Math.min(1,(16-t)*2);word(o,(int)(sum*32767));}
   }
   if(!tmp.renameTo(f))throw new IOException("Unable to save demo");
  }
  return new Track("lovi-demo",Uri.fromFile(f).toString(),"After hours","Lovi Music","Original audio demo","",16000);
 }
}
