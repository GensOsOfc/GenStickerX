package com.gndev.stickerx;
import android.content.Context;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import java.io.*;
import java.nio.*;
final class MediaEngine {
 static final int SIDE=512,FPS=12;
 static void write(File f,byte[] data)throws Exception{
try(FileOutputStream out=new FileOutputStream(f)){
out.write(data);
}
}
 static int duration(Context c,Uri u)throws Exception{
MediaMetadataRetriever r=new MediaMetadataRetriever();
try{
r.setDataSource(c,u);
return Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
}
finally{
r.release();
}
}
 static Bitmap image(Context c,Uri u)throws Exception{
BitmapFactory.Options o=new BitmapFactory.Options();
o.inJustDecodeBounds=true;
try(InputStream in=c.getContentResolver().openInputStream(u)){
BitmapFactory.decodeStream(in,null,o);
}
o.inJustDecodeBounds=false;
o.inSampleSize=1;
while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>2048)o.inSampleSize*=2;
Bitmap b;
try(InputStream in=c.getContentResolver().openInputStream(u)){
b=BitmapFactory.decodeStream(in,null,o);
}
if(b==null)throw new IOException("No se puede leer la imagen");
if(Build.VERSION.SDK_INT>=24)try(InputStream in=c.getContentResolver().openInputStream(u)){
android.media.ExifInterface ex=new android.media.ExifInterface(in);
int orientation=ex.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);
Matrix m=new Matrix();
if(orientation==3)m.setRotate(180);
else if(orientation==6)m.setRotate(90);
else if(orientation==8)m.setRotate(270);
else if(orientation==2)m.setScale(-1,1);
else if(orientation==4)m.setScale(1,-1);
else if(orientation==5){
m.setRotate(90);
m.postScale(-1,1);
}
else if(orientation==7){
m.setRotate(-90);
m.postScale(-1,1);
}
if(!m.isIdentity()){
Bitmap t=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);
if(t!=b)b.recycle();
b=t;
}
}
catch(Exception ignored){
}
return b;
}
 static class Edit {
boolean fill=false,mirror=false,textBorder=true,audioFollows=true;
float zoom=1,x=0,y=0,angle=0,speed=1;
int bg=Color.TRANSPARENT,textColor=Color.WHITE,textSize=0,textPos=2,pitch=0;
String caption="";
 Edit copy(){
Edit e=new Edit();
e.fill=fill;
e.mirror=mirror;
e.zoom=zoom;
e.x=x;
e.y=y;
e.angle=angle;
e.bg=bg;
e.caption=caption;
e.textBorder=textBorder;
e.audioFollows=audioFollows;
e.speed=speed;
e.textColor=textColor;
e.textSize=textSize;
e.textPos=textPos;
e.pitch=pitch;
return e;
}
 boolean same(Edit o){
return o!=null&&fill==o.fill&&mirror==o.mirror&&zoom==o.zoom&&x==o.x&&y==o.y&&angle==o.angle&&bg==o.bg&&caption.equals(o.caption)&&textBorder==o.textBorder&&audioFollows==o.audioFollows&&speed==o.speed&&textColor==o.textColor&&textSize==o.textSize&&textPos==o.textPos&&pitch==o.pitch;
}
}
 static Bitmap render(Bitmap b,Edit e){
Bitmap out=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
Canvas c=new Canvas(out);
c.drawColor(e.bg);
if(b!=null){
float base=e.fill?Math.max(512f/b.getWidth(),512f/b.getHeight()):Math.min(512f/b.getWidth(),512f/b.getHeight())*.94f;
Matrix m=new Matrix();
m.postTranslate(-b.getWidth()/2f,-b.getHeight()/2f);
m.postScale(base*e.zoom*(e.mirror?-1:1),base*e.zoom);
m.postRotate(e.angle);
m.postTranslate(256+e.x,256+e.y);
c.drawBitmap(b,m,new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
}
if(!e.caption.trim().isEmpty()){
Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
p.setTextAlign(Paint.Align.CENTER);
float size=e.textSize>0?e.textSize:Math.min(58,460f/Math.max(1,e.caption.length())*1.7f);
p.setTextSize(size);
float w=p.measureText(e.caption);
if(w>480){size=size*480/w;p.setTextSize(size);}
float y=e.textPos==0?24+size:e.textPos==1?256+size*.35f:465;
if(e.textBorder){
p.setStrokeWidth(Math.max(4,size*.13f));
p.setStrokeJoin(Paint.Join.ROUND);
p.setStyle(Paint.Style.STROKE);
p.setColor((Color.red(e.textColor)*299+Color.green(e.textColor)*587+Color.blue(e.textColor)*114)/1000>140?Color.BLACK:Color.WHITE);
c.drawText(e.caption,256,y,p);
}
p.setStyle(Paint.Style.FILL);
p.setColor(e.textColor);
c.drawText(e.caption,256,y,p);
}
return out;
}
 static class Source implements AutoCloseable,AnimatedWebp.Frames {
Bitmap still;
MediaMetadataRetriever video;
VideoFrames seq;
Edit edit;
int start;
Source(Context c,Uri u,boolean moving,Edit e,int start)throws Exception{
edit=e;
this.start=start;
if(moving){
video=new MediaMetadataRetriever();
try{
video.setDataSource(c,u);
}
catch(Exception x){
video.release();
video=null;
throw x;
}
try{seq=new VideoFrames(c,u);}catch(Exception|LinkageError x){seq=null;}
}
else still=image(c,u);
}
public Bitmap get(int ms)throws Exception{
if(video==null)return render(still,edit);
long t=(start+(long)Math.round(ms*(double)edit.speed))*1000L;
if(seq!=null){
try{
Bitmap f=seq.frameAt(t);
return render(f,edit);
}catch(Exception|LinkageError x){
seq.close();
seq=null;
}
}
Bitmap b;
if(Build.VERSION.SDK_INT>=27)b=video.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST,768,768);
else b=video.getFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST);
if(b==null)throw new IOException("No se pudo extraer el cuadro");
try{
return render(b,edit);
}
finally{
b.recycle();
}
}
public void close(){
if(seq!=null)seq.close();
if(still!=null)still.recycle();
if(video!=null)try{
video.release();
}
catch(Exception ignored){
}
}
}
 static class PCM {
byte[] data;
int rate,channels;
PCM(byte[] d,int r,int c){
data=d;
rate=r;
channels=c;
}
}
 /** Decodificadores de audio para el tipo dado: primero los de software de Android, luego los demás. */
 static java.util.List<String> audioDecoders(String mime){
java.util.ArrayList<String> soft=new java.util.ArrayList<>(),other=new java.util.ArrayList<>();
try{
for(MediaCodecInfo info:new MediaCodecList(MediaCodecList.ALL_CODECS).getCodecInfos()){
if(info.isEncoder())continue;
for(String t:info.getSupportedTypes()){
if(!t.equalsIgnoreCase(mime))continue;
String n=info.getName();
if(n.startsWith("c2.android.")||n.startsWith("OMX.google."))soft.add(n);else other.add(n);
break;
}
}
}catch(Exception ignored){}
soft.addAll(other);
return soft;
}
 /**
  * Audio recortado a PCM de 16 bits. Prueba cada decodificador disponible (primero el de
  * software, que sí entiende HE-AAC v2 de TikTok) y, si falla, vuelve a leer sin saltar.
  */
 static PCM decodeAudio(Context c,Uri uri,int from,int duration,float volume)throws Exception{
String mime=null;
MediaExtractor probe=new MediaExtractor();
try{
probe.setDataSource(c,uri,null);
for(int i=0;i<probe.getTrackCount();i++){String m=probe.getTrackFormat(i).getString(MediaFormat.KEY_MIME);if(m!=null&&m.startsWith("audio/")){mime=m;break;}}
}finally{probe.release();}
if(mime==null)throw new IOException("Este archivo no tiene pista de audio");
java.util.List<String> names=audioDecoders(mime);
names.add(null);
Exception firstErr=null;
StringBuilder tried=new StringBuilder();
for(String name:names){
for(boolean seek:new boolean[]{true,false}){
try{
return decodeAudio(c,uri,from,duration,volume,seek,name);
}catch(Exception e){
if(firstErr==null)firstErr=e;
}
}
if(name!=null)tried.append(tried.length()==0?"":", ").append(name);
}
String m=firstErr==null?"desconocido":firstErr.getMessage()==null?firstErr.getClass().getSimpleName():firstErr.getMessage();
throw new IOException("No se pudo leer el audio de este archivo ("+mime+"): "+m+(tried.length()>0?". Decodificadores probados: "+tried:""),firstErr);
}
 static PCM decodeAudio(Context c,Uri uri,int from,int duration,float volume,boolean seek,String decoderName)throws Exception{
MediaExtractor ex=new MediaExtractor();
MediaCodec codec=null;
try{
ex.setDataSource(c,uri,null);
MediaFormat format=null;
for(int i=0;i<ex.getTrackCount();i++){
MediaFormat f=ex.getTrackFormat(i);
String m=f.getString(MediaFormat.KEY_MIME);
if(m!=null&&m.startsWith("audio/")){ex.selectTrack(i);format=f;break;}
}
if(format==null)throw new IOException("No hay pista de audio");
int rate=format.getInteger(MediaFormat.KEY_SAMPLE_RATE),channels=format.getInteger(MediaFormat.KEY_CHANNEL_COUNT),encoding=2;
codec=decoderName!=null?MediaCodec.createByCodecName(decoderName):MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
if(Build.VERSION.SDK_INT>=24)format.setInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT);
codec.configure(format,null,null,0);
codec.start();
if(seek&&from>0)ex.seekTo(from*1000L,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
boolean inEnd=false,outEnd=false;
ByteArrayOutputStream data=new ByteArrayOutputStream();
MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
long deadline=System.currentTimeMillis()+30000;
int outCh=-1;
long shift=-1;
while(!outEnd&&System.currentTimeMillis()<deadline){
if(!inEnd){
int ix=codec.dequeueInputBuffer(5000);
if(ix>=0){
ByteBuffer in=codec.getInputBuffer(ix);
in.clear();
long t=ex.getSampleTime();
int n=t>(from+duration+300L)*1000L?-1:ex.readSampleData(in,0);
if(n<0){codec.queueInputBuffer(ix,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inEnd=true;}
else{
// Algunos MP4 (TikTok) traen tiempos negativos al inicio por la precarga del AAC: se corren a positivo.
if(shift<0)shift=t<0?-t:0;
codec.queueInputBuffer(ix,0,n,Math.max(0,t+shift),0);
ex.advance();
}
}
}
int ox=codec.dequeueOutputBuffer(bi,5000);
if(ox<0)continue;
try{
MediaFormat of=codec.getOutputFormat(ox);
if(of.containsKey(MediaFormat.KEY_SAMPLE_RATE))rate=of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
if(of.containsKey(MediaFormat.KEY_CHANNEL_COUNT))channels=of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
if(of.containsKey("pcm-encoding"))encoding=of.getInteger("pcm-encoding");
}catch(Exception ignored){}
if(encoding!=2&&encoding!=4)throw new IOException("Formato PCM no soportado ("+encoding+")");
int keep=Math.min(2,Math.max(1,channels));
if(outCh<0)outCh=keep;
ByteBuffer out=codec.getOutputBuffer(ox);
if(out!=null&&bi.size>0){
int bps=encoding==4?4:2,frame=bps*channels;
long pts=bi.presentationTimeUs-Math.max(0,shift);
long offset=Math.max(0,((from*1000L-pts)*rate+999999)/1000000);
long end=Math.min(bi.size/frame,((from+duration)*1000L-pts)*rate/1000000);
out.order(ByteOrder.LITTLE_ENDIAN);
for(long f=offset;f<end;f++){
int base=bi.offset+(int)f*frame;
for(int ch=0;ch<outCh;ch++){
int srcCh=Math.min(ch,channels-1);
float v;
if(encoding==4)v=out.getFloat(base+srcCh*4)*32767f;
else v=out.getShort(base+srcCh*2);
if(channels>2&&outCh==2){
// mezcla simple: canal izquierdo = pares, derecho = impares
float sum=0;int cnt=0;
for(int k=ch;k<channels;k+=2){sum+=encoding==4?out.getFloat(base+k*4)*32767f:out.getShort(base+k*2);cnt++;}
v=sum/Math.max(1,cnt);
}
int s=Math.round(v*volume);
s=Math.max(-32768,Math.min(32767,s));
data.write(s&255);
data.write((s>>8)&255);
}
}
}
outEnd=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
codec.releaseOutputBuffer(ox,false);
}
if(!outEnd)throw new IOException("Tiempo de decodificación agotado");
if(data.size()==0)throw new IOException("El recorte no contiene sonido");
return new PCM(data.toByteArray(),rate,outCh<0?Math.min(2,channels):outCh);
}
finally{
ex.release();
if(codec!=null){
try{codec.stop();}catch(Exception ignored){}
codec.release();
}
}
}
 /** Forma de onda para la barra de recorte: el pico de cada tramo, de 0 a 1. Lee el audio por partes, sin guardarlo entero. */
 static float[] peaks(Context c,Uri uri,int buckets,int totalMs)throws Exception{
if(totalMs<=0||totalMs>600000)return null;
MediaExtractor ex=new MediaExtractor();
MediaCodec codec=null;
try{
ex.setDataSource(c,uri,null);
MediaFormat format=null;
for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);String m=f.getString(MediaFormat.KEY_MIME);if(m!=null&&m.startsWith("audio/")){ex.selectTrack(i);format=f;break;}}
if(format==null)return null;
String mime=format.getString(MediaFormat.KEY_MIME);
java.util.List<String> names=audioDecoders(mime);
codec=names.isEmpty()?MediaCodec.createDecoderByType(mime):MediaCodec.createByCodecName(names.get(0));
if(Build.VERSION.SDK_INT>=24)format.setInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT);
codec.configure(format,null,null,0);
codec.start();
float[] out=new float[buckets];
long totalUs=totalMs*1000L,shift=-1;
int channels=format.getInteger(MediaFormat.KEY_CHANNEL_COUNT),rate=format.getInteger(MediaFormat.KEY_SAMPLE_RATE),enc=2;
boolean inEnd=false,outEnd=false;
MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
long deadline=System.currentTimeMillis()+20000;
while(!outEnd&&System.currentTimeMillis()<deadline){
if(!inEnd){
int ix=codec.dequeueInputBuffer(5000);
if(ix>=0){
ByteBuffer in=codec.getInputBuffer(ix);
in.clear();
int n=ex.readSampleData(in,0);
if(n<0){codec.queueInputBuffer(ix,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inEnd=true;}
else{long t=ex.getSampleTime();if(shift<0)shift=t<0?-t:0;codec.queueInputBuffer(ix,0,n,Math.max(0,t+shift),0);ex.advance();}
}
}
int ox=codec.dequeueOutputBuffer(bi,5000);
if(ox<0)continue;
try{
MediaFormat of=codec.getOutputFormat(ox);
if(of.containsKey(MediaFormat.KEY_SAMPLE_RATE))rate=of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
if(of.containsKey(MediaFormat.KEY_CHANNEL_COUNT))channels=of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
if(of.containsKey("pcm-encoding"))enc=of.getInteger("pcm-encoding");
}catch(Exception ignored){}
ByteBuffer b=codec.getOutputBuffer(ox);
if(b!=null&&bi.size>0&&(enc==2||enc==4)){
int bps=enc==4?4:2,frame=bps*Math.max(1,channels),frames=bi.size/frame;
long pts=bi.presentationTimeUs-Math.max(0,shift);
b.order(ByteOrder.LITTLE_ENDIAN);
int step=Math.max(1,frames/64);
for(int f=0;f<frames;f+=step){
long tUs=pts+(long)f*1000000/rate;
int k=(int)(tUs*buckets/totalUs);
if(k<0||k>=buckets)continue;
int base=bi.offset+f*frame;
float v=enc==4?Math.abs(b.getFloat(base)):Math.abs(b.getShort(base))/32768f;
if(v>out[k])out[k]=v;
}
}
outEnd=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
codec.releaseOutputBuffer(ox,false);
}
float max=0;for(float v:out)max=Math.max(max,v);
if(max<=0)return out;
for(int i=0;i<out.length;i++)out[i]=(float)Math.sqrt(out[i]/max);
return out;
}finally{
ex.release();
if(codec!=null){try{codec.stop();}catch(Exception ignored){}codec.release();}
}
}
 static void wav(File file,PCM pcm)throws Exception{
try(FileOutputStream out=new FileOutputStream(file)){
ByteArrayOutputStream h=new ByteArrayOutputStream();
AnimatedWebp.ascii(h,"RIFF");
AnimatedWebp.le(h,36+pcm.data.length,4);
AnimatedWebp.ascii(h,"WAVEfmt ");
AnimatedWebp.le(h,16,4);
AnimatedWebp.le(h,1,2);
AnimatedWebp.le(h,pcm.channels,2);
AnimatedWebp.le(h,pcm.rate,4);
AnimatedWebp.le(h,pcm.rate*pcm.channels*2,4);
AnimatedWebp.le(h,pcm.channels*2,2);
AnimatedWebp.le(h,16,2);
AnimatedWebp.ascii(h,"data");
AnimatedWebp.le(h,pcm.data.length,4);
out.write(h.toByteArray());
out.write(pcm.data);
}
}
 static void aac(File file,PCM pcm)throws Exception{
MediaCodec enc=null;
MediaMuxer mux=null;
boolean started=false;
try{
MediaFormat f=MediaFormat.createAudioFormat("audio/mp4a-latm",pcm.rate,pcm.channels);
f.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);
f.setInteger(MediaFormat.KEY_BIT_RATE,96000);
enc=MediaCodec.createEncoderByType("audio/mp4a-latm");
enc.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
enc.start();
mux=new MediaMuxer(file.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
int pos=0,track=-1;
boolean inEnd=false,outEnd=false;
MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
long deadline=System.currentTimeMillis()+30000;
while(!outEnd&&System.currentTimeMillis()<deadline){
if(!inEnd){
int ix=enc.dequeueInputBuffer(5000);
if(ix>=0){
ByteBuffer b=enc.getInputBuffer(ix);
b.clear();
int frame=pcm.channels*2;
int n=Math.min(b.remaining(),pcm.data.length-pos)/frame*frame;
long pts=(pos/frame)*1000000L/pcm.rate;
if(n==0){
enc.queueInputBuffer(ix,0,0,pts,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
inEnd=true;
}
else{
b.put(pcm.data,pos,n);
enc.queueInputBuffer(ix,0,n,pts,0);
pos+=n;
}
}
}
int ox=enc.dequeueOutputBuffer(bi,5000);
if(ox==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
track=mux.addTrack(enc.getOutputFormat());
mux.start();
started=true;
}
else if(ox>=0){
if(bi.size>0&&(bi.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
ByteBuffer b=enc.getOutputBuffer(ox);
b.position(bi.offset);
b.limit(bi.offset+bi.size);
mux.writeSampleData(track,b,bi);
}
outEnd=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
enc.releaseOutputBuffer(ox,false);
}
}
if(!outEnd)throw new IOException("No se pudo codificar el audio");
}
finally{
if(enc!=null){
try{
enc.stop();
}
catch(Exception ignored){
}
enc.release();
}
if(mux!=null){
if(started)try{
mux.stop();
}
catch(Exception ignored){
}
mux.release();
}
}
}
 static void yuv(Image img,Bitmap b){
int[] rgb=new int[SIDE*SIDE];
b.getPixels(rgb,0,SIDE,0,0,SIDE,SIDE);
Image.Plane[] planes=img.getPlanes();
ByteBuffer y=planes[0].getBuffer(),u=planes[1].getBuffer(),v=planes[2].getBuffer();
int yr=planes[0].getRowStride(),yp=planes[0].getPixelStride(),ur=planes[1].getRowStride(),up=planes[1].getPixelStride(),vr=planes[2].getRowStride(),vp=planes[2].getPixelStride();
for(int j=0;
j<SIDE;
j++)for(int i=0;
i<SIDE;
i++){
int p=rgb[j*SIDE+i];
int a=p>>>24,r=((p>>16)&255)*a/255,g=((p>>8)&255)*a/255,bl=(p&255)*a/255;
int yy=((66*r+129*g+25*bl+128)>>8)+16;
y.put(j*yr+i*yp,(byte)yy);
if((i&1)==0&&(j&1)==0){
u.put(j/2*ur+i/2*up,(byte)(((-38*r-74*g+112*bl+128)>>8)+128));
v.put(j/2*vr+i/2*vp,(byte)(((112*r-94*g-18*bl+128)>>8)+128));
}
}
}
 static void video(File file,AnimatedWebp.Frames frames,int duration)throws Exception{
MediaCodec enc=null;
MediaMuxer mux=null;
boolean started=false;
try{
MediaFormat f=MediaFormat.createVideoFormat("video/avc",SIDE,SIDE);
f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
f.setInteger(MediaFormat.KEY_BIT_RATE,1200000);
f.setInteger(MediaFormat.KEY_FRAME_RATE,FPS);
f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
enc=MediaCodec.createEncoderByType("video/avc");
enc.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
enc.start();
mux=new MediaMuxer(file.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
int count=Math.max(1,(int)Math.ceil(duration*FPS/1000.0)),i=0,track=-1;
boolean inEnd=false,outEnd=false;
MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
long deadline=System.currentTimeMillis()+120000;
while(!outEnd&&System.currentTimeMillis()<deadline){
if(!inEnd){
int ix=enc.dequeueInputBuffer(5000);
if(ix>=0){
long pts=i*1000000L/FPS;
if(i>=count){
enc.queueInputBuffer(ix,0,0,pts,MediaCodec.BUFFER_FLAG_END_OF_STREAM);
inEnd=true;
}
else{
Image img=enc.getInputImage(ix);
if(img==null)throw new IOException("Codificador del teléfono no acepta YUV flexible");
Bitmap b=frames.get(i*1000/FPS);
try{
yuv(img,b);
}
finally{
b.recycle();
}
enc.queueInputBuffer(ix,0,SIDE*SIDE*3/2,pts,0);
i++;
}
}
}
int ox=enc.dequeueOutputBuffer(bi,5000);
if(ox==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
track=mux.addTrack(enc.getOutputFormat());
mux.start();
started=true;
}
else if(ox>=0){
if(bi.size>0&&(bi.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){
ByteBuffer b=enc.getOutputBuffer(ox);
b.position(bi.offset);
b.limit(bi.offset+bi.size);
mux.writeSampleData(track,b,bi);
}
outEnd=(bi.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
enc.releaseOutputBuffer(ox,false);
}
}
if(!outEnd)throw new IOException("No se pudo codificar el video");
}
finally{
if(enc!=null){
try{
enc.stop();
}
catch(Exception ignored){
}
enc.release();
}
if(mux!=null){
if(started)try{
mux.stop();
}
catch(Exception ignored){
}
mux.release();
}
}
}
 static void combine(File video,File audio,File output)throws Exception{
MediaExtractor v=new MediaExtractor(),a=new MediaExtractor();
MediaMuxer m=null;
boolean started=false;
try{
v.setDataSource(video.getPath());
a.setDataSource(audio.getPath());
v.selectTrack(0);
a.selectTrack(0);
m=new MediaMuxer(output.getPath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
int vt=m.addTrack(v.getTrackFormat(0)),at=m.addTrack(a.getTrackFormat(0));
m.start();
started=true;
ByteBuffer b=ByteBuffer.allocate(2*1024*1024);
MediaCodec.BufferInfo bi=new MediaCodec.BufferInfo();
for(int i=0;
i<2;
i++){
MediaExtractor e=i==0?v:a;
while(true){
b.clear();
int n=e.readSampleData(b,0);
if(n<0)break;
bi.set(0,n,e.getSampleTime(),e.getSampleFlags());
m.writeSampleData(i==0?vt:at,b,bi);
e.advance();
}
}
}
finally{
v.release();
a.release();
if(m!=null){
if(started)try{
m.stop();
}
catch(Exception ignored){
}
m.release();
}
}
}
}
