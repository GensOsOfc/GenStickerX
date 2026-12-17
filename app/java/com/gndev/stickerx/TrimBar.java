package com.gndev.stickerx;
import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

/**
 * Barra de recorte reutilizable: línea de tiempo con miniaturas (video) o con la onda (audio),
 * dos agarraderas para el inicio y el fin, y la zona elegida se puede arrastrar completa.
 * No sabe nada del editor: avisa los cambios por Listener (done=true al soltar).
 */
final class TrimBar extends View {
 interface Listener{void onChange(int start,int end,boolean done);}
 Listener listener;
 int total=10000,start=0,end=3000,minLen=100,maxLen=10000;
 boolean lockStart=false;
 Bitmap[] thumbs;
 float[] peaks;
 int accent=0xff9ED67F,onAccent=0xff112406,track=0xff232723,wave=0xff5A615A,scrim=0x99000000;
 int playhead=-1;
 final float d;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final RectF r=new RectF();
 final Path clip=new Path();
 int drag=0;// 1 inicio, 2 fin, 3 mover
 float downX;int downStart,downEnd;
 boolean atLimit=false;

 TrimBar(Context c){super(c);d=c.getResources().getDisplayMetrics().density;setContentDescription("Barra de recorte");}
 float handle(){return 16*d;}
 float left(){return handle();}
 float width(){return Math.max(1,getWidth()-2*handle());}
 float x(int ms){return left()+width()*ms/(float)Math.max(1,total);}
 int ms(float x){return Math.round((x-left())/width()*total);}

 void set(int total,int start,int end){
  this.total=Math.max(1,total);
  this.start=Math.max(0,Math.min(start,this.total));
  this.end=Math.max(this.start,Math.min(end,this.total));
  invalidate();
 }

 @Override protected void onMeasure(int w,int h){
  setMeasuredDimension(MeasureSpec.getSize(w),(int)(60*d));
 }

 @Override protected void onDraw(Canvas c){
  float h=getHeight(),top=4*d,bottom=h-4*d,rad=10*d;
  float l=left(),rgt=l+width();
  // pista
  r.set(l,top,rgt,bottom);
  p.setStyle(Paint.Style.FILL);
  p.setColor(track);
  c.drawRoundRect(r,rad,rad,p);
  c.save();
  clip.reset();clip.addRoundRect(r,rad,rad,Path.Direction.CW);
  c.clipPath(clip);
  if(thumbs!=null&&thumbs.length>0){
   float tw=width()/thumbs.length;
   for(int i=0;i<thumbs.length;i++){
    Bitmap b=thumbs[i];
    if(b==null||b.isRecycled())continue;
    // recorte centrado para llenar la casilla
    float sw=b.getWidth(),sh=b.getHeight(),cell=tw/(bottom-top);
    Rect src;
    if(sw/sh>cell){int cw=(int)(sh*cell);int x0=(int)((sw-cw)/2);src=new Rect(x0,0,x0+cw,(int)sh);}
    else{int chh=(int)(sw/cell);int y0=(int)((sh-chh)/2);src=new Rect(0,y0,(int)sw,y0+chh);}
    c.drawBitmap(b,src,new RectF(l+i*tw,top,l+(i+1)*tw+1,bottom),p);
   }
  }else if(peaks!=null&&peaks.length>0){
   float bw=width()/peaks.length,mid=(top+bottom)/2,amp=(bottom-top)/2-4*d;
   for(int i=0;i<peaks.length;i++){
    float cx=l+i*bw+bw/2;
    int ms=(int)((long)i*total/peaks.length);
    p.setColor(ms>=start&&ms<=end?accent:wave);
    float ph=Math.max(1.5f*d,peaks[i]*amp);
    c.drawRoundRect(cx-Math.max(1,bw*0.32f),mid-ph,cx+Math.max(1,bw*0.32f),mid+ph,bw,bw,p);
   }
  }
  // oscurecer lo que queda fuera
  float xs=x(start),xe=x(end);
  p.setColor(scrim);
  if(xs>l)c.drawRect(l,top,xs,bottom,p);
  if(xe<rgt)c.drawRect(xe,top,rgt,bottom,p);
  c.restore();
  // marco de la selección
  float hw=handle();
  p.setStyle(Paint.Style.STROKE);
  p.setStrokeWidth(3*d);
  p.setColor(accent);
  r.set(xs-hw+1.5f*d,top+1.5f*d,xe+hw-1.5f*d,bottom-1.5f*d);
  c.drawRoundRect(r,rad,rad,p);
  // agarraderas
  p.setStyle(Paint.Style.FILL);
  r.set(xs-hw,top,xs,bottom);
  c.drawRoundRect(r,rad,rad,p);
  c.drawRect(xs-hw/2,top,xs,bottom,p);
  r.set(xe,top,xe+hw,bottom);
  c.drawRoundRect(r,rad,rad,p);
  c.drawRect(xe,top,xe+hw/2,bottom,p);
  p.setColor(onAccent);
  float gh=(bottom-top)*0.32f,gm=(top+bottom)/2;
  if(!lockStart)c.drawRoundRect(xs-hw/2-1.2f*d,gm-gh/2,xs-hw/2+1.2f*d,gm+gh/2,d,d,p);
  c.drawRoundRect(xe+hw/2-1.2f*d,gm-gh/2,xe+hw/2+1.2f*d,gm+gh/2,d,d,p);
  if(lockStart){p.setColor(accent);c.drawRect(xs-hw,top,xs,bottom,p);}
  // cabezal de reproducción
  if(playhead>=start&&playhead<=end){
   float px=x(playhead);
   p.setColor(0xffFFFFFF);
   c.drawRoundRect(px-1.5f*d,top-2*d,px+1.5f*d,bottom+2*d,d,d,p);
  }
 }

