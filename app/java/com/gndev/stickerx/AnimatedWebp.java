package com.gndev.stickerx;
import android.graphics.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
final class AnimatedWebp {
 interface Frames{
Bitmap get(int ms)throws Exception;
}
 interface Progress{
void on(String message);
}
 static final int MAX_BYTES=500*1024;
 /** Margen para la etiqueta EXIF que se agrega después (nombre, autor, hash del audio). */
 static final int LIMIT=MAX_BYTES-8-4096;
 static final int SIDE=512;
 static final int[] RATES={12,10,8,6};
 static final int[] QUALITIES={25,30,35,40,45,50,55,60,65,70,75,80,85,90};
 static void le(ByteArrayOutputStream b,int v,int n){
for(int i=0;
i<n;
i++)b.write((v>>(8*i))&255);
}
 static void ascii(ByteArrayOutputStream b,String s)throws IOException{
b.write(s.getBytes("US-ASCII"));
}
 static int read(byte[] b,int o){
return (b[o]&255)|((b[o+1]&255)<<8)|((b[o+2]&255)<<16)|((b[o+3]&255)<<24);
}
 static void chunk(ByteArrayOutputStream out,String name,byte[] bytes)throws IOException{
ascii(out,name);
le(out,bytes.length,4);
out.write(bytes);
if((bytes.length&1)!=0)out.write(0);
}
 @SuppressWarnings("deprecation")
 static byte[] frame(Bitmap bitmap,int quality)throws IOException{
ByteArrayOutputStream tmp=new ByteArrayOutputStream();
Bitmap.CompressFormat format=android.os.Build.VERSION.SDK_INT>=30?Bitmap.CompressFormat.WEBP_LOSSY:Bitmap.CompressFormat.WEBP;
if(!bitmap.compress(format,quality,tmp))throw new IOException("Error WebP");
byte[] w=tmp.toByteArray();
ByteArrayOutputStream out=new ByteArrayOutputStream();
for(int o=12;
o+8<=w.length;
){
int n=read(w,o+4);
if(n<0||o+8L+n>w.length)throw new IOException("WebP inválido");
String t=new String(w,o,4,"US-ASCII");
int size=8+n+(n&1);
if(t.equals("VP8 ")||t.equals("VP8L")||t.equals("ALPH"))out.write(w,o,size);
o+=size;
}
if(out.size()==0)throw new IOException("Sin cuadros WebP");
return out.toByteArray();
}

 /** Guarda los cuadros ya renderizados en disco para no volver a sacarlos del video en cada intento. */
 static final class FrameCache implements Closeable{
final File file;
final RandomAccessFile raf;
final int count,bytes=SIDE*SIDE*4;
final ByteBuffer buffer=ByteBuffer.allocate(SIDE*SIDE*4);
Bitmap reuse;
FrameCache(int count)throws IOException{
this.count=count;
file=File.createTempFile("gsx_frames",".raw");
raf=new RandomAccessFile(file,"rw");
}
void put(int i,Bitmap b)throws IOException{
if(b.getWidth()!=SIDE||b.getHeight()!=SIDE||b.getConfig()!=Bitmap.Config.ARGB_8888)throw new IOException("Cuadro con tamaño inesperado");
buffer.clear();
b.copyPixelsToBuffer(buffer);
raf.seek((long)i*bytes);
raf.write(buffer.array(),0,bytes);
}
Bitmap get(int i)throws IOException{
if(reuse==null)reuse=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
raf.seek((long)i*bytes);
raf.readFully(buffer.array(),0,bytes);
buffer.rewind();
reuse.copyPixelsFromBuffer(buffer);
return reuse;
}
public void close(){
try{raf.close();}catch(IOException ignored){}
file.delete();
if(reuse!=null)reuse.recycle();
}
}

 static byte[] encode(Frames frames,int duration)throws Exception{
return encode(frames,duration,null);
}

