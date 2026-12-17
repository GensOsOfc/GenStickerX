package com.gndev.stickerx;
import android.content.Context;
import android.graphics.*;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.util.*;
public final class PackStore {
 public static final int MAX=30, LIMIT=100*1024;
 final File root;
 final Context ctx;
 public PackStore(Context c){
ctx=c.getApplicationContext();
root=new File(ctx.getFilesDir(),"packs");
root.mkdirs();
}
 public static class Pack {
  public String id,name,author;
 public long version;
 public boolean animated;
 public final ArrayList<String> files=new ArrayList<>();
  Pack(String i,String n,String a){
id=i;
name=n;
author=a;
version=System.currentTimeMillis();
}
 }
 File dir(String id){
if(id==null||!id.matches("[a-f0-9]{32}"))throw new IllegalArgumentException("ID inválido");
return new File(root,id);
}
 public File asset(String id,String name){
if(!name.equals("tray.png")&&!name.matches("[a-f0-9]{32}\\.webp"))throw new IllegalArgumentException("Archivo inválido");
return new File(dir(id),name);
}
 static String id(){
return UUID.randomUUID().toString().replace("-","");
}
 public synchronized Pack get(String id){
try{
File f=new File(dir(id),"pack.json");
try(InputStream in=new FileInputStream(f)){
ByteArrayOutputStream out=new ByteArrayOutputStream();
byte[] b=new byte[4096];
int n;
while((n=in.read(b))!=-1)out.write(b,0,n);
JSONObject j=new JSONObject(out.toString("UTF-8"));
Pack p=new Pack(id,j.getString("name"),j.getString("author"));
p.version=j.getLong("version");
p.animated=j.optBoolean("animated");
JSONArray a=j.getJSONArray("files");
for(int i=0;
i<a.length();
i++){
String s=a.getString(i);
if(asset(id,s).isFile())p.files.add(s);
}
return p;
}
}
catch(Exception e){
return null;
}
}
 public synchronized ArrayList<Pack> all(){
ArrayList<Pack> a=new ArrayList<>();
File[] ds=root.listFiles();
if(ds!=null)for(File d:ds){
Pack p=get(d.getName());
if(p!=null)a.add(p);
}
Collections.sort(a,(x,y)->Long.compare(y.version,x.version));
return a;
}
 public synchronized Pack create(String name,String author,boolean animated)throws Exception{
Pack p=new Pack(id(),name,author);
p.animated=animated;
dir(p.id).mkdirs();
save(p);
return p;
}
 public synchronized void save(Pack p)throws Exception{
p.version=Math.max(p.version+1,System.currentTimeMillis());
JSONObject j=new JSONObject();
j.put("name",p.name);
j.put("author",p.author);
j.put("version",p.version);
j.put("animated",p.animated);
j.put("files",new JSONArray(p.files));
android.util.AtomicFile af=new android.util.AtomicFile(new File(dir(p.id),"pack.json"));
FileOutputStream out=af.startWrite();
try{
out.write(j.toString().getBytes("UTF-8"));
af.finishWrite(out);
}
catch(Exception e){
af.failWrite(out);
throw e;
}
}
 public synchronized void add(Pack p,Bitmap bitmap)throws Exception{
if(p.animated)throw new IOException("Paquete animado");
addBytes(p,encode(bitmap),bitmap);
}
 public synchronized void addBytes(Pack p,byte[] data,Bitmap bitmap)throws Exception{
if(p.files.size()>=MAX)throw new IOException("Máximo 30 stickers");
if(data.length>(p.animated?500:100)*1024)throw new IOException("Archivo demasiado pesado");
String name=id()+".webp";
File f=asset(p.id,name);
try(FileOutputStream out=new FileOutputStream(f)){
out.write(data);
}
p.files.add(name);
try{
if(p.files.size()==1)tray(p,bitmap);
save(p);
}
catch(Exception e){
p.files.remove(name);
f.delete();
throw e;
}
}
 public File sound(String id,String name){asset(id,name);return new File(dir(id),name+".ogg");}
 private File soundMeta(String id,String name){asset(id,name);return new File(dir(id),name+".ms");}
 public int soundDuration(String id,String name)throws IOException{try(DataInputStream in=new DataInputStream(new FileInputStream(soundMeta(id,name)))){return in.readInt();}}
 public synchronized void addSound(Pack p,byte[] data,Bitmap bitmap,File audio,int duration)throws Exception{
  addBytes(p,data,bitmap);String name=p.files.get(p.files.size()-1);
  try{try(InputStream in=new FileInputStream(audio);OutputStream out=new FileOutputStream(sound(p.id,name))){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
   try(DataOutputStream out=new DataOutputStream(new FileOutputStream(soundMeta(p.id,name)))){out.writeInt(duration);}
  }catch(Exception e){remove(p,name);throw e;}
 }
 public synchronized void remove(Pack p,String file)throws Exception{
int index=p.files.indexOf(file);
if(index<0)return;
p.files.remove(index);
try{
if(index==0&&!p.files.isEmpty()){
Bitmap b=BitmapFactory.decodeFile(asset(p.id,p.files.get(0)).getPath());
if(b!=null){
tray(p,b);
b.recycle();
}
}
save(p);
}
catch(Exception e){
p.files.add(index,file);
throw e;
}
asset(p.id,file).delete();
sound(p.id,file).delete();soundMeta(p.id,file).delete();
if(p.files.isEmpty())asset(p.id,"tray.png").delete();
}
 public synchronized void delete(Pack p){
File[] fs=dir(p.id).listFiles();
if(fs!=null)for(File f:fs)f.delete();
dir(p.id).delete();
}
 private void tray(Pack p,Bitmap b)throws Exception{
Bitmap s=Bitmap.createScaledBitmap(b,96,96,true);
try(FileOutputStream out=new FileOutputStream(asset(p.id,"tray.png"))){
if(!s.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("Error de icono");
}
finally{
if(s!=b)s.recycle();
}
}
 public static byte[] encode(Bitmap b)throws IOException{
Bitmap src= b.getWidth()==512&&b.getHeight()==512?b:Bitmap.createScaledBitmap(b,512,512,true);
try{
for(int pass=0;
pass<3;
pass++){
Bitmap candidate=src;
if(pass>0){
int size=pass==1?384:256;
Bitmap small=Bitmap.createScaledBitmap(src,size,size,true);
candidate=Bitmap.createScaledBitmap(small,512,512,true);
if(small!=candidate)small.recycle();
}
try{
for(int q=95;
q>=5;
q-=10){
ByteArrayOutputStream out=new ByteArrayOutputStream();
Bitmap.CompressFormat fmt=Build.VERSION.SDK_INT>=30?Bitmap.CompressFormat.WEBP_LOSSY:Bitmap.CompressFormat.WEBP;
if(candidate.compress(fmt,q,out)&&out.size()<LIMIT)return out.toByteArray();
}
}
finally{
if(candidate!=src)candidate.recycle();
}
}
throw new IOException("No se pudo reducir el sticker a menos de 100 KB");
}
finally{
if(src!=b)src.recycle();
}
}
}
