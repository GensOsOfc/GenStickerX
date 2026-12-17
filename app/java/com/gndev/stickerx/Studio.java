package com.gndev.stickerx;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

/** Interfaz de GenStickerX 1.2 (diseño nuevo, tema claro y oscuro). */
public final class Studio {
 static final String VERSION="1.2";
 final Activity a;
 final PackStore store;
 final Handler ui=new Handler(Looper.getMainLooper());
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final File exports;
 boolean dark=true,busy=false,closed=false;

 // ---------- Paleta ----------
 int bg,surface,surface2,dialogBg,outline,ink,ink2,muted,primary,onPrimary,container,onContainer,warnBg,warnInk,warn,danger,dangerBg;

 // ---------- Estado del editor ----------
 ImageView canvas;
 Bitmap base,shown;
 Uri visual,audio;
 boolean moving=false,original=true,playing=false;
 int videoDuration=3000,audioDuration=3000,vStart=0,vEnd=3000,aStart=0,aEnd=3000;
 float volume=1;
 MediaEngine.Edit edit=new MediaEngine.Edit();
 final ArrayDeque<MediaEngine.Edit> undoStack=new ArrayDeque<>();
 String tool="Ajuste";
 int frameBytes=0;
 boolean textSnapped=false;
 PackStore.Pack current;
 MediaRecorder recorder;
 File recording;
 MediaPlayer player;
 int playToken=0;
 String page="home";
 int generation=0;
 boolean recordingNow=false;
 ArrayList<Bitmap> previewFrames=new ArrayList<>();
 JSONObject lastStatus;
 Uri thumbsFor,peaksFor;
 Bitmap[] thumbs;
 float[] peaks;
 TrimBar videoBar,audioBar;

 // ---------- Vistas activas ----------
 FrameLayout frame;
 LinearLayout root,header,body,bottom,toolPanel,toolBar;
 TextView infoLeft,infoRight;
 ImageView undoBtn,playIcon;
 Dialog progressDialog,activeSheet;
 TextView progressMsg;

 // ---------- Envío ----------
 interface Sender{void go(String number,String label);}
 Sender pendingSender;
 Runnable targetBack,linkBack;

