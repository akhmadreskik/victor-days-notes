package id.victordays.paper;
import android.content.*;
import android.graphics.*;
import android.view.*;
import java.util.*;
import java.io.*;

class Sheet extends View {
 static class Mark {
  String asset="";ArrayList<Float> press=new ArrayList<>();int color; float size; int tool;
  ArrayList<PointF> pts=new ArrayList<>();
  Path path=new Path();
  void add(float x,float y){if(pts.isEmpty())path.moveTo(x,y);else path.lineTo(x,y);press.add(1f);pts.add(new PointF(x,y));}
  void draw(Canvas c, Paint p){
   if(pts.isEmpty())return;
   p.setColor(color);p.setStrokeWidth(size);p.setStyle(Paint.Style.STROKE);
   p.setBlendMode(tool==2?BlendMode.CLEAR:BlendMode.SRC_OVER);
   if(tool==4&&pts.size()>1){for(int j=1;j<pts.size();j++){PointF a=pts.get(j-1),b=pts.get(j);p.setStrokeWidth(size*press.get(j));c.drawLine(a.x,a.y,b.x,b.y,p);}}else if(pts.size()==1){PointF a=pts.get(0);c.drawPoint(a.x,a.y,p);}else c.drawPath(path,p);
   p.setBlendMode(BlendMode.SRC_OVER);
  }
 }
 ArrayList<Mark> marks=new ArrayList<>(),redo=new ArrayList<>();
 Mark current;
 Bitmap ink,base;
 Paint pen=new Paint(3);
 int paper=1,format;float w=1000,h=1414,zoom=1,dx,dy,scale=1,left,top,dist,mx,my;
 int highlight=0xffffbc00; int tool,color=0xff193560,pointer=-1;
 float width=3;
 boolean stylus,gesture,dirty;
 Main host;
 int mode;
 final ArrayList<Mark> recent=new ArrayList<>();
 final Runnable tidy=()->flushLine();
 void forget(){removeCallbacks(tidy);recent.clear();}
 void queueLine(Mark m){
  removeCallbacks(tidy);
  if(mode<2||m.tool!=0&&m.tool!=4){forget();return;}
  if(!recent.isEmpty()){
   Mark last=recent.get(recent.size()-1);
   if(Math.abs(last.pts.get(last.pts.size()-1).y-m.pts.get(0).y)>80)recent.clear();
  }
  if(recent.size()>=192)recent.clear();recent.add(m);postDelayed(tidy,820);
 }
 void flushLine(){
  removeCallbacks(tidy);if(current!=null)return;
  if(host.open&&host.sheet==this&&mode>=2&&recent.size()>=3&&recent.size()<=marks.size()&&marks.subList(marks.size()-recent.size(),marks.size()).equals(recent))
   fitLetters(recent,mode,false);
  recent.clear();
 }
 boolean fitLetters(List<Mark> items,int level,boolean manual){
  int n=items.size();if(n<3||n>192)return false;
  float[][] boxes=new float[n][12];int total=0;
  for(int i=0;i<n;i++){
   Mark m=items.get(i);if(m.tool!=4&&m.tool!=0||m.pts.isEmpty())return false;
   total+=m.pts.size();if(total>30000)return false;
   float[] q=boxes[i];q[0]=q[1]=Float.MAX_VALUE;q[2]=q[3]=-Float.MAX_VALUE;double sum=0,weight=0;PointF prev=m.pts.get(0);
   for(PointF v:m.pts){
    q[0]=Math.min(q[0],v.x);q[1]=Math.min(q[1],v.y);q[2]=Math.max(q[2],v.x);q[3]=Math.max(q[3],v.y);
    double x=v.x-prev.x,y=v.y-prev.y;if(Math.abs(y)>Math.abs(x)){sum+=x*y;weight+=y*y;}prev=v;
   }q[4]=(float)(sum/(weight+.01));
  }
  if(!LetterFit.arrange(boxes,level))return false;
  HashMap<Mark,Mark> edited=new HashMap<>();
  for(int i=0;i<n;i++){
   float[] q=boxes[i];if(q[7]==0)continue;
   Mark m=items.get(i),copy=new Mark();copy.tool=m.tool;copy.size=m.size;copy.color=m.color;
   for(int j=0;j<m.pts.size();j++){
    PointF v=m.pts.get(j);float x=q[9]+(v.x-q[9])*q[11]+q[5]+(v.y-q[10])*q[8],y=q[10]+(v.y-q[10])*q[7]+q[6];
    copy.add(Math.max(0,Math.min(w,x)),Math.max(0,Math.min(h,y)));copy.press.set(j,m.press.get(j));
   }
   neaten(copy);if(level==3)neaten(copy);edited.put(m,copy);
  }
  checkpoint();for(int i=manual?0:marks.size()-n;i<marks.size();i++){Mark copy=edited.get(marks.get(i));if(copy!=null)marks.set(i,copy);}
  if(manual)selected=new ArrayList<>(edited.values());
  rebuild();changed();return true;
 }