 @Override public boolean onTouchEvent(MotionEvent e){
  float x=e.getX();
  switch(e.getActionMasked()){
   case MotionEvent.ACTION_DOWN:{
    float xs=x(start)-handle()/2,xe=x(end)+handle()/2,slop=24*d;
    float ds=Math.abs(x-xs),de=Math.abs(x-xe);
    if(!lockStart&&ds<=slop&&ds<=de)drag=1;
    else if(de<=slop)drag=2;
    else if(x>xs&&x<xe&&!lockStart)drag=3;
    else{drag=0;return false;}
    downX=x;downStart=start;downEnd=end;atLimit=false;
    getParent().requestDisallowInterceptTouchEvent(true);
    return true;
   }
   case MotionEvent.ACTION_MOVE:{
    if(drag==0)return false;
    int delta=Math.round((x-downX)/width()*total);
    int s=start,en=end;
    if(drag==1){s=clamp(downStart+delta,Math.max(0,end-maxLen),end-minLen);}
    else if(drag==2){en=clamp(downEnd+delta,start+minLen,Math.min(total,start+maxLen));}
    else{int len=downEnd-downStart;s=clamp(downStart+delta,0,total-len);en=s+len;}
    boolean limit=(drag==1&&(s==Math.max(0,end-maxLen)||s==end-minLen))||(drag==2&&(en==start+minLen||en==Math.min(total,start+maxLen)));
    if(limit&&!atLimit)performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
    atLimit=limit;
    if(s!=start||en!=end){start=s;end=en;invalidate();if(listener!=null)listener.onChange(start,end,false);}
    return true;
   }
   case MotionEvent.ACTION_UP:
   case MotionEvent.ACTION_CANCEL:{
    if(drag==0)return false;
    drag=0;
    getParent().requestDisallowInterceptTouchEvent(false);
    if(listener!=null)listener.onChange(start,end,true);
    if(e.getActionMasked()==MotionEvent.ACTION_UP)performClick();
    return true;
   }
  }
  return super.onTouchEvent(e);
 }
 @Override public boolean performClick(){return super.performClick();}
 static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(hi,v));}
}
