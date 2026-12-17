package com.gndev.stickerx;

import android.content.Context;
import java.io.*;
import java.util.*;
import org.json.JSONObject;

final class SoundConnect {
    private static WaNativeClient client;
    private static boolean initialized;
    private static final Object lock = new Object();
    private static WaNativeClient get(Context c) throws Exception {
        if(client==null) try {client=new WaNativeClient();} catch(LinkageError e){throw new IOException("Motor nativo no disponible",e);}
        if(!initialized){check(client.nativeInit(new File(c.getNoBackupFilesDir(),"wa_native.db").getAbsolutePath())); initialized=true;}
        return client;
    }
    static JSONObject check(String raw)throws Exception {
        JSONObject j=new JSONObject(raw); if(!j.optBoolean("ok"))throw new IOException(j.optString("error","Error de conexión")); return j;
    }
    static JSONObject status(Context c)throws Exception {synchronized(lock){return check(get(c).nativeGetStatus());}}
    static JSONObject refresh(Context c)throws Exception {synchronized(lock){
        WaNativeClient n=get(c); JSONObject st=check(n.nativeGetStatus());
        if(st.optBoolean("loggedIn")&&!st.optBoolean("connected")&&!"connecting".equals(st.optString("state"))&&!"logged_out".equals(st.optString("state"))){
            check(n.nativeInit(new File(c.getNoBackupFilesDir(),"wa_native.db").getAbsolutePath()));
        }
        for(int i=0;i<20;i++){st=check(n.nativeGetStatus());if(st.optBoolean("connected")||!st.optBoolean("loggedIn")||"error".equals(st.optString("state"))||"logged_out".equals(st.optString("state")))break;Thread.sleep(250);}
        return st;
    }}
    static JSONObject pair(Context c,String number)throws Exception {synchronized(lock){return check(get(c).nativePairPhone(number));}}
    static void logout(Context c)throws Exception {synchronized(lock){check(get(c).nativeLogout());}}
    static File encodeAudio(File wav,File base,int duration)throws Exception {
        File out=OpusEncoder.encode(wav,base,duration);
        if(out.length()==0||out.length()>1000000){out.delete();throw new IOException("Audio Opus inválido o demasiado grande");}
        return out;
    }
    static byte[] read(File f)throws IOException {try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>1000000)throw new IOException("Archivo supera 1 MB");out.write(b,0,n);}return out.toByteArray();}}
    static JSONObject send(Context c,File webp,File ogg,int duration,String target,String pack,String author)throws Exception {
        if(!target.isEmpty()&&!target.matches("[1-9][0-9]{6,14}"))throw new IOException("Número internacional inválido");
        synchronized(lock){
            WaNativeClient nativeClient=get(c);
            JSONObject st=check(nativeClient.nativeGetStatus());if(!st.optBoolean("loggedIn")||"logged_out".equals(st.optString("state")))throw new IOException("Vincula WhatsApp primero");
            byte[] audio=read(ogg), image=read(webp);
            if(audio.length<4||audio[0]!=79||audio[1]!=103||audio[2]!=103||audio[3]!=83)throw new IOException("Audio no válido: se requiere Ogg/Opus");
            File fixed=null;
            if(!OggOpus.isOurs(audio)){
                // Stickers guardados con la versión anterior: se reempaqueta el Ogg para que WhatsApp lo pueda reproducir
                try{audio=OggOpus.repack(audio);fixed=File.createTempFile("gsx_audio_",".ogg",c.getCacheDir());MediaEngine.write(fixed,audio);ogg=fixed;}
                catch(Exception e){if(fixed!=null)fixed.delete();throw new IOException("No se pudo reparar el audio guardado: "+e.getMessage());}
            }
            String hash=WebpExifHelper.INSTANCE.sha256Base64(audio);
            byte[] exif=WebpExifHelper.INSTANCE.buildWhatsAppExif(pack,author,Collections.singletonList("🔊"),hash);
            byte[] tagged=WebpExifHelper.INSTANCE.retagWebp(image,exif,true,duration);
            if(tagged.length>500*1024)throw new IOException("Sticker etiquetado supera 500 KiB; reduce duración o detalle");
            File tmp=File.createTempFile("gsx_sound_",".webp",c.getCacheDir());
            try{MediaEngine.write(tmp,tagged);return check(nativeClient.nativeSendSoundSticker(tmp.getAbsolutePath(),ogg.getAbsolutePath(),Math.max(1,Math.round(duration/1000f)),512,"",target));}finally{tmp.delete();if(fixed!=null)fixed.delete();}
        }
    }
    static JSONObject sendPlain(Context c,File webp,boolean animated,String target)throws Exception {
        if(!target.isEmpty()&&!target.matches("[1-9][0-9]{6,14}"))throw new IOException("Número internacional inválido");
        synchronized(lock){
            WaNativeClient nativeClient=get(c);
            JSONObject st=check(nativeClient.nativeGetStatus());if(!st.optBoolean("loggedIn")||"logged_out".equals(st.optString("state")))throw new IOException("Vincula WhatsApp primero");
            if(webp.length()>500*1024)throw new IOException("El sticker supera 500 KB");
            return check(nativeClient.nativeSendPlainSticker(webp.getAbsolutePath(),512,animated?1:0,target));
        }
    }
    static boolean linked(JSONObject st){return st!=null&&st.optBoolean("loggedIn")&&!"logged_out".equals(st.optString("state"));}
}