 Sheet(Main a){super(a);host=a;mode=a.prefs.getInt("mode55",a.prefs.getBoolean("smooth54",false)?1:0);color=a.prefs.getInt("ink54",color);highlight=a.prefs.getInt("marker54",highlight);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);setBackgroundColor(0xffc8cfcc);}
 void reset(Bitmap b,byte[] data)throws IOException{
  forget();current=null;pointer=-1;selected.clear();back.clear();forward.clear();marks.clear();redo.clear();base=b;zoom=1;dx=dy=0;
  h=b==null?(format%2==1?707:1414):1000f*b.getHeight()/b.getWidth();
  if(data!=null){
   DataInputStream in=new DataInputStream(new ByteArrayInputStream(data));
   for(int i=in.readInt();i>0;i--){Mark m=new Mark();m.tool=in.readInt();m.color=in.readInt();m.size=in.readFloat();m.asset=in.readUTF();if(!m.asset.isEmpty()&&!m.asset.matches("[a-f0-9-]{36}[.]png"))throw new IOException();
    for(int n=in.readInt();n>0;n--){m.add(in.readFloat(),in.readFloat());m.press.set(m.pts.size()-1,in.readFloat());}marks.add(m);}
  }
  dirty=false;rebuild();
 }
 byte[] encode()throws IOException{return encode(marks);}
 static byte[] encode(java.util.List<Mark> marks)throws IOException{
  ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(raw);
  d.writeInt(marks.size());for(Mark m:marks){d.writeInt(m.tool);d.writeInt(m.color);d.writeFloat(m.size);d.writeUTF(m.asset);d.writeInt(m.pts.size());int j=0;for(PointF p:m.pts){d.writeFloat(p.x);d.writeFloat(p.y);d.writeFloat(m.press.get(j++));}}return raw.toByteArray();
 }
 void rebuild(){
  discard();
  if(ink!=null)ink.recycle();
  float ratio=Math.min(host.getSystemService(android.app.ActivityManager.class).getMemoryClass()<240?1.1f:1.6f,(float)Math.sqrt(3600000/(w*h)));
  ink=Bitmap.createBitmap(Math.max(1,(int)(w*ratio)),Math.max(1,(int)(h*ratio)),Bitmap.Config.ARGB_8888);
  Canvas c=surface();for(Mark m:marks)paintMark(c,m);invalidate();
 }
 Canvas surface(){Canvas c=new Canvas(ink);c.scale(ink.getWidth()/w,ink.getHeight()/h);return c;}
 ArrayList<Mark> selected=new ArrayList<>();
 ArrayDeque<ArrayList<Mark>> back=new ArrayDeque<>(),forward=new ArrayDeque<>();
 void checkpoint(){back.addLast(new ArrayList<>(marks));while(back.size()>30)back.removeFirst();forward.clear();}
 void history(boolean undo){
  ArrayDeque<ArrayList<Mark>> from=undo?back:forward,to=undo?forward:back;
  if(from.isEmpty()){host.msg("Riwayat kosong");return;}
  forget();selected.clear();to.addLast(marks);marks=from.removeLast();rebuild();changed();
 }
 boolean inside(PointF v,ArrayList<PointF> poly){
  boolean hit=false;for(int i=0,j=poly.size()-1;i<poly.size();j=i++){
   PointF a=poly.get(i),b=poly.get(j);
   if((a.y>v.y)!=(b.y>v.y)&&v.x<(b.x-a.x)*(v.y-a.y)/(b.y-a.y)+a.x)hit=!hit;
  }return hit;
 }
 RectF bounds(){RectF b=new RectF(Float.MAX_VALUE,Float.MAX_VALUE,-Float.MAX_VALUE,-Float.MAX_VALUE);
 for(Mark m:selected)for(PointF p:m.pts)b.union(p.x,p.y);return b;}
 void choose(){
  if(selected.isEmpty()){host.msg("Lingkari tulisan atau gambar dahulu");return;}
  host.panel().setTitle("Seleksi · "+selected.size()).setItems(new String[]{"Geser dengan pena","Perbesar","Perkecil","Putar 15°","Salin","Duplikat","Hapus","Ubah warna tinta","Potong","Rapikan pilihan"},(d,i)->{
   if(!host.open||host.sheet!=this||selected.isEmpty())return;
   if(i==9){forget();if(!fitLetters(selected,mode==3?3:2,true))host.msg("Pilih minimal tiga bentuk huruf dalam satu baris");return;}
   if(i==0){tool=3;host.msg("Seret dari dalam bingkai");return;}
   if(i==4||i==8){host.clip=new ArrayList<>(selected);host.msg("Disalin ke papan Victor");if(i==4)return;}
   transform(i,24,24);
  }).show();
 }
 void transform(int op,float x,float y){
  checkpoint();RectF r=bounds();ArrayList<Mark> next=new ArrayList<>();
  Matrix mat=new Matrix();if(op==1||op==2)mat.setScale(op==1?1.15f:.87f,op==1?1.15f:.87f,r.centerX(),r.centerY());
  if(op==3)mat.setRotate(15,r.centerX(),r.centerY());if(op==5||op==0)mat.setTranslate(x,y);
  for(Mark m:selected){
   if(op==6||op==8){marks.remove(m);continue;}
   Mark a=new Mark();a.size=m.size;a.tool=m.tool;a.color=op==7?color:m.color;a.asset=m.asset;
   for(int k=0;k<m.pts.size();k++){PointF p=m.pts.get(k);float[] v={p.x,p.y};mat.mapPoints(v);a.add(v[0],v[1]);a.press.set(k,m.press.get(k));}
   if(op==5)marks.add(a);else marks.set(marks.indexOf(m),a);next.add(a);
  }
  selected=next;rebuild();changed();
 }
 boolean moving;float sx,sy,pressure=1;
 void insert(String asset,float aspect){
  Mark m=new Mark();m.tool=5;m.asset=asset;m.size=1;float ww=Math.min(580,h*.6f/aspect),hh=ww*aspect;
  float x=Math.max(0,Math.min(w-ww,(getWidth()/2f-left)/scale-ww/2)),y=Math.max(0,Math.min(h-hh,(getHeight()/2f-top)/scale-hh/2));
  m.add(x,y);m.add(x+ww,y);m.add(x,y+hh);m.add(x+ww,y+hh);checkpoint();marks.add(m);selected.clear();selected.add(m);tool=3;rebuild();changed();host.msg("Seret gambar atau ketuk untuk mengatur");
 }
 void paintMark(Canvas c,Mark m){
  if(m.tool!=5){m.draw(c,pen);return;}drawPicture(host,c,m);} static void drawPicture(Main host,Canvas c,Mark m){
  try{File tmp=Device.temp(host,new File(host.getFilesDir(),m.asset));Bitmap pic;
   try{BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeFile(tmp.getPath(),opt);
   if(opt.outWidth<1||opt.outHeight<1||opt.outWidth>1600||opt.outHeight>1600)throw new IOException();pic=BitmapFactory.decodeFile(tmp.getPath());}finally{tmp.delete();}if(pic==null)throw new IOException();
   Matrix mat=new Matrix();float[] dest=new float[6];for(int j=0;j<3;j++){dest[2*j]=m.pts.get(j).x;dest[2*j+1]=m.pts.get(j).y;}
   mat.setPolyToPoly(new float[]{0,0,pic.getWidth(),0,0,pic.getHeight()},0,dest,0,3);c.drawBitmap(pic,mat,new Paint(Paint.FILTER_BITMAP_FLAG));pic.recycle();
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 boolean fullErase;
 void adaptInk(){if(base==null&&paper==7&&color==0xff193560)color=0xfff0f4ef;else if(paper!=7&&color==0xfff0f4ef)color=0xff193560;}
 void changed(){dirty=true;host.schedule();}
 // Keep the inexpensive page bitmap for moving gestures. At rest, rasterize
 // only the visible ink from original samples, on the device pixel grid.
 final Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
 static final java.util.concurrent.ExecutorService raster=java.util.concurrent.Executors.newSingleThreadExecutor();
 volatile int revision;
 Bitmap crisp;
 int px,py,pw,ph;
 float renderedScale,renderedLeft,renderedTop;
 boolean waiting;
 void discard(){
  revision++;removeCallbacks(refine);waiting=false;crisp=null;
 }
 protected void onDetachedFromWindow(){discard();super.onDetachedFromWindow();}
 void content(Canvas c){
  if(base!=null){c.drawColor(Color.WHITE);c.drawBitmap(base,null,new RectF(0,0,w,h),filter);}
  else Paper.draw(c,paper,w,h,false);
 }
 void page(Canvas c){
  content(c);c.drawBitmap(ink,null,new RectF(0,0,w,h),filter);
 }
 void display(Canvas c){
  int x=Math.max(0,(int)Math.floor(left)),y=Math.max(0,(int)Math.floor(top));
  int width=Math.min(getWidth(),(int)Math.ceil(left+scale*w))-x;
  int height=Math.min(getHeight(),(int)Math.ceil(top+scale*h))-y;
  if(scale!=renderedScale||left!=renderedLeft||top!=renderedTop||width!=pw||height!=ph){
   discard();renderedScale=scale;renderedLeft=left;renderedTop=top;px=x;py=y;pw=width;ph=height;
  }
  if(crisp!=null){
   content(c);c.save();c.scale(1/scale,1/scale);c.translate(-left,-top);c.drawBitmap(crisp,px,py,null);c.restore();
  }else{
   page(c);
   if(!waiting&&current==null&&!marks.isEmpty()&&width>0&&height>0){
    waiting=true;postDelayed(refine,150);
   }
  }
 }
 final Runnable refine=()->{
  if(current!=null||!isAttachedToWindow()){waiting=false;return;}
  final int token=revision,width=pw,height=ph;
  final float z=scale,tx=left-px,ty=top-py;
  long budget=Runtime.getRuntime().maxMemory()<240L*1024*1024?2200000L:4200000L;
  if((long)width*height>budget||width>8192||height>8192)return;
  final ArrayList<Mark> snapshot=new ArrayList<>(marks);
  raster.execute(()->{
   if(token!=revision)return;
   Bitmap target=null,scratch=null;
   try{
    target=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
    Canvas canvas=new Canvas(target);Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    brush.setStrokeCap(Paint.Cap.ROUND);brush.setStrokeJoin(Paint.Join.ROUND);
    boolean twice=z<1.25f&&width<=4096;
    for(Mark m:snapshot)if(m.tool==5){twice=false;break;}
    if(!twice){
     canvas.translate(tx,ty);canvas.scale(z,z);
     for(Mark m:snapshot){if(token!=revision)return;if(m.tool==5)drawPicture(host,canvas,m);else m.draw(canvas,brush);}
    }else{
     // 2x sampling in bounded strips, with a one-pixel overlap for the edges.
     int rows=Math.max(32,Math.min(height,200000/width));
     scratch=Bitmap.createBitmap(width*2,(rows+2)*2,Bitmap.Config.ARGB_8888);
     Paint down=new Paint(Paint.FILTER_BITMAP_FLAG);
     float[] lo=new float[snapshot.size()],hi=new float[lo.length];int i=0;
     for(Mark m:snapshot){
      float min=Float.MAX_VALUE,max=-Float.MAX_VALUE;
      for(PointF p:m.pts){min=Math.min(min,p.y);max=Math.max(max,p.y);}
      lo[i]=ty+z*(min-2*m.size)-2;hi[i++]=ty+z*(max+2*m.size)+2;
     }
     for(int row=0;row<height;row+=rows){
      if(token!=revision)return;
      scratch.eraseColor(Color.TRANSPARENT);Canvas part=new Canvas(scratch);
      part.scale(2,2);part.translate(tx,ty-row+1);part.scale(z,z);
      int n=Math.min(rows,height-row);
      for(i=0;i<lo.length;i++)if(hi[i]>=row&&lo[i]<row+n)snapshot.get(i).draw(part,brush);
      canvas.drawBitmap(scratch,new Rect(0,2,width*2,2+n*2),new Rect(0,row,width,row+n),down);
     }
    }
    final Bitmap complete=target;
    host.runOnUiThread(()->{if(token==revision&&isAttachedToWindow()){crisp=complete;invalidate();}else complete.recycle();});
    target=null;
   }catch(RuntimeException|OutOfMemoryError ignored){/* use filtered page bitmap */}
   finally{if(scratch!=null)scratch.recycle();if(target!=null)target.recycle();}
  });
 };
 protected void onDraw(Canvas c){
  if(ink==null)return;
  scale=(host.ui.wide?Math.min(getWidth()/w,getHeight()/h):getWidth()/w)*zoom;
  dx=Math.min(0,Math.max(getWidth()-scale*w,dx));dy=Math.min(0,Math.max(Math.min(0,getHeight()-scale*h)-getHeight()*.40f,dy));
  left=Math.max(0,(getWidth()-scale*w)/2)+dx;top=Math.max(0,(getHeight()-scale*h)/2)+dy;
  c.translate(left,top);c.scale(scale,scale);c.clipRect(0,0,w,h);display(c);if(smoothing(current))current.draw(c,pen);
  pen.setColor(0xff038668);pen.setStrokeWidth(2/scale);pen.setStyle(Paint.Style.STROKE);if(!selected.isEmpty())c.drawRect(bounds(),pen);if(current!=null&&tool==3)c.drawPath(current.path,pen);
  if(current!=null&&current.tool==2){PointF p=current.pts.get(current.pts.size()-1);pen.setStyle(Paint.Style.STROKE);pen.setColor(0xff527065);pen.setStrokeWidth(1.6f);c.drawCircle(p.x,p.y,current.size/2,pen);}
 }
 void eraseStroke(){
  HashSet<Mark> hits=new HashSet<>();float radius=current.size/2;
  RectF area=new RectF();current.path.computeBounds(area,true);area.inset(-radius,-radius);
  for(Mark m:marks){
   if(m.tool==2||m.tool==5)continue;
   for(PointF pt:m.pts){if(!area.contains(pt.x,pt.y))continue;
    PointF prev=current.pts.get(0);
    for(PointF q:current.pts){
     float x=q.x-prev.x,y=q.y-prev.y;
     float k=Math.max(0,Math.min(1,((pt.x-prev.x)*x+(pt.y-prev.y)*y)/Math.max(.001f,x*x+y*y)));
     if(Math.hypot(pt.x-prev.x-k*x,pt.y-prev.y-k*y)<radius+m.size/2){hits.add(m);break;}prev=q;
    }if(hits.contains(m))break;
   }
  }
  if(!hits.isEmpty()){checkpoint();marks.removeAll(hits);rebuild();changed();}
 }
 boolean smoothing(Mark m){return mode==1&&m!=null&&(m.tool==0||m.tool==4);}
 static void neaten(Mark m){
  if(m.pts.size()<3)return;
  for(int pass=0;pass<2;pass++){
   float px=m.pts.get(0).x,py=m.pts.get(0).y;
   for(int i=1;i<m.pts.size()-1;i++){
    PointF p=m.pts.get(i),next=m.pts.get(i+1);
    float x=p.x-px,y=p.y-py,u=next.x-p.x,v=next.y-p.y;
    px=p.x;py=p.y;
    float a=(float)Math.sqrt(x*x+y*y),b=(float)Math.sqrt(u*u+v*v);
    if(a>.001f&&b>.001f&&x*u+y*v>0){
     float k=Math.min(.48f,2f/(a+b));
     p.x+=k*(a*u-b*x)/(a+b);p.y+=k*(a*v-b*y)/(a+b);
    }
   }
  }
  m.path.rewind();m.path.moveTo(m.pts.get(0).x,m.pts.get(0).y);
  for(int i=1;i<m.pts.size();i++){PointF p=m.pts.get(i);m.path.lineTo(p.x,p.y);}
 }
 void finish(){
  if(current!=null&&current.tool==3){
    if(moving){PointF p=current.pts.get(current.pts.size()-1);if(Math.hypot(p.x-sx,p.y-sy)<5)choose();else transform(0,p.x-sx,p.y-sy);}
    else{selected.clear();for(Mark m:marks){if(m.tool==2)continue;for(PointF p:m.pts)if(inside(p,current.pts)){selected.add(m);break;}}choose();}
    current=null;moving=false;invalidate();
  }else if(current!=null&&current.tool==2&&fullErase){eraseStroke();current=null;invalidate();}else if(current!=null){if(smoothing(current)){neaten(current);current.draw(surface(),pen);}checkpoint();marks.add(current);queueLine(current);redo.clear();current=null;changed();invalidate();}
  pointer=-1;
 }
 void point(float x,float y){
  if(waiting||crisp!=null)discard();
  float a=(x-left)/scale,b=(y-top)/scale;
  Mark m=current;if(m.tool==3){if(m.pts.isEmpty()){sx=a;sy=b;moving=!selected.isEmpty()&&bounds().contains(a,b);}m.add(a,b);return;}
  if(m.tool==2&&fullErase){m.add(a,b);return;}
  if(smoothing(m)){
   if(!m.pts.isEmpty()){PointF p=m.pts.get(m.pts.size()-1);if(Math.hypot(a-p.x,b-p.y)<.3)return;}
   m.add(a,b);m.press.set(m.pts.size()-1,pressure);return;
  }
  if(m.pts.isEmpty()){m.add(a,b);m.draw(surface(),pen);}
  else {PointF p=m.pts.get(m.pts.size()-1);if(Math.hypot(a-p.x,b-p.y)<.3)return;
   pen.setStyle(Paint.Style.STROKE);pen.setColor(m.color);pen.setStrokeWidth(m.size*(m.tool==4?pressure:1));pen.setBlendMode(m.tool==2?BlendMode.CLEAR:BlendMode.SRC_OVER);surface().drawLine(p.x,p.y,a,b,pen);pen.setBlendMode(BlendMode.SRC_OVER);m.add(a,b);m.press.set(m.pts.size()-1,pressure);}
 }
 long blockUntil;boolean penDown,ignoreFingers;
 int palm(){return host.prefs.getInt("palm5",0);}
 boolean isPen(MotionEvent e,int i){int t=e.getToolType(i);return t==MotionEvent.TOOL_TYPE_STYLUS||t==MotionEvent.TOOL_TYPE_ERASER;}
 public boolean onHoverEvent(MotionEvent e){
  if(isPen(e,0)&&palm()!=3){blockUntil=android.os.SystemClock.uptimeMillis()+350;return true;}return super.onHoverEvent(e);
 }
 boolean skipFinger(MotionEvent e){
  if(palm()==3||e.getToolType(0)!=MotionEvent.TOOL_TYPE_FINGER)return false;
  return penDown||android.os.SystemClock.uptimeMillis()<blockUntil;
 }
 public boolean onTouchEvent(MotionEvent e){
  if(ink==null)return true;
  pressure=e.getToolType(0)==MotionEvent.TOOL_TYPE_STYLUS?.25f+1.9f*Math.min(1,e.getPressure()):1;
  int act=e.getActionMasked(),count=e.getPointerCount();
  int at=e.getActionIndex();long now=android.os.SystemClock.uptimeMillis();
  if(act==MotionEvent.ACTION_CANCEL){if(!penDown&&current!=null){current=null;pointer=-1;rebuild();invalidate();}else finish();gesture=false;penDown=false;ignoreFingers=false;return true;}
  if(act==MotionEvent.ACTION_DOWN){ignoreFingers=false;penDown=false;}
  if((act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_POINTER_DOWN)&&isPen(e,at)){
   if(current!=null){if(!penDown&&palm()!=3){current=null;pointer=-1;rebuild();}else finish();}
   gesture=false;dist=0;mx=e.getX(at);my=e.getY(at);
   if(mx<left||my<top||mx>left+scale*w||my>top+scale*h){ignoreFingers=true;return true;}
   if(palm()==0&&!stylus){stylus=true;host.prefs.edit().putBoolean("stylus",true).apply();}
   penDown=true;ignoreFingers=true;pointer=e.getPointerId(at);
   int which=e.getToolType(at)==MotionEvent.TOOL_TYPE_ERASER||(e.getButtonState()&MotionEvent.BUTTON_STYLUS_PRIMARY)!=0?2:tool;
   if(which!=3)selected.clear();current=new Mark();current.tool=which;current.size=which==2?width*7:which==1?width*5:width;
   current.color=which==1?((highlight&0xffffff)|0x68000000):color;
   pressure=.25f+1.9f*Math.min(1,e.getPressure(at));point(mx,my);invalidate();return true;
  }
  if(penDown){
   int pi=e.findPointerIndex(pointer);
   if(act==MotionEvent.ACTION_MOVE&&pi>=0&&current!=null){
    for(int j=0;j<e.getHistorySize();j++){pressure=.25f+1.9f*Math.min(1,e.getHistoricalPressure(pi,j));point(e.getHistoricalX(pi,j),e.getHistoricalY(pi,j));}
    pressure=.25f+1.9f*Math.min(1,e.getPressure(pi));point(e.getX(pi),e.getY(pi));invalidate();
   }
   if(pi<0||act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP&&pi==at){
    if(pi>=0&&current!=null){pressure=.25f+1.9f*Math.min(1,e.getPressure(pi));point(e.getX(pi),e.getY(pi));}
    finish();penDown=false;blockUntil=now+350;
   }return true;
  }
  if(ignoreFingers||skipFinger(e)||palm()==2&&e.getToolType(0)==MotionEvent.TOOL_TYPE_FINGER)return true;
  if(palm()!=3&&act==MotionEvent.ACTION_DOWN&&e.getToolType(0)==MotionEvent.TOOL_TYPE_FINGER&&e.getTouchMajor()>host.dp(palm()==1?26:43)){ignoreFingers=true;return true;}
  if(act==MotionEvent.ACTION_DOWN){
   gesture=false;dist=0;mx=e.getX();my=e.getY();
   if(stylus&&e.getToolType(0)==MotionEvent.TOOL_TYPE_FINGER){gesture=true;return true;}
   if(mx<left||my<top||mx>left+scale*w||my>top+scale*h){gesture=true;return true;}if(tool!=3)selected.clear();pointer=e.getPointerId(0);current=new Mark();current.tool=tool;current.size=tool==2?width*7:tool==1?width*5:width;
   current.color=tool==1?((highlight&0xffffff)|0x68000000):color;point(mx,my);invalidate();return true;
  }
  if(count>1&&current!=null&&e.getToolType(Math.max(0,e.findPointerIndex(pointer)))==MotionEvent.TOOL_TYPE_STYLUS){
   if(act==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(e.getActionIndex())==pointer)finish();
   else if(act==MotionEvent.ACTION_MOVE){int i=e.findPointerIndex(pointer);if(i>=0){point(e.getX(i),e.getY(i));invalidate();}}return true;
  }
  if(act==MotionEvent.ACTION_POINTER_DOWN){
   if(current!=null&&current.pts.size()<3){current=null;pointer=-1;rebuild();}else finish();
   gesture=true;dist=0;
  }
  if(gesture){
   float x=e.getX(),y=e.getY();
   if(count>=2){
    float d=(float)Math.hypot(x-e.getX(1),y-e.getY(1));x=(x+e.getX(1))/2;y=(y+e.getY(1))/2;
    if(dist>0&&act==MotionEvent.ACTION_MOVE){float z=Math.max(1,Math.min(5,zoom*d/dist));float factor=scale*z/zoom;dx=x-(mx-left)*z/zoom-Math.max(0,(getWidth()-w*factor)/2);dy=y-(my-top)*z/zoom-Math.max(0,(getHeight()-factor*h)/2);zoom=z;host.ui.showZoom(z);}
    dist=d;
   }else if(stylus&&dist==0&&act==MotionEvent.ACTION_MOVE){dx+=x-mx;dy+=y-my;}
   mx=x;my=y;invalidate();return true;
  }
  if(current!=null&&act==MotionEvent.ACTION_MOVE){for(int j=0;j<e.getHistorySize();j++)point(e.getHistoricalX(j),e.getHistoricalY(j));point(e.getX(),e.getY());invalidate();}
  if(act==MotionEvent.ACTION_UP){if(current!=null)point(e.getX(),e.getY());finish();}return true;
 }
}