 /**
  * Saca los cuadros del video una sola vez (a 12 por segundo) y los guarda en disco.
  * Con muestras de 5 cuadros calcula la calidad más alta que cabe en 500 KB y arma el
  * archivo una vez (o pocas, si el cálculo se quedó corto). Solo baja los cuadros por
  * segundo si ni con calidad 25 cabe, y reutiliza los mismos cuadros guardados.
  */
 static byte[] encode(Frames frames,int duration,Progress progress)throws Exception{
int full=Math.max(2,(int)Math.ceil(duration*RATES[0]/1000.0));
try(FrameCache cache=new FrameCache(full)){
for(int i=0;i<full;i++){
if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelado");
Bitmap b=frames.get(i*duration/full);
try{cache.put(i,b);}finally{b.recycle();}
if(progress!=null&&(i%6==0||i==full-1))progress.on("Leyendo el video: cuadro "+(i+1)+" de "+full);
}
int attempt=0;
for(int r=0;r<RATES.length;r++){
int count=Math.max(2,(int)Math.ceil(duration*RATES[r]/1000.0));
int[] map=new int[count];
for(int i=0;i<count;i++)map[i]=Math.min(full-1,(int)((long)i*full/count));
if(progress!=null)progress.on("Calculando la mejor calidad"+(r>0?" con "+RATES[r]+" cuadros por segundo":""));
int qi=pickQuality(cache,map);
boolean last=r==RATES.length-1;
if(qi<0&&!last)continue;
if(qi<0)qi=0;
for(int k=0;k<4&&qi>=0;k++,qi--){
attempt++;
if(progress!=null)progress.on("Comprimiendo (calidad "+QUALITIES[qi]+") · intento "+attempt);
byte[] out=assemble(cache,map,duration,QUALITIES[qi]);
if(out!=null)return out;
}
}
}
throw new IOException("El sticker pesa más de 500 KB incluso con la calidad mínima. Acórtalo o súbele la velocidad.");
}

 /** Índice de la calidad más alta cuyo peso estimado cabe con margen; -1 si ninguna cabe. */
 static int pickQuality(FrameCache cache,int[] map)throws IOException{
int n=map.length;
int[] idx={0,n/4,n/2,(3*n)/4,n-1};
long[] memo=new long[QUALITIES.length];
int lo=0,hi=QUALITIES.length-1,best=-1;
while(lo<=hi){
int mid=(lo+hi)>>>1;
if(memo[mid]==0){
long total=0;
for(int i:idx)total+=frame(cache.get(map[i]),QUALITIES[mid]).length+24;
memo[mid]=total*n/idx.length+64;
}
if(memo[mid]<=LIMIT*0.93){best=mid;lo=mid+1;}
else hi=mid-1;
}
return best;
}

 /** Arma el WebP animado; devuelve null si se pasa del límite. */
 static byte[] assemble(FrameCache cache,int[] map,int duration,int quality)throws IOException{
int count=map.length;
ByteArrayOutputStream body=new ByteArrayOutputStream();
ascii(body,"WEBP");
ByteArrayOutputStream x=new ByteArrayOutputStream();
x.write(0x12);
le(x,0,3);
le(x,SIDE-1,3);
le(x,SIDE-1,3);
chunk(body,"VP8X",x.toByteArray());
chunk(body,"ANIM",new byte[6]);
for(int i=0;i<count;i++){
if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Cancelado");
int start=i*duration/count,end=(i+1)*duration/count;
ByteArrayOutputStream f=new ByteArrayOutputStream();
le(f,0,3);
le(f,0,3);
le(f,SIDE-1,3);
le(f,SIDE-1,3);
le(f,Math.max(8,end-start),3);
f.write(2);
f.write(frame(cache.get(map[i]),quality));
chunk(body,"ANMF",f.toByteArray());
if(body.size()>LIMIT)return null;
}
ByteArrayOutputStream o=new ByteArrayOutputStream();
ascii(o,"RIFF");
le(o,body.size(),4);
o.write(body.toByteArray());
return o.toByteArray();
}

 /** Peso aproximado (KB) para mostrar en pantalla, a partir del tamaño de un cuadro. */
 static int estimateKb(int frameBytes,int durationMs){
if(frameBytes<=0)return 0;
int count=Math.max(2,(int)Math.ceil(durationMs*12/1000.0));
return (int)(((long)(frameBytes+24)*count+64)/1024);
}
}
