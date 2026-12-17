package com.gndev.stickerx;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
public class MainActivity extends Activity {
 private Studio studio;
 @Override public void onCreate(Bundle b){
super.onCreate(b);
applyOrientation();
studio=new Studio(this);
studio.start();
}
 void applyOrientation(){
 boolean auto=getPreferences(0).getBoolean("auto_rotation",false);
 setRequestedOrientation(auto?android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER:android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
 }
 @Override protected void onActivityResult(int r,int c,Intent d){
super.onActivityResult(r,c,d);
if(studio!=null)studio.result(r,c,d);
}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){
super.onRequestPermissionsResult(r,p,g);
if(studio!=null&&r==83&&g.length>0&&g[0]==0)studio.record();
}
 @Override public void onBackPressed(){
if(studio==null||!studio.back())super.onBackPressed();
}
 @Override protected void onStop(){
super.onStop();
if(studio!=null)studio.stopPlayback();
}
 @Override protected void onDestroy(){
if(studio!=null)studio.close();
super.onDestroy();
}
}