 Studio(Activity activity){
  a=activity;
  store=new PackStore(a);
  exports=new File(a.getCacheDir(),"exports");
  exports.mkdirs();
  dark=a.getPreferences(0).getBoolean("dark",true);
 }
 SharedPreferences prefs(){return a.getPreferences(0);}
 int dp(float n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
 void palette(){
  if(dark){
   bg=0xff111311;surface=0xff1A1D1A;surface2=0xff232723;dialogBg=0xff1F231F;outline=0xff3A413A;ink=0xffECEFE9;ink2=0xffC4CBC2;muted=0xffA7AFA5;
   primary=0xff9ED67F;onPrimary=0xff112406;container=0xff2C4421;onContainer=0xffCDEDB9;warnBg=0xff2A2418;warnInk=0xffF6E3B4;warn=0xffF2C66D;danger=0xffFFB4A8;dangerBg=0xff4A211B;
  }else{
   bg=0xffF6F8F3;surface=0xffFFFFFF;surface2=0xffEDF1EA;dialogBg=0xffFFFFFF;outline=0xffC9D1C6;ink=0xff171D17;ink2=0xff3F483E;muted=0xff59635A;
   primary=0xff3B6E22;onPrimary=0xffFFFFFF;container=0xffD4EDC2;onContainer=0xff163A06;warnBg=0xffFFF1CC;warnInk=0xff4A3A10;warn=0xff8A6400;danger=0xffB3261E;dangerBg=0xffF9DEDC;
  }
 }
 void start(){home();}

 // =====================================================================
 // Piezas de interfaz
 // =====================================================================
 interface IntCb{void on(int v);}
 interface BoolCb{void on(boolean v);}
 interface IntFmt{String f(int v);}
 interface Fail{void on(Exception e);}
 interface PackCb{void on(PackStore.Pack p);}

 GradientDrawable round(int color,float r){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;}
 GradientDrawable outlined(int fill,int stroke,float r){GradientDrawable d=round(fill,r);d.setStroke(dp(1),stroke);return d;}
 GradientDrawable dashed(int stroke,float r){GradientDrawable d=round(Color.TRANSPARENT,r);d.setStroke(dp(1.2f),stroke,dp(5),dp(4));return d;}
 Drawable press(Drawable content,float r){
  return new RippleDrawable(ColorStateList.valueOf(dark?0x26FFFFFF:0x1F000000),content,content==null?round(Color.WHITE,r):null);
 }
 TextView text(String s,float sp,int color,int weight){
  TextView t=new TextView(a);
  t.setText(s);
  t.setTextSize(sp);
  t.setTextColor(color);
  t.setIncludeFontPadding(true);
  if(weight==1)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
  else if(weight==2)t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
  return t;
 }
 LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
 LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-2,1);}
 void gap(LinearLayout l,int n){View v=new View(a);l.addView(v,new LinearLayout.LayoutParams(dp(n),dp(n)));}
 void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
 void addGap(LinearLayout l,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);l.addView(v,p);}
 ImageView icon(String d,int color,int size){
  ImageView v=new ImageView(a);
  boolean fill=d==Svg.PLAY||d==Svg.STOP;
  v.setImageDrawable(new Svg.Icon(d,color,fill,d==Svg.MORE?3.2f:1.8f));
  v.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));
  return v;
 }
 ImageView iconBtn(String d,int color,String desc,View.OnClickListener c){
  ImageView v=icon(d,color,48);
  v.setPadding(dp(12),dp(12),dp(12),dp(12));
  v.setBackground(press(null,24));
  v.setContentDescription(desc);
  v.setOnClickListener(c);
  return v;
 }
 static final int PRIMARY=0,OUTLINE=1,TONAL=2,TEXT=3,DANGER=4;
 LinearLayout btn(String label,int kind,String iconD,View.OnClickListener c){
  LinearLayout b=row();
  b.setGravity(Gravity.CENTER);
  b.setMinimumHeight(dp(kind==TEXT||kind==DANGER?40:48));
  b.setPadding(dp(kind==TEXT?12:20),0,dp(kind==TEXT?12:20),0);
  int fg=kind==PRIMARY?onPrimary:kind==TONAL?onContainer:kind==TEXT?primary:kind==DANGER?danger:ink;
  Drawable content=kind==PRIMARY?round(primary,24):kind==TONAL?round(container,24):kind==OUTLINE?outlined(Color.TRANSPARENT,outline,24):null;
  b.setBackground(press(content,24));
  if(iconD!=null){ImageView i=icon(iconD,fg,18);b.addView(i);gap(b,8);}
  TextView t=text(label,15,fg,1);
  t.setGravity(Gravity.CENTER);
  t.setMaxLines(1);
  t.setEllipsize(TextUtils.TruncateAt.END);
  b.addView(t);
  b.setOnClickListener(c);
  b.setContentDescription(label);
  return b;
 }
 TextView chip(String label,boolean on,View.OnClickListener c){
  TextView t=text(on?"✓  "+label:label,14,on?onContainer:ink,1);
  t.setGravity(Gravity.CENTER);
  t.setMinHeight(dp(40));
  t.setPadding(dp(14),0,dp(14),0);
  t.setBackground(press(on?round(container,10):outlined(Color.TRANSPARENT,outline,10),10));
  t.setOnClickListener(c);
  return t;
 }
 LinearLayout segmented(String[] opts,int sel,IntCb cb){
  LinearLayout r=row();
  r.setBackground(outlined(Color.TRANSPARENT,outline,20));
  r.setClipToOutline(true);
  for(int i=0;i<opts.length;i++){
   final int idx=i;
   boolean on=i==sel;
   TextView t=text(opts[i],14,on?onContainer:ink,1);
   t.setGravity(Gravity.CENTER);
   t.setMinHeight(dp(40));
   t.setBackground(press(on?round(container,0):null,0));
   t.setOnClickListener(v->cb.on(idx));
   r.addView(t,new LinearLayout.LayoutParams(0,dp(40),1));
   if(i<opts.length-1){View s=new View(a);s.setBackgroundColor(outline);r.addView(s,new LinearLayout.LayoutParams(dp(1),-1));}
  }
  return r;
 }
 LinearLayout switchRow(String title,String sub,boolean on,BoolCb cb){
  LinearLayout r=row();
  r.setMinimumHeight(dp(56));
  LinearLayout t=col();
  t.addView(text(title,16,ink,0));
  if(sub!=null){TextView s=text(sub,13,muted,0);t.addView(s);}
  r.addView(t,weight());
  Switch sw=new Switch(a);
  sw.setChecked(on);
  int[][] states={{android.R.attr.state_checked},{}};
  sw.setThumbTintList(new ColorStateList(states,new int[]{onPrimary==0xffFFFFFF?0xffFFFFFF:0xff112406,dark?0xff8A9388:0xff79747E}));
  sw.setTrackTintList(new ColorStateList(states,new int[]{primary,dark?0xff3A413A:0xffE0E4DD}));
  sw.setOnCheckedChangeListener((v,c)->cb.on(c));
  r.addView(sw);
  r.setOnClickListener(v->sw.toggle());
  return r;
 }
 LinearLayout listRow(String iconD,boolean circle,String title,String sub,String trailing,int titleColor,View.OnClickListener c){
  LinearLayout r=row();
  r.setMinimumHeight(dp(sub==null?56:64));
  r.setPadding(dp(20),dp(8),dp(16),dp(8));
  if(iconD!=null){
   if(circle){
    FrameLayout f=new FrameLayout(a);
    f.setBackground(round(surface2,20));
    ImageView i=icon(iconD,onContainer==0xffCDEDB9?onContainer:primary,20);
    f.addView(i,new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
    r.addView(f,lp(dp(40),dp(40)));
   }else r.addView(icon(iconD,titleColor==danger?danger:ink2,22));
   gap(r,16);
  }
  LinearLayout t=col();
  t.addView(text(title,16,titleColor,0));
  if(sub!=null)t.addView(text(sub,13,muted,0));
  r.addView(t,weight());
  if(trailing!=null)r.addView(icon(trailing,muted,18));
  r.setBackground(press(null,0));
  r.setOnClickListener(c);
  return r;
 }
 LinearLayout slider(String label,int max,int progress,IntFmt fmt,IntCb cb,Runnable onStart,Runnable onStop){
  LinearLayout r=row();
  TextView l=text(label,13,muted,0);
  r.addView(l,lp(dp(64),-2));
  SeekBar s=new SeekBar(a);
  s.setMax(max);
  s.setProgress(Math.max(0,Math.min(max,progress)));
  s.setProgressTintList(ColorStateList.valueOf(primary));
  s.setThumbTintList(ColorStateList.valueOf(primary));
  s.setProgressBackgroundTintList(ColorStateList.valueOf(outline));
  TextView v=text(fmt.f(progress),13,ink,0);
  v.setGravity(Gravity.END);
  s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int p,boolean user){v.setText(fmt.f(p));if(user)cb.on(p);}
   public void onStartTrackingTouch(SeekBar b){if(onStart!=null)onStart.run();}
   public void onStopTrackingTouch(SeekBar b){if(onStop!=null)onStop.run();}
  });
  r.addView(s,new LinearLayout.LayoutParams(0,dp(40),1));
  r.addView(v,lp(dp(48),-2));
  return r;
 }
 TextView label(String s){TextView t=text(s,13,muted,0);t.setPadding(0,0,0,dp(8));return t;}
 TextView section(String s){TextView t=text(s,14,primary,1);t.setPadding(dp(20),dp(16),dp(20),dp(4));return t;}
 EditText field(String hint,String value,int type){
  EditText e=new EditText(a);
  e.setSingleLine(true);
  e.setInputType(type);
  e.setText(value);
  e.setHint(hint);
  e.setTextColor(ink);
  e.setHintTextColor(muted);
  e.setTextSize(16);
  e.setPadding(dp(16),0,dp(16),0);
  e.setMinHeight(dp(52));
  StateListDrawable st=new StateListDrawable();
  GradientDrawable on=round(Color.TRANSPARENT,12);on.setStroke(dp(2),primary);
  st.addState(new int[]{android.R.attr.state_focused},on);
  st.addState(new int[]{},outlined(Color.TRANSPARENT,dark?0xff5A615A:0xff8A9388,12));
  e.setBackground(st);
  return e;
 }
 LinearLayout labeled(String l,View v){LinearLayout c=col();c.addView(label(l));add(c,v);return c;}
 LinearLayout note(String iconD,String s,int fg,int bgc){
  LinearLayout r=row();
  r.setGravity(Gravity.TOP);
  r.setPadding(dp(14),dp(12),dp(14),dp(12));
  r.setBackground(round(bgc,16));
  ImageView i=icon(iconD,fg,20);
  r.addView(i);
  gap(r,12);
  r.addView(text(s,13,fg==warn?warnInk:fg,0),weight());
  return r;
 }
 void toast(String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
 void error(Exception e){
  String m=message(e);
  if(m.length()<70||closed||a.isFinishing()){toast(m);return;}
  LinearLayout c=col();
  c.addView(text("No se pudo completar",22,ink,0));
  TextView t=text(m,14,muted,0);
  t.setTextIsSelectable(true);
  t.setPadding(0,dp(10),0,0);
  c.addView(t);
  LinearLayout r=row();r.setGravity(Gravity.END);r.setPadding(0,dp(16),0,0);
  final Dialog[] d=new Dialog[1];
  r.addView(btn("Copiar",TEXT,null,v->{
   android.content.ClipboardManager cm=(android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
   if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("Error de GenStickerX",m));toast("Detalle copiado");}
  }));
  r.addView(btn("Cerrar",TEXT,null,v->d[0].dismiss()));
  add(c,r);
  d[0]=card(c);
 }
 String message(Exception e){return e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}
 String sec(int ms){return String.format(Locale.ROOT,"%.1f",ms/1000f).replace('.',',')+" s";}
 String speedLabel(float s){return (s==.5f?"0,5":s==.75f?"0,75":s==1.5f?"1,5":String.valueOf((int)s))+"×";}

 /** Pantalla con barra superior, contenido con scroll y barra inferior opcional. */
 void screen(String title,Runnable back){
  palette();
  window();
  frame=new FrameLayout(a);
  frame.setBackgroundColor(bg);
  frame.setFitsSystemWindows(true);
  root=col();
  header=row();
  header.setPadding(dp(back==null?16:4),0,dp(8),0);
  header.setMinimumHeight(dp(64));
  if(back!=null)header.addView(iconBtn(Svg.BACK,ink,"Volver",v->back.run()));
  if(title!=null){TextView t=text(title,22,ink,0);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);t.setPadding(dp(back==null?0:4),0,0,0);header.addView(t,weight());}
  root.addView(header,lp(-1,dp(64)));
  ScrollView scroll=new ScrollView(a);
  scroll.setFillViewport(true);
  body=col();
  body.setPadding(0,0,0,dp(24));
  scroll.addView(body);
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  bottom=col();
  bottom.setVisibility(View.GONE);
  bottom.setPadding(dp(16),dp(12),dp(16),dp(16));
  root.addView(bottom,lp(-1,-2));
  frame.addView(root,new FrameLayout.LayoutParams(-1,-1));
  a.setContentView(frame);
 }
 void window(){
  a.getWindow().setStatusBarColor(bg);
  a.getWindow().setNavigationBarColor(bg);
  int flags=0;
  if(!dark){flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;if(Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;}
  a.getWindow().getDecorView().setSystemUiVisibility(flags);
 }
 void showBottom(){
  bottom.setVisibility(View.VISIBLE);
  GradientDrawable d=new GradientDrawable();d.setColor(bg);
  LayerDrawable l=new LayerDrawable(new Drawable[]{new ColorDrawable(surface2),d});
  l.setLayerInset(1,0,dp(1),0,0);
  bottom.setBackground(l);
 }
 LinearLayout padded(int h,int v){LinearLayout l=col();l.setPadding(dp(h),dp(v),dp(h),0);return l;}

 /** Hoja inferior. */
 Dialog sheet(LinearLayout content){
  if(activeSheet!=null&&activeSheet.isShowing())activeSheet.dismiss();
  Dialog d=new Dialog(a);
  d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout box=col();
  GradientDrawable g=new GradientDrawable();g.setColor(surface);
  float r=dp(28);g.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
  box.setBackground(g);
  box.setPadding(0,dp(12),0,dp(20));
  View handle=new View(a);handle.setBackground(round(dark?0xff5A615A:0xffC9D1C6,2));
  LinearLayout.LayoutParams hp=lp(dp(32),dp(4));hp.gravity=Gravity.CENTER_HORIZONTAL;hp.bottomMargin=dp(18);
  box.addView(handle,hp);
  add(box,content);
  d.setContentView(box);
  Window w=d.getWindow();
  if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setGravity(Gravity.BOTTOM);w.setDimAmount(.6f);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);}
  d.show();
  if(w!=null)w.setLayout(-1,-2);
  activeSheet=d;
  return d;
 }
 /** Diálogo centrado. */
 Dialog card(LinearLayout content){
  Dialog d=new Dialog(a);
  d.requestWindowFeature(Window.FEATURE_NO_TITLE);
  content.setBackground(round(dialogBg,28));
  content.setPadding(dp(24),dp(24),dp(24),dp(16));
  d.setContentView(content);
  Window w=d.getWindow();
  if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setDimAmount(.6f);}
  d.show();
  if(w!=null)w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-dp(48),dp(420)),-2);
  return d;
 }
 void confirm(String title,String msg,String ok,boolean danger,Runnable yes){
  LinearLayout c=col();
  c.addView(text(title,24,ink,0));
  if(msg!=null){TextView m=text(msg,14,muted,0);m.setPadding(0,dp(12),0,0);c.addView(m);}
  LinearLayout r=row();r.setGravity(Gravity.END);r.setPadding(0,dp(20),0,0);
  final Dialog[] d=new Dialog[1];
  r.addView(btn("Cancelar",TEXT,null,v->d[0].dismiss()));
  r.addView(btn(ok,danger?DANGER:TEXT,null,v->{d[0].dismiss();yes.run();}));
  add(c,r);
  d[0]=card(c);
 }
 void listSheet(String title,String[] items,String[] subs,IntCb cb){
  LinearLayout c=col();
  TextView t=text(title,22,ink,0);t.setPadding(dp(24),0,dp(24),dp(8));c.addView(t);
  final Dialog[] d=new Dialog[1];
  for(int i=0;i<items.length;i++){final int idx=i;add(c,listRow(null,false,items[i],subs==null?null:subs[i],null,ink,v->{d[0].dismiss();cb.on(idx);}));}
  d[0]=sheet(c);
 }

 // =====================================================================
 // Inicio
 // =====================================================================
 void home(){
  stopPlayback();
  page="home";
  screen(null,null);
  ImageView logo=new ImageView(a);logo.setImageDrawable(new Svg.Logo(false));
  header.addView(logo,lp(dp(32),dp(32)));
  gap(header,12);
  header.addView(text("GenStickerX",22,ink,0),weight());
  header.addView(iconBtn(Svg.SETTINGS,ink2,"Ajustes",v->settings()));

  final LinearLayout statusBox=padded(16,4);
  add(body,statusBox);
  renderStatus(statusBox,lastStatus,null);
  refreshStatus(statusBox);

  ArrayList<PackStore.Pack> list=store.all();
  if(list.isEmpty()){
   LinearLayout e=col();
   e.setGravity(Gravity.CENTER_HORIZONTAL);
   e.setPadding(dp(32),dp(64),dp(32),0);
   ImageView big=new ImageView(a);big.setImageDrawable(new Svg.Logo(false));
   e.addView(big,lp(dp(96),dp(96)));
   TextView t=text("Aún no tienes stickers",24,ink,0);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(20),0,dp(8));e.addView(t);
   TextView s=text("Crea el primero desde una foto, un video o un GIF. Si quieres, le pones tu voz.",15,muted,0);s.setGravity(Gravity.CENTER);e.addView(s);
   addGap(e,btn("Crear mi primer sticker",PRIMARY,null,v->newSticker()),24);
   add(body,e);
   return;
  }
  LinearLayout head=row();
  head.setPadding(dp(20),dp(24),dp(8),dp(8));
  head.addView(text("Tus paquetes",16,ink,1),weight());
  head.addView(btn("Nuevo paquete",TEXT,null,v->newPack(null,p->pack(p.id))));
  add(body,head);
  LinearLayout grid=padded(16,0);
  LinearLayout r=null;
  for(int i=0;i<list.size();i++){
   if(i%2==0){r=row();r.setGravity(Gravity.TOP);addGap(grid,r,i==0?0:12);}
   LinearLayout.LayoutParams p=weight();
   if(i%2==0)p.rightMargin=dp(6);else p.leftMargin=dp(6);
   r.addView(packCard(list.get(i)),p);
  }
  if(list.size()%2==1)r.addView(new View(a),weight());
  add(body,grid);
  body.setPadding(0,0,0,dp(96));
  LinearLayout fab=row();
  fab.setPadding(dp(16),0,dp(20),0);
  fab.setMinimumHeight(dp(56));
  fab.setBackground(press(round(primary,16),16));
  fab.setElevation(dp(6));
  fab.addView(icon(Svg.PLUS,onPrimary,24));
  gap(fab,12);
  fab.addView(text("Nuevo sticker",15,onPrimary,1));
  fab.setOnClickListener(v->newSticker());
  FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-2,dp(56),Gravity.BOTTOM|Gravity.END);
  fp.setMargins(0,0,dp(16),dp(24));
  frame.addView(fab,fp);
 }
 void newSticker(){reset();pickVisual();}
 boolean isSoundPack(PackStore.Pack p){for(String n:p.files)if(store.sound(p.id,n).isFile())return true;return false;}
 String packMeta(PackStore.Pack p){
  int n=p.files.size();
  String kind=isSoundPack(p)?"con sonido":p.animated?"animado":"estático";
  return n+(n==1?" sticker · ":" stickers · ")+kind;
 }
 View packCard(PackStore.Pack p){
  LinearLayout c=col();
  c.setPadding(dp(10),dp(10),dp(10),dp(12));
  c.setBackground(press(round(surface,20),20));
  if(p.files.isEmpty()){
   TextView e=text("Todavía sin stickers",13,muted,0);
   e.setGravity(Gravity.CENTER);
   e.setBackground(dashed(outline,12));
   c.addView(e,lp(-1,dp(138)));
  }else{
   LinearLayout g=col();
   for(int y=0;y<2;y++){
    LinearLayout r=row();
    for(int x=0;x<2;x++){
     int i=y*2+x;
     FrameLayout cell=new FrameLayout(a);
     cell.setBackground(round(surface2,12));
     if(i<p.files.size()){ImageView iv=new ImageView(a);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);Bitmap b=thumb(store.asset(p.id,p.files.get(i)),160);if(b!=null)iv.setImageBitmap(b);cell.addView(iv,new FrameLayout.LayoutParams(-1,-1));cell.setPadding(dp(6),dp(6),dp(6),dp(6));}
     LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,dp(66),1);
     if(x==0)q.rightMargin=dp(3);else q.leftMargin=dp(3);
     r.addView(cell,q);
    }
    addGap(g,r,y==0?0:6);
   }
   add(c,g);
  }
  TextView n=text(p.name,15,ink,1);n.setMaxLines(1);n.setEllipsize(TextUtils.TruncateAt.END);n.setPadding(dp(4),dp(10),dp(4),0);c.addView(n);
  TextView m=text(packMeta(p),13,muted,0);m.setPadding(dp(4),dp(2),dp(4),0);c.addView(m);
  c.setOnClickListener(v->pack(p.id));
  return c;
 }
 Bitmap thumb(File f,int px){
  try{
   BitmapFactory.Options o=new BitmapFactory.Options();
   o.inSampleSize=Math.max(1,512/px);
   return BitmapFactory.decodeFile(f.getPath(),o);
  }catch(Exception e){return null;}
 }
 void renderStatus(LinearLayout box,JSONObject st,String err){
  box.removeAllViews();
  boolean linked=SoundConnect.linked(st);
  if(st==null&&err==null){
   LinearLayout r=row();r.setPadding(dp(16),0,dp(16),0);r.setMinimumHeight(dp(56));r.setBackground(round(surface,16));
   r.addView(text("Comprobando WhatsApp…",15,muted,0));
   add(box,r);
   return;
  }
  if(linked){
   LinearLayout r=row();
   r.setPadding(dp(16),dp(8),dp(12),dp(8));
   r.setMinimumHeight(dp(56));
   r.setBackground(press(round(surface,16),16));
   View dot=new View(a);dot.setBackground(round(st.optBoolean("connected")?primary:warn,5));
   r.addView(dot,lp(dp(10),dp(10)));
   gap(r,14);
   LinearLayout t=col();
   t.addView(text("WhatsApp vinculado",15,ink,1));
   t.addView(text(st.optBoolean("connected")?"Puedes enviar stickers con sonido":"Sesión guardada · sin conexión ahora",13,muted,0));
   r.addView(t,weight());
   r.addView(text("Gestionar",14,primary,1));
   r.setOnClickListener(v->connectSheet());
   add(box,r);
  }else{
   LinearLayout r=row();
   r.setGravity(Gravity.TOP);
   r.setPadding(dp(16),dp(14),dp(16),dp(14));
   r.setBackground(round(warnBg,16));
   r.addView(icon(Svg.LINK,warn,22));
   gap(r,14);
   LinearLayout t=col();
   t.addView(text("Vincula WhatsApp para enviar con sonido",15,warnInk,1));
   TextView s=text(err!=null?"No se pudo revisar la conexión: "+err:"Sin vincular puedes crear stickers y añadirlos como paquete, pero sin audio.",13,warnInk,0);
   s.setAlpha(.85f);s.setPadding(0,dp(4),0,dp(10));t.addView(s);
   TextView b=text("Vincular",14,dark?0xff2A2418:0xffFFFFFF,1);
   b.setPadding(dp(14),0,dp(14),0);b.setMinHeight(dp(36));b.setGravity(Gravity.CENTER);
   b.setBackground(press(round(warn,18),18));
   b.setOnClickListener(v->linkScreen(this::home));
   t.addView(b,lp(-2,dp(36)));
   r.addView(t,weight());
   add(box,r);
  }
 }
 void refreshStatus(LinearLayout box){
  final int gen=generation;
  worker.execute(()->{
   JSONObject st=null;String err=null;
   try{st=SoundConnect.status(a);}catch(Exception e){err=message(e);}
   final JSONObject s=st;final String er=err;
   ui.post(()->{
    if(closed||!page.equals("home")||gen!=generation)return;
    lastStatus=s;
    renderStatus(box,s,er);
   });
  });
 }

 // =====================================================================
 // Ajustes y redes
 // =====================================================================
 void settings(){
  stopPlayback();
  page="settings";
  screen("Ajustes",this::home);
  add(body,pad(switchRow("Tema oscuro",null,dark,on->{dark=on;prefs().edit().putBoolean("dark",dark).apply();settings();})));
  add(body,pad(switchRow("Girar con el teléfono","Si está apagado, la app queda vertical",prefs().getBoolean("auto_rotation",false),on->{prefs().edit().putBoolean("auto_rotation",on).apply();((MainActivity)a).applyOrientation();})));
  add(body,listRow(Svg.LINK,false,"WhatsApp",SoundConnect.linked(lastStatus)?"Vinculado":"Sin vincular",Svg.CHEVRON,ink,v->connectSheet()));
  View div=new View(a);div.setBackgroundColor(surface2);
  LinearLayout.LayoutParams dl=lp(-1,dp(1));dl.setMargins(dp(20),dp(8),dp(20),dp(8));body.addView(div,dl);
  LinearLayout about=row();about.setPadding(dp(20),dp(12),dp(20),dp(8));
  ImageView logo=new ImageView(a);logo.setImageDrawable(new Svg.Logo(false));about.addView(logo,lp(dp(56),dp(56)));
  gap(about,16);
  LinearLayout at=col();at.addView(text("GenStickerX",18,ink,0));at.addView(text("Versión "+VERSION+" · Hecho por GenOsDev",13,muted,0));
  about.addView(at,weight());
  add(body,about);
  add(body,section("Sígueme"));
  social(Svg.S_WHATSAPP,"Canal de WhatsApp","GnDev Proyects","https://whatsapp.com/channel/0029VbBeswKHFxP9TDTHyw0R");
  social(Svg.S_YOUTUBE,"YouTube","@geniousmods","https://youtube.com/@geniousmods");
  social(Svg.S_TIKTOK,"TikTok","@gn_dev_logic","https://www.tiktok.com/@gn_dev_logic");
  social(Svg.S_TELEGRAM,"Telegram","t.me/chanelthegenioushack","https://t.me/chanelthegenioushack");
  social(Svg.S_GITHUB,"GitHub","GensOsOfc","https://github.com/GensOsOfc");
 }
 View pad(View v){v.setPadding(dp(20),0,dp(20),0);return v;}
 View inset(View v){LinearLayout l=col();l.setPadding(dp(16),dp(8),dp(16),0);add(l,v);return l;}
 void social(String iconD,String name,String handle,String url){
  add(body,listRow(iconD,true,name,handle,Svg.EXTERNAL,ink,v->openUrl(url)));
 }
 void openUrl(String url){
  try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("No hay una app para abrir el enlace");}
 }

 // =====================================================================
 // WhatsApp: vincular con código y estado
 // =====================================================================
 void linkScreen(Runnable back){
  stopPlayback();
  page="link";
  linkBack=back;
  screen("Vincular WhatsApp",back);
  LinearLayout c=padded(16,4);
  add(c,note(Svg.WARN,"Usa un número de prueba. Esta conexión no es oficial y WhatsApp puede bloquear la cuenta.",warn,warnBg));
  final EditText phone=field("57 300 123 4567",prefs().getString("pair_phone",""),InputType.TYPE_CLASS_PHONE);
  addGap(c,labeled("Tu número, con indicativo de país",phone),16);
  final LinearLayout codeBox=col();
  addGap(c,codeBox,16);
  final Runnable[] gen=new Runnable[1];
  gen[0]=()->{
   String n=phone.getText().toString().replaceAll("[^0-9]","");
   if(!n.matches("[1-9][0-9]{6,14}")){toast("Escribe el número completo, con indicativo (por ejemplo 57…)");return;}
   prefs().edit().putString("pair_phone",n).apply();
   WaPairingService.start(a,null);
   final JSONObject[] res=new JSONObject[1];
   run("Generando código",()->{try{res[0]=SoundConnect.pair(a,n);}catch(Exception e){ui.post(()->WaPairingService.stop(a));throw e;}},()->{
    if(res[0].optBoolean("alreadyLoggedIn")){toast("Esta cuenta ya está vinculada");connectSheet();return;}
    showCode(codeBox,res[0].optString("code"),gen[0]);
   });
  };
  add(codeBox,btn("Generar código",PRIMARY,null,v->gen[0].run()));
  LinearLayout steps=col();
  String[] s={"En WhatsApp, abre Dispositivos vinculados.","Toca Vincular dispositivo › Vincular con número de teléfono.","Pega el código y vuelve aquí."};
  for(int i=0;i<s.length;i++){
   LinearLayout r=row();r.setGravity(Gravity.TOP);r.setPadding(0,dp(6),0,dp(6));
   TextView num=text(String.valueOf(i+1),13,onContainer,1);num.setGravity(Gravity.CENTER);num.setBackground(round(container,12));
   r.addView(num,lp(dp(24),dp(24)));gap(r,12);
   r.addView(text(s[i],14,ink2,0),weight());
   add(steps,r);
  }
  addGap(c,steps,20);
  add(body,c);
  showBottom();
  add(bottom,btn("Ya lo vinculé",PRIMARY,null,v->verifyLink()));
 }
 void showCode(LinearLayout box,String code,Runnable again){
  box.removeAllViews();
  LinearLayout k=col();
  k.setGravity(Gravity.CENTER_HORIZONTAL);
  k.setPadding(dp(20),dp(20),dp(20),dp(16));
  k.setBackground(round(surface,20));
  k.addView(text("Tu código de vinculación",13,muted,0));
  TextView t=text(code,32,ink,1);
  t.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
  t.setLetterSpacing(.1f);
  t.setTextIsSelectable(true);
  t.setPadding(0,dp(10),0,dp(14));
  k.addView(t);
  LinearLayout r=row();
  LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(5);
  LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(5);
  r.addView(btn("Copiar código",TONAL,Svg.COPY,v->{
   android.content.ClipboardManager cm=(android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE);
   if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("Código de WhatsApp",code));toast("Código copiado");}
  }),p1);
  r.addView(btn("Abrir WhatsApp",OUTLINE,null,v->openWhatsApp()),p2);
  add(k,r);
  addGap(k,btn("Generar otro código",TEXT,null,v->again.run()),8);
  add(box,k);
 }
 void verifyLink(){
  final JSONObject[] st=new JSONObject[1];
  run("Comprobando vinculación",()->st[0]=SoundConnect.refresh(a),()->{
   lastStatus=st[0];
   if(SoundConnect.linked(st[0])){
    WaPairingService.stop(a);
    toast("WhatsApp vinculado");
    if(linkBack!=null)linkBack.run();else home();
   }else{
    LinearLayout c=col();
    c.setPadding(dp(24),0,dp(24),0);
    c.addView(text("Todavía no aparece vinculado",22,ink,0));
    TextView m=text("Pega el código en WhatsApp y vuelve a intentarlo. Cada código dura unos minutos: si venció, genera otro.",14,muted,0);m.setPadding(0,dp(8),0,dp(20));c.addView(m);
    final Dialog[] d=new Dialog[1];
    add(c,btn("Entendido",PRIMARY,null,v->d[0].dismiss()));
    d[0]=sheet(c);
   }
  });
 }
 void connectSheet(){
  final JSONObject[] st=new JSONObject[1];
  run("Comprobando conexión",()->st[0]=SoundConnect.refresh(a),()->{
   lastStatus=st[0];
   boolean linked=SoundConnect.linked(st[0]),socket=st[0].optBoolean("connected");
   if(linked&&socket)WaPairingService.stop(a);
   LinearLayout c=col();
   LinearLayout h=col();h.setPadding(dp(24),0,dp(24),dp(8));
   h.addView(text("WhatsApp",22,ink,0));
   String phone=st[0].optString("phone");
   h.addView(text(linked?(phone.isEmpty()?"Cuenta vinculada":"Cuenta +"+phone):"Sin cuenta vinculada",14,muted,0));
   add(c,h);
   add(c,statusLine("Sesión",linked?"Guardada":"No vinculada",linked?primary:warn));
   add(c,statusLine("Conexión",socket?"Activa":"Sin conexión",socket?primary:warn));
   if(linked)add(c,statusLine("Contactos","Sin sincronizar del todo",warn));
   String err=st[0].optString("lastError");
   TextView n=text(err.isEmpty()?"Conexión no oficial. Mejor úsala con una cuenta de prueba.":"Detalle: "+err,13,muted,0);
   n.setPadding(dp(24),dp(4),dp(24),dp(16));add(c,n);
   LinearLayout b=col();b.setPadding(dp(24),0,dp(24),0);
   final Dialog[] d=new Dialog[1];
   add(b,btn("Actualizar conexión",PRIMARY,null,v->{d[0].dismiss();connectSheet();}));
   addGap(b,btn(linked?"Vincular otra cuenta":"Vincular",OUTLINE,null,v->{d[0].dismiss();linkScreen(page.equals("settings")?(Runnable)this::settings:this::home);}),10);
   if(linked)addGap(b,btn("Desvincular",DANGER,null,v->{d[0].dismiss();confirm("¿Desvincular?","Se cerrará la sesión de este dispositivo vinculado.","Desvincular",true,()->run("Desvinculando",()->SoundConnect.logout(a),()->{lastStatus=null;WaPairingService.stop(a);prefs().edit().remove("sound_targets").apply();toast("Sesión cerrada. Revisa también Dispositivos vinculados en WhatsApp.");home();}));}),6);
   add(c,b);
   d[0]=sheet(c);
  });
 }
 View statusLine(String l,String v,int color){
  LinearLayout r=row();r.setPadding(dp(24),0,dp(24),0);r.setMinimumHeight(dp(52));
  View dot=new View(a);dot.setBackground(round(color,5));r.addView(dot,lp(dp(10),dp(10)));gap(r,16);
  r.addView(text(l,16,ink,0),weight());
  r.addView(text(v,14,color,0));
  return r;
 }

 // =====================================================================
 // Editor
 // =====================================================================
 void reset(){
  stopPlayback();
  generation++;
  visual=null;audio=null;current=null;
  moving=false;original=true;
  videoDuration=audioDuration=3000;
  vStart=aStart=0;vEnd=aEnd=3000;
  volume=1;
  edit=new MediaEngine.Edit();
  undoStack.clear();
  tool="Ajuste";
  frameBytes=0;
  if(base!=null){base.recycle();base=null;}
  if(shown!=null&&!shown.isRecycled())shown.recycle();
  shown=null;
 }
 void pickVisual(){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("*/*");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
  a.startActivityForResult(i,81);
 }
 void pickAudio(){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("audio/*");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  a.startActivityForResult(i,82);
 }
 void result(int request,int code,Intent d){
  if(request==94){
   if(code==Activity.RESULT_OK&&d!=null&&d.getData()!=null&&pendingSender!=null){
    try(android.database.Cursor c=a.getContentResolver().query(d.getData(),new String[]{android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},null,null,null)){
     if(c!=null&&c.moveToFirst())confirmNumber(pendingSender,c.getString(0),c.getString(1));
     else toast("No se pudo leer el contacto");
    }catch(Exception e){error(e);}
   }
   return;
  }
  if(request==90){
   if(code==Activity.RESULT_OK)toast("Paquete añadido a WhatsApp");
   else if(d!=null&&d.hasExtra("validation_error"))toast(d.getStringExtra("validation_error"));
   return;
  }
  if(code!=Activity.RESULT_OK||d==null||d.getData()==null)return;
  Uri u=d.getData();
  try{a.getContentResolver().takePersistableUriPermission(u,d.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
  if(request==81){
   visual=u;
   String type=a.getContentResolver().getType(u);
   moving=type!=null&&type.startsWith("video/");
   if(type==null){
    try{MediaMetadataRetriever r=new MediaMetadataRetriever();r.setDataSource(a,u);moving="yes".equals(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO));r.release();}catch(Exception ignored){}
   }
   if(moving){
    try{videoDuration=MediaEngine.duration(a,u);}catch(Exception e){error(e);return;}
    vStart=0;vEnd=Math.min(videoDuration,5000);
   }else{videoDuration=3000;vStart=0;vEnd=3000;}
   boolean videoSound=moving&&hasAudio(u);
   if(!original&&audio==null&&videoSound)original=true;
   if(original){
    audioDuration=videoDuration;aStart=vStart;aEnd=vEnd;
    if(!videoSound)original=false;
   }
   if(moving&&videoDuration>5000)toast("Se tomaron los primeros 5 s. En Ajuste › Recortar puedes elegir otra parte (hasta 10 s).");
   frameBytes=0;
   editScreen();
   refreshFrame();
  }else if(request==82){
   audio=u;original=false;
   try{audioDuration=MediaEngine.duration(a,u);aStart=0;aEnd=Math.min(audioDuration,10000);}catch(Exception e){audio=null;error(e);}
   tool="Audio";
   editScreen();
  }
 }
 int outDur(){
  int raw=vEnd-vStart;
  if(!moving)return raw;
  return Math.max(100,Math.min(10000,Math.round(raw/edit.speed)));
 }
 void snap(){
  undoStack.push(edit.copy());
  while(undoStack.size()>40)undoStack.removeLast();
  refreshUndo();
 }
 void refreshUndo(){if(undoBtn!=null)undoBtn.setAlpha(undoStack.isEmpty()?.35f:1f);}
 void undo(){
  if(undoStack.isEmpty())return;
  edit=undoStack.pop();
  textSnapped=false;
  refreshUndo();
  draw();
  buildTool();
  updateInfo();
 }
 void editScreen(){
  stopPlayback();
  page="editor";
  palette();
  window();
  frame=new FrameLayout(a);
  frame.setBackgroundColor(bg);
  frame.setFitsSystemWindows(true);
  root=col();
  LinearLayout h=row();
  h.setPadding(dp(4),0,dp(12),0);
  h.addView(iconBtn(Svg.BACK,ink,"Volver",v->back()));
  TextView title=text("Nuevo sticker",20,ink,0);title.setPadding(dp(4),0,0,0);
  h.addView(title,weight());
  undoBtn=iconBtn(Svg.UNDO,ink2,"Deshacer",v->undo());
  h.addView(undoBtn);
  refreshUndo();
  LinearLayout save=btn("Guardar",PRIMARY,null,v->exportSheet());
  save.setMinimumHeight(dp(40));
  h.addView(save,lp(-2,dp(40)));
  root.addView(h,lp(-1,dp(64)));

  int w=a.getResources().getDisplayMetrics().widthPixels,hh=a.getResources().getDisplayMetrics().heightPixels;
  int size=Math.min(w-dp(32),(int)(hh*.40f));
  FrameLayout pv=new FrameLayout(a);
  pv.setBackground(round(surface,20));
  pv.setClipToOutline(true);
  canvas=new ImageView(a);
  canvas.setScaleType(ImageView.ScaleType.FIT_CENTER);
  canvas.setBackground(new Checker());
  pv.addView(canvas,new FrameLayout.LayoutParams(size,size,Gravity.CENTER));
  FrameLayout play=new FrameLayout(a);
  play.setBackground(press(round(0xd9111311,20),20));
  playIcon=icon(Svg.PLAY,0xffECEFE9,16);
  play.addView(playIcon,new FrameLayout.LayoutParams(dp(16),dp(16),Gravity.CENTER));
  play.setContentDescription("Reproducir con sonido");
  play.setOnClickListener(v->{if(playing)stopPlayback();else preview();});
  FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(dp(40),dp(40),Gravity.BOTTOM|Gravity.START);
  pp.setMargins(dp(12),0,0,dp(12));
  pv.addView(play,pp);
  LinearLayout.LayoutParams pvl=lp(-1,size);pvl.setMargins(dp(16),dp(4),dp(16),0);
  root.addView(pv,pvl);
  attachGestures();

  LinearLayout info=row();
  info.setPadding(dp(20),dp(10),dp(20),0);
  infoLeft=text("",13,muted,0);
  infoRight=text("",13,primary,1);
  info.addView(infoLeft,weight());
  info.addView(infoRight);
  root.addView(info,lp(-1,-2));

  ScrollView sc=new ScrollView(a);
  toolPanel=col();
  toolPanel.setPadding(dp(16),dp(14),dp(16),dp(16));
  sc.addView(toolPanel);
  root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  toolBar=row();
  toolBar.setBackgroundColor(surface);
  root.addView(toolBar,lp(-1,dp(80)));
  frame.addView(root,new FrameLayout.LayoutParams(-1,-1));
  a.setContentView(frame);
  buildToolbar();
  buildTool();
  updateInfo();
  draw();
 }
 void attachGestures(){
  canvas.setOnTouchListener(new View.OnTouchListener(){
   float x,y;boolean scaling;MediaEngine.Edit before;
   ScaleGestureDetector detector=new ScaleGestureDetector(a,new ScaleGestureDetector.SimpleOnScaleGestureListener(){
    public boolean onScale(ScaleGestureDetector d){edit.zoom=Math.max(.25f,Math.min(4,edit.zoom*d.getScaleFactor()));draw();return true;}
   });
   public boolean onTouch(View v,MotionEvent e){
    detector.onTouchEvent(e);
    int act=e.getActionMasked();
    if(act==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();scaling=false;before=edit.copy();}
    if(e.getPointerCount()>1){scaling=true;return true;}
    if(act==MotionEvent.ACTION_MOVE&&!scaling){
     edit.x+=(e.getX()-x)*512/Math.max(1,canvas.getWidth());
     edit.y+=(e.getY()-y)*512/Math.max(1,canvas.getHeight());
     x=e.getX();y=e.getY();
     draw();
    }else if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_CANCEL){
     if(before!=null&&!before.same(edit)){undoStack.push(before);refreshUndo();if(tool.equals("Ajuste"))buildTool();}
     before=null;
     if(act==MotionEvent.ACTION_UP)v.performClick();
    }
    return true;
   }
  });
 }
 static final String[] TOOLS={"Ajuste","Texto","Fondo","Velocidad","Audio","Archivo"};
 static final String[] TOOL_ICONS={Svg.T_AJUSTE,Svg.T_TEXTO,Svg.T_FONDO,Svg.T_VELOCIDAD,Svg.T_AUDIO,Svg.T_ARCHIVO};
 void buildToolbar(){
  toolBar.removeAllViews();
  for(int i=0;i<TOOLS.length;i++){
   final String name=TOOLS[i];
   boolean on=name.equals(tool);
   int fg=on?onContainer:muted;
   LinearLayout c=col();
   c.setGravity(Gravity.CENTER);
   FrameLayout pill=new FrameLayout(a);
   pill.setBackground(round(on?container:Color.TRANSPARENT,15));
   pill.addView(icon(TOOL_ICONS[i],fg,22),new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));
   c.addView(pill,lp(dp(52),dp(30)));
   TextView t=text(name,11,fg,1);t.setPadding(0,dp(4),0,0);t.setMaxLines(1);
   c.addView(t);
   c.setBackground(press(null,0));
   c.setContentDescription(name);
   c.setOnClickListener(v->{
    if(name.equals("Archivo")){pickVisual();return;}
    tool=name;textSnapped=false;buildToolbar();buildTool();
   });
   toolBar.addView(c,new LinearLayout.LayoutParams(0,-1,1));
  }
 }
 void updateInfo(){
  if(infoLeft==null)return;
  if(visual==null){infoLeft.setText("Elige una foto o un video");infoRight.setText("");return;}
  if(moving){
   String s="Duración "+sec(vStart)+" – "+sec(vEnd);
   if(edit.speed!=1f)s+=" · "+speedLabel(edit.speed)+" = "+sec(outDur());
   infoLeft.setText(s);
   if(frameBytes>0){
    int kb=AnimatedWebp.estimateKb(frameBytes,outDur());
    infoRight.setText("≈ "+kb+" KB");
    infoRight.setTextColor(kb<=500?primary:warn);
   }else infoRight.setText("");
  }else{
   infoLeft.setText("Imagen fija · WebP 512 × 512");
   infoRight.setText("");
  }
 }
 void buildTool(){
  if(toolPanel==null)return;
  toolPanel.removeAllViews();
  videoBar=null;audioBar=null;
  switch(tool){
   case "Texto":toolText();break;
   case "Fondo":toolBackground();break;
   case "Velocidad":toolSpeed();break;
   case "Audio":toolAudio();break;
   default:toolFrame();
  }
 }
 void toolFrame(){
  LinearLayout r=row();
  r.addView(segmented(new String[]{"Encajar","Rellenar"},edit.fill?1:0,i->{if(edit.fill!=(i==1)){snap();edit.fill=i==1;draw();buildTool();}}),weight());
  gap(r,10);
  r.addView(outlineIcon(Svg.ROTATE,"Rotar 90 grados",v->{snap();edit.angle=(edit.angle+90)%360;draw();}));
  gap(r,8);
  r.addView(outlineIcon(Svg.MIRROR,"Espejo",v->{snap();edit.mirror=!edit.mirror;draw();}));
  add(toolPanel,r);
  addGap(toolPanel,slider("Zoom",375,Math.round((edit.zoom-.25f)*100),p->(p+25)+" %",p->{edit.zoom=.25f+p/100f;draw();},this::snap,null),12);
  addGap(toolPanel,trimSection(false),14);
 }
 /** Recorte con barra (video o audio): miniaturas u onda, agarraderas y tiempos. */
 LinearLayout trimSection(boolean sound){
  LinearLayout c=col();
  LinearLayout head=row();
  String title=sound?(original?"Audio del video":"Parte del audio"):moving?"Recorte del video":"Duración (para MP4)";
  head.addView(text(title,15,ink,0),weight());
  head.addView(btn("Ajuste exacto",TEXT,null,v->trim(sound)));
  add(c,head);
  final TrimBar bar=new TrimBar(a);
  bar.accent=primary;bar.onAccent=onPrimary;bar.track=surface2;bar.wave=dark?0xff5A615A:0xffB4BDB1;bar.scrim=dark?0xa0000000:0x80FFFFFF;
  final int total=sound?audioDuration:moving?videoDuration:10000;
  if(sound)bar.set(total,aStart,aEnd);
  else if(moving)bar.set(total,vStart,vEnd);
  else{bar.lockStart=true;bar.set(total,0,vEnd);}
  addGap(c,bar,6);
  LinearLayout times=row();
  final TextView from=text(sec(bar.start),12,muted,0),len=text(sec(bar.end-bar.start),13,ink,1),to=text(sec(bar.end),12,muted,0);
  len.setGravity(Gravity.CENTER);to.setGravity(Gravity.END);
  times.addView(from,weight());times.addView(len,weight());times.addView(to,weight());
  times.setPadding(dp(4),dp(2),dp(4),0);
  add(c,times);
  if(sound){
   audioBar=bar;
   Uri u=audioUri();
   if(u!=null&&u.equals(peaksFor))bar.peaks=peaks;else loadPeaks(u,total);
  }else{
   videoBar=bar;
   if(moving){if(visual!=null&&visual.equals(thumbsFor))bar.thumbs=thumbs;else loadThumbs(visual,total);}
  }
  bar.listener=(st,en,done)->{
   from.setText(sec(st));to.setText(sec(en));len.setText(sec(en-st));
   if(sound){aStart=st;aEnd=en;}
   else{
    vStart=st;vEnd=en;
    if(original&&moving){aStart=st;aEnd=en;}
    updateInfo();
    if(done&&moving)refreshFrame();
   }
  };
  return c;
 }
 void loadThumbs(final Uri u,final int total){
  if(u==null)return;
  final int gen=generation;
  new Thread(()->{
   Bitmap[] out=new Bitmap[10];
   MediaMetadataRetriever r=new MediaMetadataRetriever();
   try{
    r.setDataSource(a,u);
    for(int i=0;i<out.length;i++){
     long t=(long)((i+.5)*total/out.length)*1000L;
     Bitmap b=Build.VERSION.SDK_INT>=27?r.getScaledFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,160,160):r.getFrameAtTime(t,MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
     if(b!=null&&Build.VERSION.SDK_INT<27){Bitmap s=Bitmap.createScaledBitmap(b,Math.max(1,b.getWidth()*160/Math.max(b.getWidth(),b.getHeight())),Math.max(1,b.getHeight()*160/Math.max(b.getWidth(),b.getHeight())),true);if(s!=b)b.recycle();b=s;}
     out[i]=b;
    }
   }catch(Exception ignored){}
   finally{try{r.release();}catch(Exception ignored){}}
   ui.post(()->{
    if(closed||!u.equals(visual))return;
    thumbs=out;thumbsFor=u;
    if(videoBar!=null){videoBar.thumbs=out;videoBar.invalidate();}
   });
  }).start();
 }
 void loadPeaks(final Uri u,final int total){
  if(u==null)return;
  new Thread(()->{
   float[] pk=null;
   try{pk=MediaEngine.peaks(a,u,90,total);}catch(Exception ignored){}
   final float[] res=pk;
   ui.post(()->{
    if(closed||res==null||!u.equals(audioUri()))return;
    peaks=res;peaksFor=u;
    if(audioBar!=null){audioBar.peaks=res;audioBar.invalidate();}
   });
  }).start();
 }
 View outlineIcon(String d,String desc,View.OnClickListener c){
  ImageView v=icon(d,ink,44);
  v.setPadding(dp(11),dp(11),dp(11),dp(11));
  v.setBackground(press(outlined(Color.TRANSPARENT,outline,22),22));
  v.setContentDescription(desc);
  v.setOnClickListener(c);
  return v;
 }
 static final int[] TEXT_COLORS={Color.WHITE,0xff111311,0xff9ED67F,0xffFFD54F,0xffFF6B6B,0xff64B5F6};
 static final String[] TEXT_COLOR_NAMES={"Blanco","Negro","Verde","Amarillo","Rojo","Azul"};
 void toolText(){
  EditText caption=field("Escribe el texto del sticker",edit.caption,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
  caption.setFilters(new InputFilter[]{new InputFilter.LengthFilter(50)});
  caption.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int st,int c,int f){}
   public void onTextChanged(CharSequence s,int st,int b,int c){
    if(s.toString().equals(edit.caption))return;
    if(!textSnapped){snap();textSnapped=true;}
    edit.caption=s.toString();draw();
   }
   public void afterTextChanged(Editable e){}
  });
  add(toolPanel,labeled("Texto",caption));
  addGap(toolPanel,label("Color"),14);
  LinearLayout cs=row();
  for(int i=0;i<TEXT_COLORS.length;i++){
   final int color=TEXT_COLORS[i];
   cs.addView(swatch(color,edit.textColor==color,TEXT_COLOR_NAMES[i],v->{if(edit.textColor!=color){snap();edit.textColor=color;draw();buildTool();}}));
   gap(cs,12);
  }
  add(toolPanel,cs);
  addGap(toolPanel,slider("Tamaño",74,edit.textSize==0?0:edit.textSize-16,p->p==0?"Auto":String.valueOf(p+16),p->{edit.textSize=p==0?0:p+16;draw();},this::snap,null),12);
  LinearLayout r=row();
  r.addView(segmented(new String[]{"Arriba","Centro","Abajo"},edit.textPos,i->{if(edit.textPos!=i){snap();edit.textPos=i;draw();buildTool();}}),weight());
  gap(r,10);
  r.addView(chip("Borde",edit.textBorder,v->{snap();edit.textBorder=!edit.textBorder;draw();buildTool();}));
  addGap(toolPanel,r,12);
 }
 View swatch(int color,boolean on,String desc,View.OnClickListener c){
  FrameLayout f=new FrameLayout(a);
  View s=new View(a);
  if(color==Color.TRANSPARENT){s.setBackground(new Checker());s.setClipToOutline(true);s.setOutlineProvider(new ViewOutlineProvider(){public void getOutline(View v,Outline o){o.setOval(0,0,v.getWidth(),v.getHeight());}});}
  else{GradientDrawable g=new GradientDrawable();g.setShape(GradientDrawable.OVAL);g.setColor(color);if(color==0xff111311||color==Color.BLACK||color==Color.WHITE)g.setStroke(dp(1),dark?0xff5A615A:0xffC9D1C6);s.setBackground(g);}
  f.addView(s,new FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));
  if(on){GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setStroke(dp(2),primary);f.setForeground(ring);}
  f.setContentDescription(desc);
  f.setOnClickListener(c);
  f.setLayoutParams(lp(dp(44),dp(44)));
  return f;
 }
 static final int[] BG_COLORS={Color.TRANSPARENT,Color.WHITE,Color.BLACK,0xff6db75f,0xff5278c5};
 static final String[] BG_NAMES={"Transparente","Blanco","Negro","Verde","Azul"};
 static final int[] BG_MORE={0xffFFD54F,0xffF48FB1,0xff9575CD,0xffFFB74D,0xff9E9E9E,0xff26A69A};
 static final String[] BG_MORE_NAMES={"Amarillo","Rosado","Morado","Naranja","Gris","Turquesa"};
 void toolBackground(){
  add(toolPanel,label("Color de fondo"));
  LinearLayout cs=row();
  boolean custom=true;
  for(int i=0;i<BG_COLORS.length;i++){
   final int color=BG_COLORS[i];
   if(edit.bg==color)custom=false;
   cs.addView(swatch(color,edit.bg==color,BG_NAMES[i],v->{if(edit.bg!=color){snap();edit.bg=color;draw();buildTool();}}));
   gap(cs,10);
  }
  FrameLayout more=new FrameLayout(a);
  more.setBackground(press(dashed(dark?0xff5A615A:0xff8A9388,18),18));
  more.addView(icon(Svg.PLUS,custom?primary:ink2,18),new FrameLayout.LayoutParams(dp(18),dp(18),Gravity.CENTER));
  more.setContentDescription("Más colores");
  more.setOnClickListener(v->listSheet("Más colores",BG_MORE_NAMES,null,i->{snap();edit.bg=BG_MORE[i];draw();buildTool();}));
  cs.addView(more,lp(dp(36),dp(36)));
  add(toolPanel,cs);
  TextView n=text("El fondo transparente es el que mejor se ve en WhatsApp.",13,muted,0);
  n.setPadding(0,dp(14),0,0);
  add(toolPanel,n);
 }
 static final float[] SPEEDS={.5f,.75f,1f,1.5f,2f};
 void toolSpeed(){
  int sel=2;for(int i=0;i<SPEEDS.length;i++)if(SPEEDS[i]==edit.speed)sel=i;
  add(toolPanel,label("Velocidad"));
  add(toolPanel,segmented(new String[]{"0,5×","0,75×","1×","1,5×","2×"},sel,i->{if(edit.speed!=SPEEDS[i]){snap();edit.speed=SPEEDS[i];buildTool();updateInfo();}}));
  LinearLayout box=col();
  box.setPadding(dp(16),dp(14),dp(16),dp(14));
  box.setBackground(round(surface,16));
  if(moving){
   box.addView(kv("Duración",sec(vEnd-vStart)+" → "+sec(outDur()),ink));
   if(frameBytes>0){
    int kb=AnimatedWebp.estimateKb(frameBytes,outDur());
    boolean ok=kb<=500;
    addGap(box,kv("Peso estimado","≈ "+kb+" KB",ok?primary:warn),8);
    TextView t=text(ok?"Cabe en WhatsApp sin bajar la calidad":"Pasa de 500 KB: se bajará un poco la calidad para que quepa",13,ok?primary:warn,0);
    t.setPadding(0,dp(8),0,0);box.addView(t);
   }
   if((vEnd-vStart)/edit.speed>10000){TextView t=text("A esta velocidad se usan solo los primeros "+sec(Math.round(10000*edit.speed))+" (máximo 10 s).",13,warn,0);t.setPadding(0,dp(8),0,0);box.addView(t);}
  }else{
   box.addView(text("En una imagen fija la velocidad solo cambia el audio.",13,muted,0));
  }
  addGap(toolPanel,box,14);
  addGap(toolPanel,switchRow("El audio va al mismo ritmo","Si lo apagas, el audio queda a velocidad normal",edit.audioFollows,on->{if(edit.audioFollows!=on){snap();edit.audioFollows=on;}}),8);
 }
 View kv(String k,String v,int color){LinearLayout r=row();r.addView(text(k,14,muted,0),weight());r.addView(text(v,14,color,1));return r;}
 void toolAudio(){
  boolean videoSound=original&&moving&&visual!=null;
  HorizontalScrollView hs=new HorizontalScrollView(a);hs.setHorizontalScrollBarEnabled(false);
  LinearLayout chips=row();
  chips.addView(chip("Del video",videoSound,v->{
   if(!moving||visual==null||!hasAudio(visual)){toast("El video no tiene pista de audio");return;}
   original=true;audio=null;audioDuration=videoDuration;aStart=vStart;aEnd=vEnd;buildTool();
  }));gap(chips,8);
  chips.addView(chip("Archivo",!original&&audio!=null&&(recording==null||!audio.equals(Uri.fromFile(recording))),v->pickAudio()));gap(chips,8);
  chips.addView(chip("Grabar voz",!original&&audio!=null&&recording!=null&&audio.equals(Uri.fromFile(recording)),v->record()));gap(chips,8);
  chips.addView(chip("Sin sonido",audioUri()==null,v->{original=false;audio=null;buildTool();}));
  hs.addView(chips);
  add(toolPanel,hs);
  if(audioUri()!=null){
   addGap(toolPanel,trimSection(true),14);
   addGap(toolPanel,slider("Volumen",200,Math.round(volume*100),p->p+" %",p->volume=p/100f,null,null),6);
   LinearLayout vh=row();
   vh.addView(text("Voz · "+voiceName(edit.pitch)+(edit.pitch==0?"":", tono "+(edit.pitch>0?"+":"")+edit.pitch),13,muted,0),weight());
   LinearLayout test=btn("Probar voz",TONAL,Svg.PLAY,v->preview());
   test.setMinimumHeight(dp(36));
   vh.addView(test,lp(-2,dp(36)));
   addGap(toolPanel,vh,14);
   HorizontalScrollView vs=new HorizontalScrollView(a);vs.setHorizontalScrollBarEnabled(false);
   LinearLayout voices=row();
   for(int i=0;i<AudioFx.VOICES.length;i++){
    final int semis=AudioFx.VOICE_SEMITONES[i];
    voices.addView(chip(AudioFx.VOICES[i],edit.pitch==semis,v->{if(edit.pitch!=semis){snap();edit.pitch=semis;buildTool();}}));
    gap(voices,8);
   }
   vs.addView(voices);
   addGap(toolPanel,vs,8);
   addGap(toolPanel,slider("Tono",16,edit.pitch+8,p->(p-8>0?"+":"")+(p-8),p->edit.pitch=p-8,this::snap,this::buildTool),6);
  }else{
   TextView n=text("Sin sonido, el sticker se puede añadir a WhatsApp como paquete normal.",13,muted,0);
   n.setPadding(0,dp(14),0,0);
   add(toolPanel,n);
  }
 }
 String voiceName(int semis){for(int i=0;i<AudioFx.VOICE_SEMITONES.length;i++)if(AudioFx.VOICE_SEMITONES[i]==semis)return AudioFx.VOICES[i];return semis>0?"Aguda":"Grave";}

 class Checker extends Drawable{
  Paint p=new Paint();
  public void draw(Canvas c){
   Rect b=getBounds();
   int n=dp(10);
   for(int y=0;y<b.height();y+=n)for(int x=0;x<b.width();x+=n){
    p.setColor(((x/n+y/n)&1)==0?0xffC6CCC5:0xffDDE2DC);
    c.drawRect(b.left+x,b.top+y,Math.min(b.left+x+n,b.right),Math.min(b.top+y+n,b.bottom),p);
   }
  }
  public void setAlpha(int a){}
  public void setColorFilter(ColorFilter f){}
  public int getOpacity(){return PixelFormat.OPAQUE;}
 }
 void draw(){
  if(canvas==null||!page.equals("editor"))return;
  Bitmap next=MediaEngine.render(base,edit);
  canvas.setImageBitmap(next);
  Bitmap old=shown;
  shown=next;
  if(old!=null&&old!=next&&!previewFrames.contains(old))old.recycle();
 }
 void refreshFrame(){
  final int gen=++generation;
  final Uri u=visual;
  final boolean vid=moving;
  final int time=vStart;
  final MediaEngine.Edit snapEdit=edit.copy();
  if(u==null)return;
  worker.execute(()->{
   try{
    Bitmap b;
    if(vid){
     MediaMetadataRetriever r=new MediaMetadataRetriever();
     try{r.setDataSource(a,u);b=Build.VERSION.SDK_INT>=27?r.getScaledFrameAtTime(time*1000L,MediaMetadataRetriever.OPTION_CLOSEST,768,768):r.getFrameAtTime(time*1000L,MediaMetadataRetriever.OPTION_CLOSEST);}
     finally{r.release();}
    }else b=MediaEngine.image(a,u);
    if(b==null)throw new IOException("No se pudo cargar el archivo");
    int bytes=0;
    if(vid){Bitmap rr=MediaEngine.render(b,snapEdit);try{bytes=AnimatedWebp.frame(rr,75).length;}finally{rr.recycle();}}
    final int fb=bytes;
    ui.post(()->{
     if(gen!=generation||closed){b.recycle();return;}
     if(base!=null)base.recycle();
     base=b;
     frameBytes=fb;
     draw();
     updateInfo();
     if(tool.equals("Velocidad"))buildTool();
    });
   }catch(Exception e){ui.post(()->error(e));}
  });
 }
 boolean hasAudio(Uri u){
  MediaExtractor e=new MediaExtractor();
  try{e.setDataSource(a,u,null);for(int i=0;i<e.getTrackCount();i++)if(e.getTrackFormat(i).getString(MediaFormat.KEY_MIME).startsWith("audio/"))return true;}
  catch(Exception ignored){}
  finally{e.release();}
  return false;
 }
 Uri audioUri(){return original?(moving?visual:null):audio;}
 /** Audio recortado con volumen, velocidad y tono, limitado a maxMs. */
 MediaEngine.PCM soundPcm(Uri au,int as,int adIn,float vol,MediaEngine.Edit e,int maxMs)throws Exception{
  MediaEngine.PCM p=MediaEngine.decodeAudio(a,au,as,adIn,vol);
  p=AudioFx.apply(p,e.audioFollows?e.speed:1f,e.pitch);
  long max=(long)maxMs*p.rate/1000*2*p.channels;
  if(p.data.length>max)p=new MediaEngine.PCM(Arrays.copyOf(p.data,(int)max),p.rate,p.channels);
  return p;
 }
 void trim(boolean sound){
  if(sound&&audioUri()==null){toast("Primero agrega una pista de audio");return;}
  final int total=sound?audioDuration:moving?videoDuration:10000;
  LinearLayout c=col();
  c.addView(text(sound?"Parte del audio":moving?"Recorte del video":"Duración para MP4",22,ink,0));
  TextView n=text("En segundos. Entre 0,1 y 10 s"+(sound||moving?" (el archivo dura "+sec(total)+")":"")+".",14,muted,0);
  n.setPadding(0,dp(8),0,dp(16));c.addView(n);
  int type=InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL;
  final EditText from=field("0",fmt(sound?aStart:vStart),type),to=field("3",fmt(sound?aEnd:vEnd),type);
  LinearLayout r=row();
  LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(6);
  LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(6);
  r.addView(labeled("Inicio",from),p1);
  r.addView(labeled("Fin",to),p2);
  if(!sound&&!moving)from.setEnabled(false);
  add(c,r);
  LinearLayout b=row();b.setGravity(Gravity.END);b.setPadding(0,dp(20),0,0);
  final Dialog[] d=new Dialog[1];
  b.addView(btn("Cancelar",TEXT,null,v->d[0].dismiss()));
  b.addView(btn("Aplicar",TEXT,null,v->{
   try{
    int s=parseMs(from.getText().toString()),e=parseMs(to.getText().toString());
    if(s<0||e>total||e<=s||e-s>10000||e-s<100)throw new Exception("Elige un rango entre 0,1 y 10 s dentro del archivo");
    if(sound){aStart=s;aEnd=e;}
    else{vStart=s;vEnd=e;if(original){aStart=s;aEnd=e;}refreshFrame();}
    d[0].dismiss();
    buildTool();updateInfo();
   }catch(Exception ex){error(ex);}
  }));
  add(c,b);
  d[0]=card(c);
 }
 String fmt(int ms){return String.format(Locale.ROOT,"%.1f",ms/1000f).replace('.',',');}
 int parseMs(String s){return Math.round(Float.parseFloat(s.trim().replace(',','.'))*1000);}

 // ---------- Grabar voz ----------
 void record(){
  if(Build.VERSION.SDK_INT>=23&&a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
   a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},83);
   return;
  }
  if(recordingNow)return;
  try{
   stopPlayback();
   recording=new File(exports,PackStore.id()+".m4a");
   recorder=new MediaRecorder();
   recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
   recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
   recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
   recorder.setAudioSamplingRate(44100);
   recorder.setAudioEncodingBitRate(96000);
   recorder.setOutputFile(recording.getPath());
   recorder.prepare();
   recorder.start();
   recordingNow=true;
  }catch(Exception e){finishRecord(false);error(e);return;}
  final long zero=SystemClock.uptimeMillis();
  LinearLayout c=col();
  c.setPadding(dp(24),0,dp(24),0);
  c.setGravity(Gravity.CENTER_HORIZONTAL);
  LinearLayout st=row();st.setGravity(Gravity.CENTER);
  View dot=new View(a);dot.setBackground(round(0xffFF6B5A,5));st.addView(dot,lp(dp(10),dp(10)));gap(st,8);
  st.addView(text("Grabando",14,dark?0xffFFB4A8:0xffB3261E,1));
  c.addView(st);
  final TextView timer=text("00:00,0",44,ink,1);
  timer.setTypeface(Typeface.MONOSPACE);timer.setGravity(Gravity.CENTER);timer.setPadding(0,dp(8),0,0);
  c.addView(timer);
  c.addView(text("Máximo 10 segundos",13,muted,0));
  final Level level=new Level();
  LinearLayout.LayoutParams lvp=lp(-1,dp(64));lvp.topMargin=dp(12);
  c.addView(level,lvp);
  final ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
  bar.setMax(10000);
  bar.setProgressTintList(ColorStateList.valueOf(0xffFF6B5A));
  bar.setProgressBackgroundTintList(ColorStateList.valueOf(outline));
  LinearLayout.LayoutParams bp=lp(-1,dp(6));bp.topMargin=dp(8);
  c.addView(bar,bp);
  LinearLayout r=row();r.setPadding(0,dp(16),0,0);
  final Dialog[] d=new Dialog[1];
  final boolean[] done={false};
  Runnable keep=()->{if(done[0])return;done[0]=true;d[0].dismiss();finishRecord(true);if(page.equals("editor")){tool="Audio";buildToolbar();buildTool();}};
  r.addView(btn("Descartar",TEXT,null,v->{if(done[0])return;done[0]=true;d[0].dismiss();finishRecord(false);}),weight());
  FrameLayout stop=new FrameLayout(a);
  GradientDrawable sd=new GradientDrawable();sd.setShape(GradientDrawable.OVAL);sd.setColor(0xffFF6B5A);sd.setStroke(dp(4),dark?0xff5C2A23:0xffF9DEDC);
  stop.setBackground(press(sd,38));
  View sq=new View(a);sq.setBackground(round(Color.WHITE,5));
  stop.addView(sq,new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.CENTER));
  stop.setContentDescription("Detener y usar la grabación");
  stop.setOnClickListener(v->keep.run());
  r.addView(stop,lp(dp(76),dp(76)));
  r.addView(btn("Usar",TEXT,null,v->keep.run()),weight());
  add(c,r);
  d[0]=sheet(c);
  d[0].setCancelable(false);
  ui.post(new Runnable(){public void run(){
   if(done[0]||!recordingNow)return;
   long el=SystemClock.uptimeMillis()-zero;
   timer.setText(String.format(Locale.ROOT,"%02d:%02d,%d",el/60000,(el/1000)%60,(el/100)%10));
   bar.setProgress((int)Math.min(10000,el));
   try{level.push(recorder.getMaxAmplitude()/32767f);}catch(Exception ignored){}
   if(el>=10000){keep.run();return;}
   ui.postDelayed(this,100);
  }});
 }
 /** Barras del nivel de la voz mientras se graba. */
 class Level extends View{
  final float[] v=new float[38];int n=0;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Level(){super(a);}
  void push(float x){System.arraycopy(v,1,v,0,v.length-1);v[v.length-1]=Math.max(.06f,Math.min(1,(float)Math.sqrt(x)));n++;invalidate();}
  protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),bw=dp(5),gapW=(w-bw*v.length)/(v.length-1);
   for(int i=0;i<v.length;i++){
    float bh=Math.max(dp(4),v[i]*h);
    p.setColor(v[i]>0?0xffFFB4A8:outline);
    float x=i*(bw+gapW);
    c.drawRoundRect(x,(h-bh)/2,x+bw,(h+bh)/2,bw/2,bw/2,p);
   }
  }
 }
 void finishRecord(boolean keep){
  if(recorder!=null){
   try{recorder.stop();}catch(Exception e){keep=false;}
   recorder.release();
   recorder=null;
  }
  recordingNow=false;
  if(recording!=null){
   if(keep){
    audio=Uri.fromFile(recording);
    original=false;
    try{audioDuration=MediaEngine.duration(a,audio);aStart=0;aEnd=Math.min(audioDuration,10000);toast("Voz grabada");}
    catch(Exception e){audio=null;error(e);}
   }else recording.delete();
  }
 }

 // ---------- Vista previa ----------
 void stopPlayback(){
  playToken++;
  playing=false;
  if(playIcon!=null)playIcon.setImageDrawable(new Svg.Icon(Svg.PLAY,0xffECEFE9,true,1.8f));
  if(player!=null){try{player.release();}catch(Exception ignored){}player=null;}
  if(canvas!=null&&page.equals("editor"))draw();
  for(Bitmap b:previewFrames)if(b!=shown&&!b.isRecycled())b.recycle();
  previewFrames.clear();
 }
 void preview(){
  if(visual==null||busy)return;
  stopPlayback();
  final int token=playToken;
  final Uri u=visual,au=audioUri();
  final boolean vid=moving;
  final int duration=outDur(),as=aStart,adIn=aEnd-aStart,start=vStart;
  final float vol=volume;
  final MediaEngine.Edit snapshot=edit.copy();
  run("Preparando vista previa",()->{
   ArrayList<Bitmap> frames=new ArrayList<>();
   File wav=null;
   try(MediaEngine.Source source=new MediaEngine.Source(a,u,vid,snapshot,start)){
    int n=vid?Math.max(1,(int)Math.ceil(duration/200.0)):1;
    for(int i=0;i<n;i++)frames.add(source.get(i*200));
    if(au!=null&&adIn>0){
     wav=new File(exports,PackStore.id()+".wav");
     MediaEngine.wav(wav,soundPcm(au,as,adIn,vol,snapshot,Math.max(duration,1000)));
    }
   }catch(Exception e){for(Bitmap b:frames)b.recycle();throw e;}
   final File sound=wav;
   ui.post(()->{
    if(token!=playToken||!page.equals("editor")||closed){for(Bitmap b:frames)b.recycle();return;}
    previewFrames=frames;
    playing=true;
    if(playIcon!=null)playIcon.setImageDrawable(new Svg.Icon(Svg.STOP,0xffECEFE9,true,1.8f));
    try{if(sound!=null){player=new MediaPlayer();player.setDataSource(sound.getPath());player.prepare();player.start();}}catch(Exception e){error(e);}
    final long zero=SystemClock.uptimeMillis();
    final int total=Math.max(duration,player!=null?player.getDuration():0);
    ui.post(new Runnable(){public void run(){
     if(token!=playToken||closed)return;
     long el=SystemClock.uptimeMillis()-zero;
     if(el>=total){stopPlayback();return;}
     canvas.setImageBitmap(frames.get(Math.min(frames.size()-1,(int)(Math.min(el,duration-1)/200))));
     ui.postDelayed(this,40);
    }});
   });
  });
 }

 // =====================================================================
 // Procesos largos
 // =====================================================================
 interface Job{void go()throws Exception;}
 void run(String label,Job job){run(label,job,null,null);}
 void run(String label,Job job,Runnable success){run(label,job,success,null);}
 void run(String label,Job job,Runnable success,Fail fail){
  if(busy){toast("Hay un proceso en curso");return;}
  busy=true;
  LinearLayout c=col();
  LinearLayout r=row();
  ProgressBar pb=new ProgressBar(a);
  pb.setIndeterminateTintList(ColorStateList.valueOf(primary));
  r.addView(pb,lp(dp(40),dp(40)));
  gap(r,16);
  LinearLayout t=col();
  t.addView(text(label,18,ink,0));
  progressMsg=text("Un momento…",14,muted,0);
  t.addView(progressMsg);
  r.addView(t,weight());
  add(c,r);
  c.setPadding(0,0,0,dp(8));
  progressDialog=card(c);
  progressDialog.setCancelable(false);
  worker.execute(()->{
   Exception err=null;
   try{job.go();}catch(Exception e){err=e;}
   final Exception er=err;
   ui.post(()->{
    busy=false;
    progressMsg=null;
    if(closed)return;
    try{progressDialog.dismiss();}catch(Exception ignored){}
    if(er!=null){if(fail!=null)fail.on(er);else error(er);}
    else if(success!=null)success.run();
   });
  });
 }
 void progress(String msg){ui.post(()->{if(progressMsg!=null)progressMsg.setText(msg);});}

 // =====================================================================
 // Guardar
 // =====================================================================
 void exportSheet(){
  if(visual==null){toast("Primero elige una foto o un video");return;}
  stopPlayback();
  boolean sound=audioUri()!=null;
  int kb=moving&&frameBytes>0?AnimatedWebp.estimateKb(frameBytes,outDur()):0;
  LinearLayout c=col();
  LinearLayout h=col();h.setPadding(dp(24),0,dp(24),dp(16));
  h.addView(text("Guardar sticker",22,ink,0));
  String sub=(moving?"Animado · "+sec(outDur()):"Imagen fija")+(sound?" con sonido":"")+(kb>0?" · ≈ "+kb+" KB de 500":"");
  h.addView(text(sub,14,muted,0));
  if(kb>0){
   ProgressBar pb=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
   pb.setMax(500);pb.setProgress(Math.min(500,kb));
   pb.setProgressTintList(ColorStateList.valueOf(kb<=500?primary:warn));
   pb.setProgressBackgroundTintList(ColorStateList.valueOf(outline));
   LinearLayout.LayoutParams pp=lp(-1,dp(4));pp.topMargin=dp(10);h.addView(pb,pp);
   if(kb>500){TextView w=text("Se ajustará la calidad para que quepa en WhatsApp.",13,warn,0);w.setPadding(0,dp(6),0,0);h.addView(w);}
  }
  add(c,h);
  final Dialog[] d=new Dialog[1];
  LinearLayout pb=col();pb.setPadding(dp(24),0,dp(24),dp(8));
  if(sound)add(pb,btn("Enviar a un chat",PRIMARY,Svg.SEND,v->{d[0].dismiss();prepareSound(true);}));
  else add(pb,btn("Guardar en un paquete",PRIMARY,Svg.BOOKMARK,v->{d[0].dismiss();choosePack();}));
  add(c,pb);
  if(sound){
   add(c,listRow(Svg.BOOKMARK,false,"Guardar en un paquete","Con su sonido",null,ink,v->{d[0].dismiss();prepareSound(false);}));
   add(c,listRow(Svg.SQUARE,false,"Guardar sin sonido","Se puede añadir a WhatsApp como paquete",null,ink,v->{d[0].dismiss();choosePack();}));
   add(c,listRow(Svg.VIDEO,false,"Video para WhatsApp","Para abrirlo en el creador de stickers",null,ink,v->{d[0].dismiss();exportVideo(true);}));
  }
  add(c,listRow(Svg.DOWNLOAD,false,"Exportar MP4",sound?"Video con audio":"Video sin audio",null,ink,v->{d[0].dismiss();exportVideo(false);}));
  if(sound)add(c,listRow(Svg.WAVE,false,"Compartir solo el audio","Archivo WAV recortado",null,ink,v->{d[0].dismiss();exportAudio();}));
  d[0]=sheet(c);
 }
 void choosePack(){
  if(visual==null)return;
  final ArrayList<PackStore.Pack> matches=new ArrayList<>();
  ArrayList<String> names=new ArrayList<>(),subs=new ArrayList<>();
  names.add("+ Nuevo paquete");subs.add(moving?"Animado":"Estático");
  for(PackStore.Pack p:store.all())if(p.animated==moving&&p.files.size()<30&&!isSoundPack(p)){matches.add(p);names.add(p.name);subs.add(p.files.size()+" de 30");}
  listSheet("Guardar en…",names.toArray(new String[0]),subs.toArray(new String[0]),w->{
   if(w==0)newPack(moving,this::saveSticker);
   else saveSticker(matches.get(w-1));
  });
 }
 void newPack(Boolean animated,PackCb cb){
  LinearLayout c=col();
  c.addView(text("Nuevo paquete",24,ink,0));
  final EditText n=field("Por ejemplo: Bendiciones","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
  final EditText by=field("Tu nombre o marca",prefs().getString("author","GenOsDev"),InputType.TYPE_CLASS_TEXT);
  n.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
  by.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
  addGap(c,labeled("Nombre",n),16);
  addGap(c,labeled("Autor",by),12);
  final int[] kind={animated==null?0:animated?1:2};
  final RadioGroup g=new RadioGroup(a);
  if(animated==null){
   String[] t={"Con sonido","Animado","Estático"};
   String[] s={"Animados con audio, se envían a un chat","Sin audio, se puede añadir a WhatsApp","Imágenes fijas, se puede añadir a WhatsApp"};
   for(int i=0;i<t.length;i++){
    RadioButton rb=new RadioButton(a);
    rb.setId(1000+i);
    SpannableStringBuilder sb=new SpannableStringBuilder(t[i]+"\n"+s[i]);
    sb.setSpan(new android.text.style.ForegroundColorSpan(muted),t[i].length()+1,sb.length(),0);
    sb.setSpan(new android.text.style.RelativeSizeSpan(.82f),t[i].length()+1,sb.length(),0);
    rb.setText(sb);rb.setTextColor(ink);rb.setTextSize(15);
    rb.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{primary,muted}));
    rb.setPadding(dp(8),dp(8),0,dp(8));
    g.addView(rb);
   }
   g.check(1000);
   g.setOnCheckedChangeListener((x,id)->kind[0]=id-1000);
   addGap(c,g,12);
  }
  LinearLayout b=row();b.setGravity(Gravity.END);b.setPadding(0,dp(16),0,0);
  final Dialog[] d=new Dialog[1];
  b.addView(btn("Cancelar",TEXT,null,v->d[0].dismiss()));
  b.addView(btn("Crear",TEXT,null,v->{
   String name=n.getText().toString().trim(),au=by.getText().toString().trim();
   if(name.isEmpty()||au.isEmpty()){toast("Completa nombre y autor");return;}
   prefs().edit().putString("author",au).apply();
   try{PackStore.Pack p=store.create(name,au,kind[0]!=2);d[0].dismiss();cb.on(p);}catch(Exception e){error(e);}
  }));
  add(c,b);
  d[0]=card(c);
 }
 void saveSticker(PackStore.Pack p){
  final Uri u=visual;
  final boolean vid=moving;
  final int start=vStart,duration=outDur();
  final MediaEngine.Edit snap=edit.copy();
  final boolean hadSound=audioUri()!=null;
  stopPlayback();
  run("Generando sticker",()->{
   try(MediaEngine.Source src=new MediaEngine.Source(a,u,vid,snap,start)){
    Bitmap first=src.get(0);
    try{
     if(vid)store.addBytes(p,AnimatedWebp.encode(src,duration,this::progress),first);
     else store.add(p,first);
    }finally{first.recycle();}
   }
  },()->{
   toast(hadSound?"Guardado sin sonido en "+p.name:"Guardado en "+p.name);
   pack(p.id);
  });
 }
 void prepareSound(boolean sendAfter){
  if(visual==null||audioUri()==null){toast("Agrega una imagen o video y su audio primero");return;}
  final ArrayList<PackStore.Pack> packs=new ArrayList<>();
  for(PackStore.Pack p:store.all())if(p.animated&&p.files.size()<30&&(isSoundPack(p)||p.files.isEmpty()))packs.add(p);
  if(packs.isEmpty()){
   try{doPrepareSound(store.create("Sonoros",prefs().getString("author","GenStickerX"),true),sendAfter);}catch(Exception e){error(e);}
   return;
  }
  if(packs.size()==1&&sendAfter){doPrepareSound(packs.get(0),true);return;}
  ArrayList<String> names=new ArrayList<>(),subs=new ArrayList<>();
  names.add("+ Nuevo paquete");subs.add("Con sonido");
  for(PackStore.Pack p:packs){names.add(p.name);subs.add(p.files.size()+" de 30 · con sonido");}
  listSheet(sendAfter?"Se guarda en…":"Guardar en…",names.toArray(new String[0]),subs.toArray(new String[0]),w->{
   if(w==0)newPack(true,p->doPrepareSound(p,sendAfter));
   else doPrepareSound(packs.get(w-1),sendAfter);
  });
 }
 void doPrepareSound(PackStore.Pack p,boolean sendAfter){
  final Uri u=visual,au=audioUri();
  final int start=vStart,vs=outDur(),as=aStart,adIn=aEnd-aStart;
  final boolean vid=moving;final float vol=volume;final MediaEngine.Edit snap=edit.copy();
  if(vs<=0||adIn<100){toast("Recorte inválido");return;}
  stopPlayback();
  final String[] file=new String[1];
  run("Preparando sticker con sonido",()->{
   File wav=new File(exports,PackStore.id()+".wav"),audioBase=new File(exports,PackStore.id()),ogg=null;
   try{
    progress("Procesando el audio");
    MediaEngine.PCM pcm;
    try{pcm=soundPcm(au,as,adIn,vol,snap,10000);}
    catch(Exception e){throw new IOException("Error al procesar el audio: "+message(e),e);}
    int ad=Math.max(100,AudioFx.millis(pcm));
    MediaEngine.wav(wav,pcm);
    ogg=SoundConnect.encodeAudio(wav,audioBase,ad);
    try(MediaEngine.Source src=new MediaEngine.Source(a,u,vid,snap,start)){
     Bitmap first=src.get(0);
     try{
      byte[] raw=vid?AnimatedWebp.encode(src,vs,this::progress):PackStore.encode(first);
      String hash=WebpExifHelper.INSTANCE.sha256Base64(SoundConnect.read(ogg));
      byte[] exif=WebpExifHelper.INSTANCE.buildWhatsAppExif(p.name,p.author,Collections.singletonList("🔊"),hash);
      byte[] webp=WebpExifHelper.INSTANCE.retagWebp(raw,exif,true,ad);
      store.addSound(p,webp,first,ogg,ad);
     }finally{first.recycle();}
    }
    file[0]=p.files.get(p.files.size()-1);
   }finally{wav.delete();if(ogg!=null)ogg.delete();}
  },()->{
   toast("Sticker con sonido guardado en "+p.name);
   pack(p.id);
   if(sendAfter)sendSticker(p,file[0]);
  });
 }

 // =====================================================================
 // Enviar a un chat
 // =====================================================================
 void pickTarget(Runnable back,Sender sender){
  pendingSender=sender;
  targetBack=back;
  final JSONObject[] st=new JSONObject[1];final ChatDirectory.Result[] dir=new ChatDirectory.Result[1];
  run("Buscando tus chats",()->{
   st[0]=SoundConnect.refresh(a);
   ArrayList<String> recent=new ArrayList<>();
   try{org.json.JSONArray arr=new org.json.JSONArray(prefs().getString("sound_targets","[]"));for(int i=0;i<arr.length();i++)recent.add(arr.optString(i));}catch(Exception ignored){}
   if(SoundConnect.linked(st[0]))dir[0]=ChatDirectory.read(a,st[0].optString("phone"),recent);
  },()->{
   lastStatus=st[0];
   if(dir[0]==null){
    LinearLayout c=col();c.setPadding(dp(24),0,dp(24),0);
    c.addView(text("Vincula WhatsApp primero",22,ink,0));
    TextView m=text("Para enviar stickers con sonido, la app necesita tu cuenta vinculada. El sticker ya quedó guardado.",14,muted,0);m.setPadding(0,dp(8),0,dp(20));c.addView(m);
    final Dialog[] d=new Dialog[1];
    add(c,btn("Vincular",PRIMARY,null,v->{d[0].dismiss();linkScreen(back);}));
    addGap(c,btn("Ahora no",TEXT,null,v->d[0].dismiss()),6);
    d[0]=sheet(c);
    return;
   }
   showTargets(st[0],dir[0],sender,back);
  });
 }
 static final int[] AVATARS={0xffA9C7F5,0xffF2C1A0,0xffD7BDF0,0xffB8E0C4,0xffF5D38B,0xffF0B3C2};
 void showTargets(JSONObject st,ChatDirectory.Result directory,Sender sender,Runnable back){
  stopPlayback();
  page="targets";
  screen("Enviar a",back);
  LinearLayout top=padded(16,4);
  LinearLayout search=row();
  search.setPadding(dp(18),0,dp(16),0);
  search.setBackground(round(surface2,28));
  search.addView(icon(Svg.SEARCH,ink2,22));
  gap(search,12);
  EditText q=new EditText(a);
  q.setSingleLine(true);q.setHint("Buscar nombre o número");q.setTextColor(ink);q.setHintTextColor(muted);q.setBackground(null);q.setTextSize(16);
  search.addView(q,new LinearLayout.LayoutParams(0,dp(56),1));
  add(top,search);
  LinearLayout ch=row();ch.setPadding(0,dp(12),0,dp(4));
  ch.addView(chip("Agenda",false,v->{try{a.startActivityForResult(new Intent(Intent.ACTION_PICK,android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI),94);}catch(ActivityNotFoundException e){confirmNumber(sender,"","");}}));
  gap(ch,8);
  ch.addView(chip("Escribir número",false,v->confirmNumber(sender,"","")));
  add(top,ch);
  add(body,top);
  add(body,targetRow("Yo","Mi propio chat","Para probarlo primero",true,v->sender.go("","Mi propio chat")));
  if(!st.optBoolean("connected"))add(body,inset(note(Svg.ALERT,"Sesión guardada, pero sin conexión ahora. Se intentará reconectar al enviar.",warn,warnBg)));
  if(!directory.warning.isEmpty()){TextView w=text(directory.warning,12,muted,0);w.setPadding(dp(16),dp(8),dp(16),0);add(body,w);}
  TextView sec=section(directory.cached==0?"Sin chats guardados todavía":"Recientes y conocidos");
  sec.setPadding(dp(16),dp(16),dp(16),dp(4));
  add(body,sec);
  final LinearLayout results=col();
  add(body,results);
  TextView foot=text(directory.cached==0?"El motor todavía no tiene tus chats. Usa la agenda o escribe el número.":"Por ahora solo chats con número. Los grupos llegan en otra versión.",13,muted,0);
  foot.setPadding(dp(16),dp(12),dp(16),0);
  add(body,foot);
  Runnable render=()->{
   results.removeAllViews();
   String s=q.getText().toString().trim().toLowerCase(Locale.ROOT);
   int count=0;
   for(ChatDirectory.Entry e:directory.entries){
    if(!e.label().toLowerCase(Locale.ROOT).contains(s))continue;
    if(++count>100)break;
    String name=e.name.isEmpty()?"+"+e.number:e.name;
    String initial=name.replaceAll("[^\\p{L}\\p{N}]","");
    initial=initial.isEmpty()?"#":initial.substring(0,1).toUpperCase(Locale.ROOT);
    add(results,targetRow(initial,name,"+"+e.number+" · "+e.source,false,v->sender.go(e.number,name)));
   }
   if(count==0&&!s.isEmpty()){TextView t=text("No hay coincidencias",14,muted,0);t.setPadding(dp(16),dp(8),dp(16),0);add(results,t);}
   if(count>100){TextView t=text("Escribe más para ver otros resultados.",13,muted,0);t.setPadding(dp(16),dp(8),dp(16),0);add(results,t);}
  };
  q.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int x,int c,int f){}public void onTextChanged(CharSequence s,int x,int b,int c){render.run();}public void afterTextChanged(Editable e){}});
  render.run();
 }
 View targetRow(String initial,String title,String sub,boolean self,View.OnClickListener c){
  LinearLayout r=row();
  r.setMinimumHeight(dp(72));
  r.setPadding(dp(16),dp(8),dp(16),dp(8));
  FrameLayout av=new FrameLayout(a);
  av.setBackground(round(self?container:AVATARS[Math.abs(title.hashCode())%AVATARS.length],22));
  if(self)av.addView(icon(Svg.PERSON,onContainer,20),new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.CENTER));
  else{TextView t=text(initial,17,0xff111311,1);t.setGravity(Gravity.CENTER);av.addView(t,new FrameLayout.LayoutParams(-1,-1));}
  r.addView(av,lp(dp(44),dp(44)));
  gap(r,16);
  LinearLayout t=col();
  TextView tt=text(title,16,ink,0);tt.setMaxLines(1);tt.setEllipsize(TextUtils.TruncateAt.END);t.addView(tt);
  t.addView(text(sub,13,muted,0));
  r.addView(t,weight());
  if(self)r.addView(icon(Svg.SEND,primary,20));
  r.setBackground(press(null,0));
  r.setOnClickListener(c);
  return r;
 }
 void confirmNumber(Sender s,String initial,String label){
  LinearLayout c=col();
  c.addView(text("Número de WhatsApp",24,ink,0));
  TextView m=text("Escríbelo con el indicativo del país, sin el +. Por ejemplo 57 300 123 4567.",14,muted,0);m.setPadding(0,dp(8),0,dp(16));c.addView(m);
  final EditText in=field("57 300 123 4567",initial==null?"":initial.replaceAll("[^0-9]",""),InputType.TYPE_CLASS_PHONE);
  add(c,in);
  LinearLayout b=row();b.setGravity(Gravity.END);b.setPadding(0,dp(16),0,0);
  final Dialog[] d=new Dialog[1];
  b.addView(btn("Cancelar",TEXT,null,v->d[0].dismiss()));
  b.addView(btn("Continuar",TEXT,null,v->{
   String n=in.getText().toString().replaceAll("[^0-9]","");
   if(!n.matches("[1-9][0-9]{6,14}")){toast("Número inválido: revisa el indicativo");return;}
   d[0].dismiss();
   s.go(n,label==null||label.isEmpty()?"+"+n:label);
  }));
  add(c,b);
  d[0]=card(c);
 }
 void remember(String target){
  if(target.isEmpty())return;
  try{
   org.json.JSONArray old=new org.json.JSONArray(prefs().getString("sound_targets","[]")),next=new org.json.JSONArray();
   next.put(target);
   for(int i=0;i<old.length()&&next.length()<8;i++){String v=old.optString(i);if(!v.equals(target))next.put(v);}
   prefs().edit().putString("sound_targets",next.toString()).apply();
  }catch(Exception ignored){}
 }
 /** Un sticker (con o sin sonido) a un chat. */
 void sendSticker(PackStore.Pack p,String name){
  final boolean sound=store.sound(p.id,name).isFile();
  pickTarget(()->pack(p.id),(target,label)->confirm("¿Enviar a "+label+"?",sound?"Se envía con su sonido desde tu cuenta vinculada.":"Se envía desde tu cuenta vinculada.","Enviar",false,()->{
   final Runnable[] go=new Runnable[1];
   go[0]=()->run("Enviando sticker",()->{
    if(sound)SoundConnect.send(a,store.asset(p.id,name),store.sound(p.id,name),store.soundDuration(p.id,name),target,p.name,p.author);
    else SoundConnect.sendPlain(a,store.asset(p.id,name),p.animated,target);
   },()->{remember(target);pack(p.id);sentSheet(label,sound?"Imagen y sonido van juntos. Ábrelo en WhatsApp para comprobarlo.":"Ábrelo en WhatsApp para comprobarlo.",()->sendSticker(p,name));},e->failSheet(message(e),go[0]));
   go[0].run();
  }));
 }
 void sentSheet(String label,String sub,Runnable again){
  LinearLayout c=col();
  c.setGravity(Gravity.CENTER_HORIZONTAL);
  c.setPadding(dp(24),dp(8),dp(24),0);
  FrameLayout ic=new FrameLayout(a);ic.setBackground(round(container,32));
  ic.addView(icon(Svg.CHECK,onContainer,30),new FrameLayout.LayoutParams(dp(30),dp(30),Gravity.CENTER));
  c.addView(ic,lp(dp(64),dp(64)));
  TextView t=text("Enviado a "+label,22,ink,0);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(14),0,dp(6));c.addView(t);
  TextView s=text(sub,14,muted,0);s.setGravity(Gravity.CENTER);c.addView(s);
  LinearLayout r=row();r.setPadding(0,dp(20),0,0);
  final Dialog[] d=new Dialog[1];
  LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(5);
  LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(5);
  r.addView(btn("Enviar a otro",OUTLINE,null,v->{d[0].dismiss();again.run();}),p1);
  r.addView(btn("Listo",PRIMARY,null,v->d[0].dismiss()),p2);
  add(c,r);
  addGap(c,btn("Abrir WhatsApp",TEXT,null,v->{d[0].dismiss();openWhatsApp();}),6);
  d[0]=sheet(c);
 }
 void failSheet(String why,Runnable retry){
  LinearLayout c=col();
  c.setGravity(Gravity.CENTER_HORIZONTAL);
  c.setPadding(dp(24),dp(8),dp(24),0);
  FrameLayout ic=new FrameLayout(a);ic.setBackground(round(dangerBg,32));
  ic.addView(icon(Svg.ALERT,danger,30),new FrameLayout.LayoutParams(dp(30),dp(30),Gravity.CENTER));
  c.addView(ic,lp(dp(64),dp(64)));
  TextView t=text("No se pudo enviar",22,ink,0);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(14),0,dp(6));c.addView(t);
  TextView s=text(why+"\nEl sticker sigue guardado.",14,muted,0);s.setGravity(Gravity.CENTER);c.addView(s);
  LinearLayout r=row();r.setPadding(0,dp(20),0,0);
  final Dialog[] d=new Dialog[1];
  LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(5);
  LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(5);
  r.addView(btn("Cerrar",OUTLINE,null,v->d[0].dismiss()),p1);
  r.addView(btn("Reintentar",PRIMARY,null,v->{d[0].dismiss();retry.run();}),p2);
  add(c,r);
  d[0]=sheet(c);
 }
 /** Todo el paquete a un chat, uno tras otro, cada uno con su sonido. */
 void sendPack(PackStore.Pack p){
  if(p.files.isEmpty()){toast("El paquete está vacío");return;}
  pickTarget(()->pack(p.id),(target,label)->confirm("¿Enviar el paquete a "+label+"?","Se envían "+p.files.size()+" stickers, uno tras otro"+(isSoundPack(p)?", cada uno con su sonido":"")+".","Enviar",false,()->runPackSend(p,target,label)));
 }
 void runPackSend(PackStore.Pack p,String target,String label){
  if(busy){toast("Hay un proceso en curso");return;}
  busy=true;
  final ArrayList<String> files=new ArrayList<>(p.files);
  final int n=files.size();
  final boolean[] stop={false};
  final int[] ok={0};
  LinearLayout c=col();
  LinearLayout h=col();h.setPadding(dp(24),0,dp(24),dp(12));
  final TextView title=text("Enviando a "+label,22,ink,0);h.addView(title);
  final TextView sub=text("0 de "+n+" · uno tras otro",14,muted,0);h.addView(sub);
  final ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
  bar.setMax(n);bar.setProgressTintList(ColorStateList.valueOf(primary));bar.setProgressBackgroundTintList(ColorStateList.valueOf(outline));
  LinearLayout.LayoutParams bp=lp(-1,dp(4));bp.topMargin=dp(12);h.addView(bar,bp);
  add(c,h);
  ScrollView sv=new ScrollView(a);
  LinearLayout list=col();list.setPadding(dp(24),0,dp(24),0);
  final TextView[] states=new TextView[n];
  for(int i=0;i<n;i++){
   LinearLayout r=row();r.setMinimumHeight(dp(56));
   FrameLayout th=new FrameLayout(a);th.setBackground(round(surface2,10));
   ImageView iv=new ImageView(a);Bitmap b=thumb(store.asset(p.id,files.get(i)),128);if(b!=null)iv.setImageBitmap(b);
   th.addView(iv,new FrameLayout.LayoutParams(-1,-1));th.setPadding(dp(4),dp(4),dp(4),dp(4));
   r.addView(th,lp(dp(44),dp(44)));gap(r,14);
   LinearLayout t=col();t.addView(text("Sticker "+(i+1),15,ink,0));
   states[i]=text("En espera",13,muted,0);t.addView(states[i]);
   r.addView(t,weight());
   add(list,r);
  }
  sv.addView(list);
  int maxH=(int)(a.getResources().getDisplayMetrics().heightPixels*.4f);
  c.addView(sv,lp(-1,Math.min(maxH,dp(56)*n)));
  final LinearLayout actions=row();actions.setPadding(dp(24),dp(16),dp(24),0);
  final Dialog[] d=new Dialog[1];
  LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(5);
  LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(5);
  actions.addView(btn("Detener",OUTLINE,null,v->{stop[0]=true;sub.setText("Deteniendo después del sticker actual…");}),p1);
  actions.addView(btn("Seguir en segundo plano",PRIMARY,null,v->d[0].dismiss()),p2);
  add(c,actions);
  d[0]=sheet(c);
  d[0].setCancelable(false);
  worker.execute(()->{
   String lastErr=null;
   for(int i=0;i<n&&!stop[0]&&!closed;i++){
    final int idx=i;
    ui.post(()->{states[idx].setText("Enviando…");states[idx].setTextColor(ink);});
    String name=files.get(i);
    try{
     if(store.sound(p.id,name).isFile())SoundConnect.send(a,store.asset(p.id,name),store.sound(p.id,name),store.soundDuration(p.id,name),target,p.name,p.author);
     else SoundConnect.sendPlain(a,store.asset(p.id,name),p.animated,target);
     ok[0]++;
     ui.post(()->{states[idx].setText("Enviado");states[idx].setTextColor(primary);});
    }catch(Exception e){
     lastErr=message(e);
     final String m=lastErr;
     ui.post(()->{states[idx].setText("No se envió: "+m);states[idx].setTextColor(danger);});
    }
    final int doneCount=i+1;
    ui.post(()->{bar.setProgress(doneCount);sub.setText(doneCount+" de "+n+(stop[0]?" · deteniendo":" · uno tras otro"));});
    if(i<n-1)try{Thread.sleep(1500);}catch(InterruptedException e){break;}
   }
   final String err=lastErr;
   ui.post(()->{
    busy=false;
    if(closed)return;
    remember(target);
    String msg=ok[0]==n?"Paquete enviado a "+label:"Se enviaron "+ok[0]+" de "+n;
    if(d[0].isShowing()){
     title.setText(msg);
     sub.setText(err==null?"Ábrelo en WhatsApp para verlo.":"Último error: "+err);
     actions.removeAllViews();
     actions.addView(btn("Listo",PRIMARY,null,v->d[0].dismiss()),weight());
     d[0].setCancelable(true);
    }else toast(msg);
   });
  });
 }
 void previewSound(PackStore.Pack p,String name){
  stopPlayback();
  try{player=new MediaPlayer();player.setDataSource(store.sound(p.id,name).getAbsolutePath());player.prepare();player.start();}catch(Exception e){stopPlayback();error(e);}
 }

 // =====================================================================
 // Exportar archivos
 // =====================================================================
 void exportAudio(){
  final Uri u=audioUri();
  if(u==null){toast("No hay audio");return;}
  final int s=aStart,d=aEnd-aStart;
  final float vol=volume;
  final MediaEngine.Edit snap=edit.copy();
  stopPlayback();
  run("Recortando audio",()->{
   File f=new File(exports,PackStore.id()+".wav");
   MediaEngine.wav(f,soundPcm(u,s,d,vol,snap,20000));
   ui.post(()->share(f,"audio/wav"));
  });
 }
 void exportVideo(boolean forSticker){
  if(visual==null)return;
  final Uri u=visual,au=audioUri();
  final int start=vStart,duration=outDur(),as=aStart,adIn=aEnd-aStart;
  final boolean vid=moving;
  final float vol=volume;
  final MediaEngine.Edit snap=edit.copy();
  if(forSticker&&au==null){toast("Agrega audio primero");return;}
  stopPlayback();
  run("Exportando video 512 × 512",()->{
   File video=new File(exports,PackStore.id()+".mp4"),sound,finalFile=video;
   try(MediaEngine.Source src=new MediaEngine.Source(a,u,vid,snap,start)){MediaEngine.video(video,src,duration);}
   if(au!=null&&adIn>0){
    progress("Agregando el audio");
    sound=new File(exports,PackStore.id()+".m4a");
    MediaEngine.aac(sound,soundPcm(au,as,adIn,vol,snap,duration));
    finalFile=new File(exports,PackStore.id()+".mp4");
    MediaEngine.combine(video,sound,finalFile);
    video.delete();
    sound.delete();
   }
   final File f=finalFile;
   if(forSticker){
    final Uri saved=saveVideoToGallery(f);
    ui.post(()->{
     if(closed)return;
     LinearLayout c=col();c.setPadding(dp(24),0,dp(24),0);
     c.addView(text("Video con sonido listo",22,ink,0));
     TextView m=text("Quedó en la galería (Movies/GenStickerX). En WhatsApp abre un chat, toca Stickers › Crear, elige este video y activa Audio original. Si no ves la opción de audio, WhatsApp todavía no la activó en tu cuenta.",14,muted,0);
     m.setPadding(0,dp(8),0,dp(20));c.addView(m);
     final Dialog[] d=new Dialog[1];
     add(c,btn("Abrir WhatsApp",PRIMARY,null,v->{d[0].dismiss();openWhatsApp();}));
     addGap(c,btn("Ver video",TEXT,null,v->{d[0].dismiss();viewVideo(saved);}),6);
     d[0]=sheet(c);
    });
    return;
   }
   ui.post(()->{
    if(closed)return;
    LinearLayout c=col();c.setPadding(dp(24),0,dp(24),0);
    c.addView(text("MP4 listo",22,ink,0));
    TextView m=text("Compártelo como video o guárdalo en Descargas.",14,muted,0);m.setPadding(0,dp(8),0,dp(20));c.addView(m);
    final Dialog[] d=new Dialog[1];
    add(c,btn("Compartir",PRIMARY,null,v->{d[0].dismiss();share(f,"video/mp4");}));
    addGap(c,btn("Guardar en Descargas",OUTLINE,null,v->{d[0].dismiss();saveToDownloads(f,"video/mp4");}),10);
    d[0]=sheet(c);
   });
  });
 }
 Uri saveVideoToGallery(File f)throws Exception{
  if(Build.VERSION.SDK_INT<29)throw new IOException("En Android 9 o anterior usa Exportar MP4 y guarda el video en la galería manualmente.");
  ContentResolver resolver=a.getContentResolver();
  ContentValues cv=new ContentValues();
  cv.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME,"GenStickerX_"+f.getName());
  cv.put(android.provider.MediaStore.MediaColumns.MIME_TYPE,"video/mp4");
  cv.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH,"Movies/GenStickerX");
  cv.put(android.provider.MediaStore.MediaColumns.IS_PENDING,1);
  Uri u=resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,cv);
  if(u==null)throw new IOException("No se pudo guardar en la galería");
  try{
   try(InputStream in=new FileInputStream(f);OutputStream out=resolver.openOutputStream(u)){
    if(out==null)throw new IOException("No se pudo abrir el archivo de destino");
    byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
   }
   cv.clear();cv.put(android.provider.MediaStore.MediaColumns.IS_PENDING,0);
   if(resolver.update(u,cv,null,null)<1)throw new IOException("No se pudo publicar el video");
   return u;
  }catch(Exception e){resolver.delete(u,null,null);throw e;}
 }
 void openWhatsApp(){
  for(String pkg:new String[]{"com.whatsapp","com.whatsapp.w4b"}){
   try{Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);i.setPackage(pkg);a.startActivity(i);return;}catch(ActivityNotFoundException ignored){}
  }
  toast("No se encontró WhatsApp en este teléfono");
 }
 void viewVideo(Uri u){
  try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(u,"video/mp4");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);a.startActivity(i);}catch(Exception e){error(e);}
 }
 void saveToDownloads(File f,String mime){
  try{
   if(Build.VERSION.SDK_INT<29){share(f,mime);return;}
   ContentValues cv=new ContentValues();
   cv.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME,"GenStickerX_"+f.getName());
   cv.put(android.provider.MediaStore.MediaColumns.MIME_TYPE,mime);
   cv.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH,"Download/GenStickerX");
   cv.put(android.provider.MediaStore.MediaColumns.IS_PENDING,1);
   Uri u=a.getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
   if(u==null)throw new IOException("No se pudo crear archivo");
   try(InputStream in=new FileInputStream(f);OutputStream out=a.getContentResolver().openOutputStream(u)){
    if(out==null)throw new IOException("No se pudo abrir el destino");
    byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
   }
   cv.clear();cv.put(android.provider.MediaStore.MediaColumns.IS_PENDING,0);
   a.getContentResolver().update(u,cv,null,null);
   toast("Guardado en Descargas/GenStickerX");
  }catch(Exception e){error(e);}
 }
 void share(File f,String mime){
  if(closed)return;
  Uri u=Uri.parse("content://"+a.getPackageName()+".share/"+f.getName());
  Intent i=new Intent(Intent.ACTION_SEND);
  i.setType(mime);
  i.putExtra(Intent.EXTRA_STREAM,u);
  i.setClipData(ClipData.newRawUri(f.getName(),u));
  i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  try{a.startActivity(Intent.createChooser(i,"Compartir con…"));}catch(Exception e){error(e);}
 }

 // =====================================================================
 // Paquetes
 // =====================================================================
 void packs(){home();}
 void pack(String id){
  stopPlayback();
  PackStore.Pack p=store.get(id);
  if(p==null){home();return;}
  current=p;
  page="pack";
  screen(p.name,this::home);
  header.addView(iconBtn(Svg.MORE,ink2,"Más opciones",v->packMenu(p)));
  boolean sound=isSoundPack(p);
  TextView meta=text(p.files.size()+" de 30 stickers · "+(sound?"animado · con sonido":p.animated?"animado":"estático"),14,muted,0);
  meta.setPadding(dp(20),0,dp(20),dp(16));
  add(body,meta);
  LinearLayout grid=padded(16,0);
  int total=p.files.size()+(p.files.size()<30?1:0);
  for(int offset=0;offset<total;offset+=3){
   LinearLayout r=row();
   for(int i=offset;i<offset+3;i++){
    LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,dp(112),1);
    q.setMargins(dp(4),dp(4),dp(4),dp(4));
    if(i<p.files.size())r.addView(stickerTile(p,p.files.get(i)),q);
    else if(i==p.files.size()&&p.files.size()<30){
     FrameLayout add=new FrameLayout(a);
     add.setBackground(press(dashed(outline,16),16));
     add.addView(icon(Svg.PLUS,primary,26),new FrameLayout.LayoutParams(dp(26),dp(26),Gravity.CENTER));
     add.setContentDescription("Añadir sticker");
     add.setOnClickListener(v->newSticker());
     r.addView(add,q);
    }else r.addView(new View(a),q);
   }
   add(grid,r);
  }
  add(body,grid);
  showBottom();
  if(sound){
   TextView n=text("Los stickers con sonido se envían a un chat. WhatsApp no deja añadirlos como paquete con su audio.",13,muted,0);
   n.setPadding(0,0,0,dp(10));
   add(bottom,n);
   add(bottom,btn("Enviar paquete ("+p.files.size()+")",PRIMARY,Svg.SEND,v->sendPack(p)));
  }else if(!p.files.isEmpty()){
   boolean ready=p.files.size()>=3;
   LinearLayout st=row();st.setPadding(0,0,0,dp(10));
   if(ready){st.addView(icon(Svg.CHECK,primary,16));gap(st,8);}
   st.addView(text(ready?"Listo para WhatsApp (mínimo 3)":"Agrega "+(3-p.files.size())+" más para añadirlo a WhatsApp",13,ready?primary:muted,0));
   add(bottom,st);
   LinearLayout r=row();
   LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(5);
   LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(5);
   r.addView(btn("Enviar",OUTLINE,Svg.SEND,v->sendPack(p)),p1);
   LinearLayout addWa=btn("Añadir a WhatsApp",PRIMARY,Svg.PLUS,v->enable(p));
   if(!ready)addWa.setAlpha(.45f);
   r.addView(addWa,p2);
   add(bottom,r);
  }else{
   add(bottom,btn("Crear el primer sticker",PRIMARY,Svg.PLUS,v->newSticker()));
  }
 }
 View stickerTile(PackStore.Pack p,String name){
  FrameLayout f=new FrameLayout(a);
  f.setBackground(press(round(surface,16),16));
  ImageView iv=new ImageView(a);
  iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
  try{
   if(p.animated&&Build.VERSION.SDK_INT>=28){
    Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(store.asset(p.id,name)));
    iv.setImageDrawable(d);
    if(d instanceof AnimatedImageDrawable)((AnimatedImageDrawable)d).start();
   }else iv.setImageBitmap(BitmapFactory.decodeFile(store.asset(p.id,name).getPath()));
  }catch(Exception ignored){}
  FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(-1,-1);
  ip.setMargins(dp(8),dp(8),dp(8),dp(8));
  f.addView(iv,ip);
  if(store.sound(p.id,name).isFile()){
   FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(dp(18),dp(18),Gravity.BOTTOM|Gravity.END);
   bp.setMargins(0,0,dp(8),dp(8));
   f.addView(icon(Svg.SOUND,primary,18),bp);
  }
  f.setContentDescription("Sticker");
  f.setOnClickListener(v->stickerSheet(p,name));
  return f;
 }
 void stickerSheet(PackStore.Pack p,String name){
  final boolean sound=store.sound(p.id,name).isFile();
  LinearLayout c=col();
  LinearLayout h=row();h.setPadding(dp(24),0,dp(24),dp(16));
  FrameLayout th=new FrameLayout(a);th.setBackground(round(surface2,14));
  ImageView iv=new ImageView(a);Bitmap b=thumb(store.asset(p.id,name),128);if(b!=null)iv.setImageBitmap(b);
  th.addView(iv,new FrameLayout.LayoutParams(-1,-1));th.setPadding(dp(6),dp(6),dp(6),dp(6));
  h.addView(th,lp(dp(56),dp(56)));gap(h,16);
  LinearLayout t=col();
  t.addView(text(sound?"Sticker con sonido":"Sticker",18,ink,0));
  String sub=p.animated?"Animado":"Estático";
  if(sound)try{sub=sec(store.soundDuration(p.id,name))+" con sonido";}catch(Exception ignored){}
  t.addView(text(sub,13,muted,0));
  h.addView(t,weight());
  add(c,h);
  final Dialog[] d=new Dialog[1];
  LinearLayout r=row();r.setPadding(dp(24),0,dp(24),dp(8));
  LinearLayout.LayoutParams p1=weight();p1.rightMargin=dp(5);
  LinearLayout.LayoutParams p2=weight();p2.leftMargin=dp(5);
  if(sound)r.addView(btn("Escuchar",OUTLINE,Svg.PLAY,v->previewSound(p,name)),p1);
  else r.addView(btn("Compartir",OUTLINE,null,v->{d[0].dismiss();shareWebp(p,name);}),p1);
  r.addView(btn("Enviar",PRIMARY,Svg.SEND,v->{d[0].dismiss();stopPlayback();sendSticker(p,name);}),p2);
  add(c,r);
  if(sound)add(c,listRow(Svg.DOWNLOAD,false,"Compartir archivo WebP",null,null,ink,v->{d[0].dismiss();shareWebp(p,name);}));
  add(c,listRow(Svg.TRASH,false,"Eliminar sticker",null,null,danger,v->{d[0].dismiss();stopPlayback();confirm("¿Eliminar este sticker?",null,"Eliminar",true,()->{try{store.remove(p,name);pack(p.id);}catch(Exception e){error(e);}});}));
  d[0]=sheet(c);
  d[0].setOnDismissListener(x->stopPlayback());
 }
 void shareWebp(PackStore.Pack p,String name){
  try{
   File f=new File(exports,name);
   try(InputStream in=new FileInputStream(store.asset(p.id,name));OutputStream out=new FileOutputStream(f)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
   share(f,"image/webp");
  }catch(Exception e){error(e);}
 }
 void packMenu(PackStore.Pack p){
  listSheet(p.name,new String[]{"Cambiar nombre","Eliminar paquete"},null,w->{
   if(w==0){
    LinearLayout c=col();
    c.addView(text("Cambiar nombre",24,ink,0));
    final EditText n=field("Nombre",p.name,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    addGap(c,n,16);
    LinearLayout b=row();b.setGravity(Gravity.END);b.setPadding(0,dp(16),0,0);
    final Dialog[] d=new Dialog[1];
    b.addView(btn("Cancelar",TEXT,null,v->d[0].dismiss()));
    b.addView(btn("Guardar",TEXT,null,v->{String s=n.getText().toString().trim();if(s.isEmpty())return;try{p.name=s;store.save(p);d[0].dismiss();pack(p.id);}catch(Exception e){error(e);}}));
    add(c,b);
    d[0]=card(c);
   }else confirm("¿Eliminar "+p.name+"?","Se borrarán sus "+p.files.size()+" stickers de este teléfono.","Eliminar",true,()->{store.delete(p);home();});
  });
 }
 void enable(PackStore.Pack p){
  if(isSoundPack(p)){toast("Los stickers con sonido se envían a un chat; no se pueden añadir como paquete");return;}
  if(p.files.size()<3){toast("WhatsApp pide al menos 3 stickers por paquete");return;}
  listSheet("Añadir a…",new String[]{"WhatsApp","WhatsApp Business"},null,w->{
   Intent i=new Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK");
   i.setPackage(w==0?"com.whatsapp":"com.whatsapp.w4b");
   i.putExtra("sticker_pack_id",p.id);
   i.putExtra("sticker_pack_authority",a.getPackageName()+".stickers");
   i.putExtra("sticker_pack_name",p.name);
   try{a.startActivityForResult(i,90);}catch(ActivityNotFoundException e){toast("Esa versión de WhatsApp no está instalada");}
  });
 }

 // =====================================================================
 // Navegación y cierre
 // =====================================================================
 boolean back(){
  if(busy)return true;
  switch(page){
   case "home":return false;
   case "editor":
    if(visual!=null)confirm("¿Salir del editor?","Se pierde lo que no hayas guardado.","Salir",true,()->{reset();home();});
    else home();
    return true;
   case "link":if(linkBack!=null)linkBack.run();else home();return true;
   case "targets":if(targetBack!=null)targetBack.run();else home();return true;
   default:home();return true;
  }
 }
 void close(){
  closed=true;
  generation++;
  stopPlayback();
  finishRecord(false);
  worker.shutdownNow();
  try{if(activeSheet!=null)activeSheet.dismiss();}catch(Exception ignored){}
  try{if(progressDialog!=null)progressDialog.dismiss();}catch(Exception ignored){}
  if(base!=null){base.recycle();base=null;}
  if(shown!=null&&!shown.isRecycled())shown.recycle();
 }
}
