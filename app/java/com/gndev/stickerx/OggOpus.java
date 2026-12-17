package com.gndev.stickerx;
import java.io.ByteArrayOutputStream;
import java.util.List;

/**
 * Escritor Ogg/Opus propio (RFC 3533 + RFC 7845), sin clases de Android.
 * Reemplaza a MediaMuxer(OGG), cuyo archivo WhatsApp no logra reproducir en los stickers con sonido.
 * Página 0: OpusHead; página 1: OpusTags; luego páginas de audio con su granule position (muestras a 48 kHz).
 */
final class OggOpus {
 static final int SERIAL=0x47534B58; // "GSKX"

 /** Muestras a 48 kHz que trae un paquete Opus, según su byte TOC (RFC 6716, 3.1). */
 static int samples(byte[] p){
  if(p.length==0)return 0;
  int toc=p[0]&255,config=toc>>3;
  int tenths;// duración del cuadro en décimas de ms
  if(config<12)tenths=new int[]{100,200,400,600}[config&3];
  else if(config<16)tenths=new int[]{100,200}[config&1];
  else tenths=new int[]{25,50,100,200}[config&3];
  int c=toc&3,frames=c==0?1:c==3?(p.length>1?p[1]&63:0):2;
  return frames*tenths*48/10;
 }

 static byte[] head(int channels,int preSkip){
  byte[] b=new byte[19];
  System.arraycopy("OpusHead".getBytes(),0,b,0,8);
  b[8]=1;
  b[9]=(byte)channels;
  le16(b,10,preSkip);
  le32(b,12,48000);
  return b;
 }
 static int preSkip(byte[] head){return (head[10]&255)|((head[11]&255)<<8);}

 static byte[] tags(){
  byte[] vendor="GenStickerX".getBytes();
  byte[] b=new byte[8+4+vendor.length+4];
  System.arraycopy("OpusTags".getBytes(),0,b,0,8);
  le32(b,8,vendor.length);
  System.arraycopy(vendor,0,b,12,vendor.length);
  return b;
 }

 /**
  * @param head OpusHead (del encoder o generado)
  * @param totalSamples duración real del audio en muestras a 48 kHz (recorta el final)
  */
 static byte[] build(List<byte[]> packets,byte[] head,long totalSamples){
  if(packets.isEmpty())throw new IllegalArgumentException("Sin paquetes Opus");
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  int seq=0;
  page(out,java.util.Collections.singletonList(head),0,seq++,2);
  page(out,java.util.Collections.singletonList(tags()),0,seq++,0);
  long end=preSkip(head)+Math.max(1,totalSamples),granule=0;
  java.util.ArrayList<byte[]> cur=new java.util.ArrayList<>();
  int segs=0;
  for(int i=0;i<packets.size();i++){
   byte[] p=packets.get(i);
   int need=p.length/255+1;
   if(!cur.isEmpty()&&(segs+need>255||cur.size()>=50)){
    page(out,cur,Math.min(granule,end),seq++,0);
    cur.clear();segs=0;
   }
   cur.add(p);segs+=need;
   granule+=samples(p);
  }
  page(out,cur,Math.min(granule,end),seq,4);
  return out.toByteArray();
 }

 static void page(ByteArrayOutputStream out,List<byte[]> packets,long granule,int seq,int flags){
  ByteArrayOutputStream lace=new ByteArrayOutputStream(),body=new ByteArrayOutputStream();
  for(byte[] p:packets){
   int n=p.length;
   while(n>=255){lace.write(255);n-=255;}
   lace.write(n);
   body.write(p,0,p.length);
  }
  byte[] l=lace.toByteArray(),d=body.toByteArray();
  byte[] h=new byte[27+l.length];
  System.arraycopy("OggS".getBytes(),0,h,0,4);
  h[4]=0;
  h[5]=(byte)flags;
  for(int k=0;k<8;k++)h[6+k]=(byte)(granule>>>(8*k));
  le32(h,14,SERIAL);
  le32(h,18,seq);
  le32(h,22,0);
  h[26]=(byte)l.length;
  System.arraycopy(l,0,h,27,l.length);
  int crc=crc(crc(0,h),d);
  le32(h,22,crc);
  out.write(h,0,h.length);
  out.write(d,0,d.length);
 }

 static final int[] TABLE=new int[256];
 static{
  for(int i=0;i<256;i++){
   int r=i<<24;
   for(int k=0;k<8;k++)r=(r&0x80000000)!=0?(r<<1)^0x04C11DB7:r<<1;
   TABLE[i]=r;
  }
 }
 static int crc(int c,byte[] data){
  for(byte b:data)c=(c<<8)^TABLE[((c>>>24)^(b&255))&255];
  return c;
 }
 static void le16(byte[] b,int o,int v){b[o]=(byte)v;b[o+1]=(byte)(v>>8);}
 static void le32(byte[] b,int o,int v){for(int k=0;k<4;k++)b[o+k]=(byte)(v>>(8*k));}

 /** true si el archivo ya lo armó este escritor. */
 static boolean isOurs(byte[] ogg){
  int n=Math.min(ogg.length,400);
  String h=new String(ogg,0,n,java.nio.charset.StandardCharsets.ISO_8859_1);
  return h.startsWith("OggS")&&h.contains("OpusHead")&&h.contains("GenStickerX");
 }
 /** Vuelve a empaquetar un Ogg/Opus existente (por ejemplo, el de MediaMuxer) sin recodificar. */
 static byte[] repack(byte[] ogg){
  java.util.ArrayList<byte[]> all=new java.util.ArrayList<>();
  ByteArrayOutputStream cur=new ByteArrayOutputStream();
  long lastGranule=-1;
  int i=0;
  while(i+27<=ogg.length){
   if(ogg[i]!='O'||ogg[i+1]!='g'||ogg[i+2]!='g'||ogg[i+3]!='S')throw new IllegalArgumentException("Ogg dañado");
   int segs=ogg[i+26]&255;
   long g=0;for(int k=7;k>=0;k--)g=(g<<8)|(ogg[i+6+k]&255);
   int pos=i+27+segs;
   for(int k=0;k<segs;k++){
    int len=ogg[i+27+k]&255;
    if(pos+len>ogg.length)throw new IllegalArgumentException("Ogg cortado");
    cur.write(ogg,pos,len);pos+=len;
    if(len<255){all.add(cur.toByteArray());cur.reset();}
   }
   if(g!=-1)lastGranule=g;
   i=pos;
  }
  if(all.size()<3)throw new IllegalArgumentException("Ogg sin audio");
  byte[] h=all.get(0);
  if(h.length<19||h[0]!='O'||h[4]!='H')throw new IllegalArgumentException("Falta OpusHead");
  int pre=preSkip(h);
  java.util.List<byte[]> packets=all.subList(2,all.size());
  long sum=0;for(byte[] p:packets)sum+=samples(p);
  long total=lastGranule>pre&&lastGranule-pre<=sum?lastGranule-pre:sum;
  return build(packets,head(1,pre),total);
 }
}
