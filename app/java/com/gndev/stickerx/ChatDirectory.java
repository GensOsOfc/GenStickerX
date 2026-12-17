package com.gndev.stickerx;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.util.*;

/** Read only the linked client's own contact metadata, never message content or keys. */
final class ChatDirectory {
 static final class Entry {
  final String number, name, source;
  Entry(String n,String label,String s){number=n;name=label;source=s;}
  String label(){return name.isEmpty()?"+"+number:name+"  ·  +"+number;}
 }
 static final class Result {
  final ArrayList<Entry> entries=new ArrayList<>();
  int cached; String warning="";
 }
 static String phone(String jid,Map<String,String> lids){
  if(jid==null)return null;
  String[] parts=jid.split("@",-1);if(parts.length!=2)return null;
  String user=parts[0].split(":",2)[0];
  if(parts[1].equals("lid"))user=lids.get(user);
  else if(!parts[1].equals("s.whatsapp.net"))return null;
  if(user==null)return null;
  if(user.endsWith("@s.whatsapp.net"))user=user.substring(0,user.indexOf('@')).split(":",2)[0];
  return user.matches("[1-9][0-9]{6,14}")?user:null;
 }
 static String first(Cursor c,int start){for(int i=start;i<c.getColumnCount();i++){String s=c.getString(i);if(s!=null&&!s.trim().isEmpty())return s.trim();}return "";}
 static Result read(Context context,String ownPhone,List<String> recent){
  Result r=new Result();LinkedHashMap<String,Entry> entries=new LinkedHashMap<>();
  File f=new File(context.getNoBackupFilesDir(),"wa_native.db");
  if(f.isFile())try(SQLiteDatabase db=SQLiteDatabase.openDatabase(f.getPath(),null,SQLiteDatabase.OPEN_READONLY|SQLiteDatabase.NO_LOCALIZED_COLLATORS)){
   String ownJid=null;
   try(Cursor c=db.rawQuery("SELECT jid FROM whatsmeow_device",null)){while(c.moveToNext()){String j=c.getString(0);if(ownPhone.equals(phone(j,Collections.<String,String>emptyMap()))){ownJid=j;break;}}}
   if(ownJid!=null){
    Map<String,String> lids=new HashMap<>();
    try(Cursor c=db.rawQuery("SELECT lid,pn FROM whatsmeow_lid_map",null)){while(c.moveToNext()){String key=c.getString(0);if(key!=null)lids.put(key.split("@",2)[0],c.getString(1));}}catch(Exception ignored){}
    try(Cursor c=db.rawQuery("SELECT their_jid,full_name,first_name,push_name,business_name FROM whatsmeow_contacts WHERE our_jid=?",new String[]{ownJid})){while(c.moveToNext()){
     String n=phone(c.getString(0),lids);if(n==null||n.equals(ownPhone))continue;
     String label=first(c,1);Entry old=entries.get(n);if(old==null||old.name.isEmpty())entries.put(n,new Entry(n,label,"WhatsApp · contacto sincronizado"));
    }}
    try(Cursor c=db.rawQuery("SELECT chat_jid FROM whatsmeow_chat_settings WHERE our_jid=?",new String[]{ownJid})){while(c.moveToNext()){String n=phone(c.getString(0),lids);if(n!=null&&!n.equals(ownPhone)&&!entries.containsKey(n))entries.put(n,new Entry(n,"","WhatsApp · chat conocido"));}}catch(Exception ignored){}
   }else r.warning="No se pudo identificar la cuenta en la base local.";
  }catch(Exception e){r.warning="No se pudo leer la agenda sincronizada: "+e.getClass().getSimpleName();}
  else r.warning="El motor todavía no tiene una base de datos local.";
  r.cached=entries.size();
  for(String n:recent)if(n!=null&&n.matches("[1-9][0-9]{6,14}")&&!n.equals(ownPhone)&&!entries.containsKey(n))entries.put(n,new Entry(n,"","Envío reciente de GenStickerX"));
  r.entries.addAll(entries.values());Collections.sort(r.entries,(x,y)->x.label().compareToIgnoreCase(y.label()));return r;
 }
}
