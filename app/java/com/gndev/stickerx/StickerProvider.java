package com.gndev.stickerx;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.*;
public class StickerProvider extends ContentProvider {
 private PackStore store;
 private String authority;
 private static final String[] META={
"sticker_pack_identifier","sticker_pack_name","sticker_pack_publisher","sticker_pack_icon","android_play_store_link","ios_app_download_link","sticker_pack_publisher_email","sticker_pack_publisher_website","sticker_pack_privacy_policy_website","sticker_pack_license_agreement_website","image_data_version","whatsapp_will_not_cache_stickers","animated_sticker_pack"}
;
 private static final String[] ITEMS={
"sticker_file_name","sticker_emoji","sticker_accessibility_text"}
;
 public boolean onCreate(){
store=new PackStore(getContext());
authority=getContext().getPackageName()+".stickers";
return true;
}
 private boolean ready(PackStore.Pack p){
return p!=null&&p.files.size()>=3&&p.files.size()<=30&&store.asset(p.id,"tray.png").isFile();
}
 public Cursor query(Uri u,String[] pr,String sel,String[] args,String sort){
List<String> a=u.getPathSegments();
if(!authority.equals(u.getAuthority())||a.isEmpty())throw new IllegalArgumentException("URI inválida");
if(a.get(0).equals("metadata")&&a.size()<=2){
MatrixCursor c=new MatrixCursor(META);
for(PackStore.Pack p:store.all())if(ready(p)&&(a.size()==1||p.id.equals(a.get(1))))c.addRow(new Object[]{
p.id,p.name,p.author,"tray.png","","","","","","",String.valueOf(p.version),0,p.animated?1:0}
);
c.setNotificationUri(getContext().getContentResolver(),u);
return c;
}
if(a.get(0).equals("stickers")&&a.size()==2){
MatrixCursor c=new MatrixCursor(ITEMS);
PackStore.Pack p=store.get(a.get(1));
if(ready(p))for(String f:p.files)c.addRow(new Object[]{
f,"🙂","Sticker personalizado"}
);
c.setNotificationUri(getContext().getContentResolver(),u);
return c;
}
throw new IllegalArgumentException("URI inválida");
}
 public String getType(Uri u){
List<String>a=u.getPathSegments();
if(a.size()>0&&a.get(0).equals("metadata"))return "vnd.android.cursor."+(a.size()==1?"dir":"item")+"/vnd."+authority+".metadata";
if(a.size()==2&&a.get(0).equals("stickers"))return "vnd.android.cursor.dir/vnd."+authority+".stickers";
if(a.size()==3&&a.get(0).equals("stickers_asset"))return a.get(2).equals("tray.png")?"image/png":"image/webp";
throw new IllegalArgumentException("URI inválida");
}
 @Override public AssetFileDescriptor openAssetFile(Uri u,String mode)throws FileNotFoundException{
if(!"r".equals(mode))throw new FileNotFoundException("Solo lectura");
List<String>a=u.getPathSegments();
if(!authority.equals(u.getAuthority())||a.size()!=3||!a.get(0).equals("stickers_asset"))throw new FileNotFoundException();
PackStore.Pack p=store.get(a.get(1));
if(!ready(p)||(!a.get(2).equals("tray.png")&&!p.files.contains(a.get(2))))throw new FileNotFoundException();
File f=store.asset(p.id,a.get(2));
return new AssetFileDescriptor(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY),0,f.length());
}
 public Uri insert(Uri u,ContentValues v){
throw new UnsupportedOperationException();
}
public int update(Uri u,ContentValues v,String s,String[] a){
throw new UnsupportedOperationException();
}
public int delete(Uri u,String s,String[] a){
throw new UnsupportedOperationException();
}
}
