package com.gndev.stickerx;
import android.media.*;
import android.os.Build;
import java.io.*;
import java.nio.*;
import java.util.ArrayList;

/**
 * WAV → Ogg/Opus mono 48 kHz para stickers con sonido.
 * El encoder de Android da los paquetes Opus y el contenedor Ogg lo arma OggOpus (RFC 7845):
 * el Ogg de MediaMuxer no se reproducía en WhatsApp ("No se pudo reproducir el sonido del sticker").
 */
final class OpusEncoder {
 static File encode(File wav,File base,int duration)throws Exception{
  if(Build.VERSION.SDK_INT<29)throw new IOException("Opus necesita Android 10 o superior");
  byte[] pcm;int rate,channels;
  try(RandomAccessFile f=new RandomAccessFile(wav,"r")){
   byte[] h=new byte[44];f.readFully(h);
   ByteBuffer b=ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
   channels=b.getShort(22);rate=b.getInt(24);int size=b.getInt(40);
   if(rate<8000||rate>192000||channels<1||channels>2||size<=0||size>40000000||size>f.length()-44)throw new IOException("PCM inválido");
   pcm=new byte[size];f.readFully(pcm);
  }
  // Mono a 48 kHz con interpolación lineal
  int frames=pcm.length/(channels*2);
  int count=Math.max(1,(int)Math.min((long)frames*48000/rate,(long)duration*48));
  byte[] mono=new byte[count*2];
  for(int i=0;i<count;i++){
   double pos=(double)i*rate/48000;
   int i0=(int)Math.min(frames-1,(long)pos),i1=Math.min(frames-1,i0+1);
   double t=pos-i0;
   double s0=0,s1=0;
   for(int c=0;c<channels;c++){
    int p0=(i0*channels+c)*2,p1=(i1*channels+c)*2;
    s0+=(short)((pcm[p0]&255)|(pcm[p0+1]<<8));
    s1+=(short)((pcm[p1]&255)|(pcm[p1+1]<<8));
   }
   int s=(int)Math.round((s0+(s1-s0)*t)/channels);
   s=Math.max(-32768,Math.min(32767,s));
   mono[2*i]=(byte)s;mono[2*i+1]=(byte)(s>>8);
  }
  File out=new File(base.getAbsolutePath()+".ogg");
  MediaCodec codec=null;
  ArrayList<byte[]> packets=new ArrayList<>();
  byte[] head=null;
  long preSkipNs=-1;
  try{
   codec=MediaCodec.createEncoderByType("audio/opus");
   MediaFormat format=MediaFormat.createAudioFormat("audio/opus",48000,1);
   format.setInteger(MediaFormat.KEY_BIT_RATE,32000);
   codec.configure(format,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
   codec.start();
   MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
   int pos=0;
   boolean eos=false,done=false;
   long last=android.os.SystemClock.elapsedRealtime();
   while(!done){
    if(android.os.SystemClock.elapsedRealtime()-last>15000)throw new IOException("Tiempo de codificación agotado");
    if(!eos){
     int ix=codec.dequeueInputBuffer(10000);
     if(ix>=0){
      ByteBuffer buf=codec.getInputBuffer(ix);
      buf.clear();
      int n=Math.min(buf.remaining()&~1,mono.length-pos);
      if(n==0&&pos<mono.length)throw new IOException("Buffer Opus inválido");
      if(n>0)buf.put(mono,pos,n);
      long pts=(pos/2L)*1000000/48000;
      pos+=n;
      eos=pos==mono.length;
      codec.queueInputBuffer(ix,0,n,pts,eos?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);
      last=android.os.SystemClock.elapsedRealtime();
     }
    }
    int ix=codec.dequeueOutputBuffer(info,10000);
    if(ix==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
     MediaFormat of=codec.getOutputFormat();
     ByteBuffer c0=of.getByteBuffer("csd-0"),c1=of.getByteBuffer("csd-1");
     if(c0!=null){byte[] h=bytes(c0);if(isHead(h))head=h;}
     if(c1!=null&&c1.remaining()>=8)preSkipNs=c1.duplicate().order(ByteOrder.LITTLE_ENDIAN).getLong();
     last=android.os.SystemClock.elapsedRealtime();
    }else if(ix>=0){
     ByteBuffer buf=codec.getOutputBuffer(ix);
     if(buf!=null&&info.size>0){
      buf.position(info.offset);
      buf.limit(info.offset+info.size);
      byte[] p=new byte[info.size];
      buf.get(p);
      if((info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)!=0){
       // Algunos encoders entregan aquí el OpusHead (o los valores de retardo) en vez de en csd-0
       if(isHead(p))head=p;
      }else packets.add(p);
     }
     done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
     codec.releaseOutputBuffer(ix,false);
     last=android.os.SystemClock.elapsedRealtime();
    }
   }
   if(packets.isEmpty())throw new IOException("Opus vacío");
   int preSkip=head!=null?OggOpus.preSkip(head):preSkipNs>0?(int)Math.min(65535,preSkipNs*48000/1000000000L):312;
   byte[] ogg=OggOpus.build(packets,OggOpus.head(1,preSkip),count);
   try(FileOutputStream o=new FileOutputStream(out)){o.write(ogg);}
   return out;
  }catch(Exception e){out.delete();throw e;}
  finally{
   if(codec!=null){try{codec.stop();}catch(Exception ignored){}codec.release();}
  }
 }
 static boolean isHead(byte[] b){return b.length>=19&&b[0]=='O'&&b[1]=='p'&&b[2]=='u'&&b[3]=='s'&&b[4]=='H';}
 static byte[] bytes(ByteBuffer b){ByteBuffer d=b.duplicate();byte[] r=new byte[d.remaining()];d.get(r);return r;}
}
