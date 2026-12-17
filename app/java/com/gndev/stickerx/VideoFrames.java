package com.gndev.stickerx;
import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import java.nio.ByteBuffer;

/**
 * Lee los cuadros de un video en orden, decodificando una sola vez de principio a fin.
 * Mucho más rápido que pedir cada cuadro por separado (que vuelve a decodificar desde
 * la última imagen clave en cada pedido). Si algo no cuadra, quien la usa vuelve al
 * método anterior.
 */
final class VideoFrames implements AutoCloseable {
 static final int MAX_SIDE=768;
 final MediaExtractor ex=new MediaExtractor();
 MediaCodec codec;
 final MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
 int rotation=0;
 long frameUs=33333;
 boolean started=false,inEnd=false,outEnd=false;
 Bitmap last,next;
 long lastPts=Long.MIN_VALUE,nextPts=Long.MIN_VALUE,lastAsked=Long.MIN_VALUE,shift=-1;
 byte[] yb,ub,vb;
 int[] px;

 VideoFrames(Context c,Uri u)throws Exception{
  try{
   ex.setDataSource(c,u,null);
   MediaFormat f=null;
   for(int i=0;i<ex.getTrackCount();i++){
    MediaFormat t=ex.getTrackFormat(i);
    String mime=t.getString(MediaFormat.KEY_MIME);
    if(mime!=null&&mime.startsWith("video/")){ex.selectTrack(i);f=t;break;}
   }
   if(f==null)throw new IllegalStateException("Sin pista de video");
   if(f.containsKey("rotation-degrees"))rotation=f.getInteger("rotation-degrees");
   if(f.containsKey(MediaFormat.KEY_FRAME_RATE)){
    float fr;
    try{fr=f.getInteger(MediaFormat.KEY_FRAME_RATE);}catch(ClassCastException e){fr=f.getFloat(MediaFormat.KEY_FRAME_RATE);}
    if(fr>1&&fr<241)frameUs=(long)(1000000/fr);
   }
   codec=MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME));
   f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
   codec.configure(f,null,null,0);
   codec.start();
  }catch(Exception e){close();throw e;}
 }

 /** Cuadro que se ve en el tiempo tUs (el último con marca de tiempo ≤ tUs). El bitmap es de esta clase: no lo recicles. */
 Bitmap frameAt(long tUs)throws Exception{
  if(!started||tUs<lastAsked-frameUs){
   if(started){codec.flush();inEnd=outEnd=false;drop();}
   ex.seekTo(Math.max(0,tUs),MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
   started=true;
  }
  lastAsked=tUs;
  long deadline=System.currentTimeMillis()+20000;
  while(true){
   if(next!=null&&nextPts<=tUs){
    if(last!=null)last.recycle();
    last=next;lastPts=nextPts;next=null;
   }
   if(next!=null)return last!=null?last:next;
   if(outEnd){
    if(last!=null)return last;
    throw new IllegalStateException("Video sin cuadros");
   }
   if(System.currentTimeMillis()>deadline)throw new IllegalStateException("Decodificación lenta");
   step(tUs);
  }
 }

 void step(long tUs)throws Exception{
  if(!inEnd){
   int ix=codec.dequeueInputBuffer(5000);
   if(ix>=0){
    ByteBuffer in=codec.getInputBuffer(ix);
    int n=in==null?-1:ex.readSampleData(in,0);
    if(n<0){codec.queueInputBuffer(ix,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inEnd=true;}
    else{long t=ex.getSampleTime();if(shift<0)shift=t<0?-t:0;codec.queueInputBuffer(ix,0,n,Math.max(0,t+shift),0);ex.advance();}
   }
  }
  int ox=codec.dequeueOutputBuffer(bi,5000);
  if(ox<0)return;
  boolean eos=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
  long pts=bi.presentationTimeUs-Math.max(0,shift);
  try{
   if(bi.size>0){
    boolean wanted=pts>tUs||pts>=tUs-frameUs*3/2||last==null;
    if(wanted){
     Image img=codec.getOutputImage(ox);
     if(img==null)throw new IllegalStateException("El decodificador no entrega imágenes");
     Bitmap b;
     try{b=toBitmap(img);}finally{img.close();}
     if(pts<=tUs){if(last!=null)last.recycle();last=b;lastPts=pts;}
     else{next=b;nextPts=pts;}
    }
   }
  }finally{codec.releaseOutputBuffer(ox,false);}
  if(eos)outEnd=true;
 }

 Bitmap toBitmap(Image img){
  Rect crop=img.getCropRect();
  int cw=crop.width(),ch=crop.height();
  float s=Math.min(1f,MAX_SIDE/(float)Math.max(cw,ch));
  int ow=Math.max(1,Math.round(cw*s)),oh=Math.max(1,Math.round(ch*s));
  Image.Plane[] p=img.getPlanes();
  yb=copy(p[0].getBuffer(),yb);
  ub=copy(p[1].getBuffer(),ub);
  vb=copy(p[2].getBuffer(),vb);
  int yRow=p[0].getRowStride(),yPix=p[0].getPixelStride();
  int uRow=p[1].getRowStride(),uPix=p[1].getPixelStride();
  int vRow=p[2].getRowStride(),vPix=p[2].getPixelStride();
  if(px==null||px.length<ow*oh)px=new int[ow*oh];
  int[] xs=new int[ow];
  for(int ox=0;ox<ow;ox++)xs[ox]=Math.min(img.getWidth()-1,crop.left+(int)(ox/s));
  for(int oy=0;oy<oh;oy++){
   int sy=Math.min(img.getHeight()-1,crop.top+(int)(oy/s));
   int yBase=sy*yRow,uBase=(sy>>1)*uRow,vBase=(sy>>1)*vRow,row=oy*ow;
   for(int ox=0;ox<ow;ox++){
    int sx=xs[ox];
    int yi=yBase+sx*yPix,ui=uBase+(sx>>1)*uPix,vi=vBase+(sx>>1)*vPix;
    int y=(yi<yb.length?yb[yi]&255:0)-16;
    int u=(ui<ub.length?ub[ui]&255:128)-128,v=(vi<vb.length?vb[vi]&255:128)-128;
    if(y<0)y=0;
    int r=(298*y+409*v+128)>>8,g=(298*y-100*u-208*v+128)>>8,b=(298*y+516*u+128)>>8;
    r=r<0?0:r>255?255:r;g=g<0?0:g>255?255:g;b=b<0?0:b>255?255:b;
    px[row+ox]=0xff000000|(r<<16)|(g<<8)|b;
   }
  }
  Bitmap bm=Bitmap.createBitmap(px,0,ow,ow,oh,Bitmap.Config.ARGB_8888);
  if(rotation%360!=0){
   Matrix m=new Matrix();m.postRotate(rotation);
   Bitmap r=Bitmap.createBitmap(bm,0,0,ow,oh,m,true);
   if(r!=bm)bm.recycle();
   bm=r;
  }
  return bm;
 }
 static byte[] copy(ByteBuffer b,byte[] reuse){
  ByteBuffer d=b.duplicate();
  d.position(0);
  int n=d.limit();
  if(reuse==null||reuse.length<n)reuse=new byte[n];
  d.get(reuse,0,n);
  return reuse;
 }
 void drop(){
  if(last!=null){last.recycle();last=null;}
  if(next!=null){next.recycle();next=null;}
  lastPts=nextPts=Long.MIN_VALUE;
 }
 public void close(){
  drop();
  if(codec!=null){try{codec.stop();}catch(Exception ignored){}try{codec.release();}catch(Exception ignored){}codec=null;}
  try{ex.release();}catch(Exception ignored){}
 }
}
