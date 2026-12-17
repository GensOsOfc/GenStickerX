package com.gndev.stickerx;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
public class ShareProvider extends ContentProvider {
 public boolean onCreate(){
return true;
}
 private File file(Uri u)throws FileNotFoundException{
String n=u.getLastPathSegment();
if(n==null||!n.matches("[a-zA-Z0-9_-]+\\.(mp4|m4a|webp|wav|ogg|mp3|aac|flac|opus|amr|3gp|bin)"))throw new FileNotFoundException();
File f=new File(new File(getContext().getCacheDir(),"exports"),n);
if(!f.isFile())throw new FileNotFoundException();
return f;
}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
if(!"r".equals(mode))throw new FileNotFoundException();
return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);
}
 public String getType(Uri u){
String n=u.getLastPathSegment();
if(n==null)return "application/octet-stream";
if(n.endsWith(".mp4"))return "video/mp4";
if(n.endsWith(".webp"))return "image/webp";
String t=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(n.substring(n.lastIndexOf('.')+1));
return t==null?"audio/*":t;
}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){
try{
File f=file(u);
String[] cols=p==null?new String[]{
OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}
:p;
MatrixCursor c=new MatrixCursor(cols);
Object[] v=new Object[cols.length];
for(int i=0;
i<cols.length;
i++)v[i]=cols[i].equals(OpenableColumns.DISPLAY_NAME)?f.getName():cols[i].equals(OpenableColumns.SIZE)?f.length():null;
c.addRow(v);
return c;
}
catch(Exception e){
return null;
}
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
