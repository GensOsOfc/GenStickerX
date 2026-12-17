package com.gndev.stickerx;
import android.app.*;import android.content.*;import android.os.*;
public final class WaPairingService extends Service {
 public static void start(Context c,String code){Intent i=new Intent(c,WaPairingService.class);try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);}catch(Exception ignored){}}
 public static void stop(Context c){try{c.stopService(new Intent(c,WaPairingService.class));}catch(Exception ignored){}}
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){try{Notification.Builder b;if(Build.VERSION.SDK_INT>=26){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);nm.createNotificationChannel(new NotificationChannel("gsx_pair","Vinculación WhatsApp",NotificationManager.IMPORTANCE_LOW));b=new Notification.Builder(this,"gsx_pair");}else b=new Notification.Builder(this);Notification n=b.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setContentTitle("Vinculando GenStickerX").setContentText("Completa el código en WhatsApp").setVisibility(Notification.VISIBILITY_SECRET).setOngoing(true).build();if(Build.VERSION.SDK_INT>=34)startForeground(49201,n,2048);else startForeground(49201,n);new Handler(Looper.getMainLooper()).postDelayed(()->stopSelf(),150000);}catch(Exception e){stopSelf();}return START_NOT_STICKY;}
}
