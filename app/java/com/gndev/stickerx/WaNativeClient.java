package com.gndev.stickerx;
public final class WaNativeClient {
 static {System.loadLibrary("wa_native"); System.loadLibrary("stickers");}
 public native String nativeInit(String dbPath);
 public native String nativeGetStatus();
 public native String nativePairPhone(String phone);
 public native String nativeSendSoundSticker(String webp,String ogg,int seconds,int side,String waveform,String target);
 public native String nativeSendPlainSticker(String webp,int side,int animated,String target);
 public native String nativeLogout();
}
