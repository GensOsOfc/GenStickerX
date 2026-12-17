package com.gndev.stickerx;
import java.io.*;import java.nio.*;import java.security.*;import java.util.*;import org.json.*;import android.util.Base64;
final class WebpExifHelper {
 static final WebpExifHelper INSTANCE=new WebpExifHelper();
 String sha256Base64(byte[] data)throws Exception{return Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(data),Base64.NO_WRAP);}
 byte[] buildWhatsAppExif(String name,String author,List<String> emoji,String hash)throws Exception{
 JSONObject j=new JSONObject();j.put("sticker-pack-id",UUID.nameUUIDFromBytes((name+"|"+author).getBytes("UTF-8")).toString());j.put("sticker-pack-name",name);j.put("sticker-pack-publisher",author);j.put("emojis",new JSONArray(emoji));j.put("sound-sha256",hash);
 byte[] data=j.toString().getBytes("UTF-8");ByteBuffer b=ByteBuffer.allocate(26+data.length).order(ByteOrder.BIG_ENDIAN);b.put((byte)77).put((byte)77).putShort((short)42).putInt(8).putShort((short)1).putShort((short)0x5741).putShort((short)7).putInt(data.length).putInt(26).putInt(0).put(data);return b.array();}
 byte[] retagWebp(byte[] w,byte[] exif,boolean force,int duration)throws Exception{
 if(w.length<12||!new String(w,0,4,"US-ASCII").equals("RIFF")||!new String(w,8,4,"US-ASCII").equals("WEBP"))throw new IOException("WebP inválido");
 ByteArrayOutputStream chunks=new ByteArrayOutputStream(),image=new ByteArrayOutputStream();byte[] vp=null;boolean anim=false;
 for(int p=12;p+8<=w.length;){int n=AnimatedWebp.read(w,p+4);if(n<0||p+8L+n+(n&1)>w.length)throw new IOException("WebP truncado");String t=new String(w,p,4,"US-ASCII");byte[] d=Arrays.copyOfRange(w,p+8,p+8+n);if(t.equals("VP8X"))vp=d;else if(!t.equals("EXIF")){AnimatedWebp.chunk(chunks,t,d);if(t.equals("ANMF"))anim=true;if(t.equals("VP8 ")||t.equals("VP8L")||t.equals("ALPH"))AnimatedWebp.chunk(image,t,d);}p+=8+n+(n&1);}
 ByteArrayOutputStream body=new ByteArrayOutputStream();AnimatedWebp.ascii(body,"WEBP");if(vp==null||vp.length!=10){vp=new byte[10];vp[0]=16;vp[4]=vp[7]=(byte)255;vp[5]=vp[8]=1;}vp[0]|=8;
 if(force&&!anim){if(image.size()==0)throw new IOException("Sin imagen WebP");vp[0]=(byte)((vp[0]&16)|10);AnimatedWebp.chunk(body,"VP8X",vp);AnimatedWebp.chunk(body,"ANIM",new byte[6]);ByteArrayOutputStream f=new ByteArrayOutputStream();AnimatedWebp.le(f,0,3);AnimatedWebp.le(f,0,3);AnimatedWebp.le(f,511,3);AnimatedWebp.le(f,511,3);AnimatedWebp.le(f,Math.max(100,Math.min(0xffffff,duration)),3);f.write(2);image.writeTo(f);AnimatedWebp.chunk(body,"ANMF",f.toByteArray());}else{AnimatedWebp.chunk(body,"VP8X",vp);chunks.writeTo(body);}AnimatedWebp.chunk(body,"EXIF",exif);ByteArrayOutputStream out=new ByteArrayOutputStream();AnimatedWebp.ascii(out,"RIFF");AnimatedWebp.le(out,body.size(),4);body.writeTo(out);return out.toByteArray();}
}
