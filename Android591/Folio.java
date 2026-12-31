package id.victordays.paper;
import android.graphics.*;
import android.view.*;
import android.content.*;
import android.text.*;
import java.util.Random;

final class Folio extends View{
 int design;String title;
 static final String[] motifs={"Molekul","Sirkuit","Atom","Herbarium","Kompas","Laboratorium","Orbit","Pegunungan","Gelombang","Surya","Geometri","Klasik","Rasi bintang"};
 static final int[] dyes={0xff0d4736,0xff172f53,0xff6b202b,0xff45512f,0xff865028,0xffeee1bb,0xff593524,0xff173c34,0xff344363,0xff7c3a38,0xff63577c,0xff512a21,0xff132533};
 static String name(int i){return motifs[i%13]+" · "+new String[]{"Asli","Giok","Grafit","Anggur"}[i/13];}
 Folio(Context a,int i,String s){super(a);design=i;title=s;setContentDescription(s);}
 protected void onDraw(Canvas c){drawCover(c,getWidth(),getHeight(),design,title);}
 static void drawCover(Canvas c,int w,int h,int design,String text){
  int i=design%13,variant=design/13;
  c.save();float fit=Math.min(w/200f,h/254f);c.translate((w-200*fit)/2,(h-254*fit)/2);c.scale(fit,fit);
  Paint p=new Paint(3);int dye=variant==0?dyes[i]:new int[]{0,0xff105044,0xff28313a,0xff572735}[variant];
  boolean light=variant==0&&i==5;
  int gold=light?0xff40341e:variant==2?0xffdde7ea:0xfff3d18c;
  Path path=new Path();path.addRoundRect(new RectF(1,1,199,249),9,9,Path.Direction.CW);
  p.setColor(0xffbfa77b);c.drawRoundRect(2,5,198,252,9,9,p);c.clipPath(path);c.drawColor(dye);
  Random r=new Random(380+i);
  p.setStrokeWidth(.58f);
  for(int k=0;k<250;k++){p.setColor((r.nextInt(28)<<24)|0xffffff);c.drawLine(0,k,200,k,p);c.drawLine(k,0,k,250,p);}
  p.setShader(new LinearGradient(0,0,200,180,0x25ffffff,0x55000000,Shader.TileMode.CLAMP));c.drawRect(0,0,200,250,p);p.setShader(null);
  p.setColor(gold);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f);
  c.drawRoundRect(13,9,190,239,5,5,p);
  if(i!=1&&i!=8)c.drawRect(16,12,187,236,p);
  c.save();c.translate(100,146);
  switch(i){
   case 0:{for(int j=0;j<6;j++){c.drawLine(0,-36,31.18f,-18,p);c.drawLine(0,-36,0,-56,p);c.drawCircle(0,-57,4,p);c.drawCircle(0,-36,3,p);c.rotate(60);}break;}
   case 2:case 6:{
    if(i==6){c.drawCircle(0,0,51,p);c.drawLine(0,51,0,67,p);c.drawLine(-24,67,24,67,p);}
    for(int k=0;k<3;k++){c.drawOval(-65,-21,65,21,p);p.setStyle(Paint.Style.FILL);c.drawCircle(65,0,3,p);p.setStyle(Paint.Style.STROKE);c.rotate(60);}
    p.setStyle(Paint.Style.FILL);c.drawCircle(0,0,9,p);break;}
   case 1:{for(int j=-2;j<=2;j++){float x=j*17,y=x*.55f;c.drawLine(x,-42,x,y,p);c.drawLine(x,y,x+16,y+16,p);c.drawLine(x+16,y+16,x+16,48,p);c.drawCircle(x,-45,3,p);c.drawCircle(x+16,51,3,p);}break;}
   case 8:{
    p.setAlpha(165);for(int y=-38;y<155;y+=6){Path q=new Path();q.moveTo(-112,y+18);q.cubicTo(-5,y-78,-19,y+87,115,y-36+(float)Math.sin(y*.05)*22);c.drawPath(q,p);}break;}
   case 3:{c.drawLine(-51,0,51,0,p);for(int j=-2;j<=2;j++){c.drawLine(0,0,j*20,40-Math.abs(j)*5,p);c.drawLine(j*10,18,j*14+6,39,p);c.save();c.rotate(j*31);c.drawOval(-9,-57,9,-17,p);c.drawLine(0,-16,0,-50,p);c.restore();}break;}
   case 4:{c.drawCircle(0,0,48,p);c.drawCircle(0,0,44,p);for(int j=0;j<8;j++){c.drawLine(0,-57,8,0,p);c.drawLine(0,-57,-8,0,p);c.rotate(45);}break;}
   case 5:{for(int k=-1;k<2;k++){c.save();c.translate(k*43,0);c.scale(.76f,k==0?1:.7f);
    Path q=new Path();q.moveTo(-12,-60);q.lineTo(12,-60);q.lineTo(12,-9);q.lineTo(35,42);q.lineTo(-35,42);q.lineTo(-12,-9);q.close();c.drawPath(q,p);c.drawLine(-24,21,24,21,p);for(int m=0;m<5;m++)c.drawCircle(r.nextInt(24)-12,12-r.nextInt(20),2,p);c.restore();}break;}
   case 7:{for(int row=0;row<6;row++){float last=0;for(int x=-90;x<90;x+=3){float y=(float)(Math.abs(x+16*Math.sin(row))*0.85+r.nextInt(9)-61+row*15);if(x>-90)c.drawLine(x-3,last,x,y,p);last=y;}}break;}
   case 9:{c.drawCircle(0,0,27,p);for(int k=0;k<48;k++){c.drawLine(0,33,0,k%2==0?69:54,p);c.rotate(7.5f);}break;}
   case 10:{for(int k=0;k<18;k++){c.drawRect(-43,-43,43,43,p);c.rotate(5);}break;}
   case 11:{for(int k=0;k<3;k++){c.drawRect(-67+k*4,-42+k*4,67-k*4,42-k*4,p);}c.rotate(45);c.drawRect(-13,-13,13,13,p);break;}
   default:{float x=0,y=0;for(int k=0;k<25;k++){float nx=r.nextInt(124)-62,ny=r.nextInt(130)-65;c.drawCircle(nx,ny,1.8f,p);if(Math.hypot(x-nx,y-ny)<60)c.drawLine(x,y,nx,ny,p);x=nx;y=ny;}}
  }
  c.restore();p.reset();p.setAntiAlias(true);p.setStyle(Paint.Style.FILL);
  p.setShader(new LinearGradient(0,0,19,0,new int[]{0x88000000,0x20ffffff,0x77000000,0},new float[]{0,.34f,.71f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,19,250,p);p.setShader(null);
  if(i%3==0||i==4){p.setColor(0xcc080a09);c.drawRect(175,0,183,250,p);p.setColor(0x443a4844);c.drawRect(176,0,178,250,p);}
  TextPaint t=new TextPaint(3);t.setColor(light?gold:0xffffedc8);t.setTypeface(Typeface.create("serif",1));t.setTextSize(21);t.setTextAlign(Paint.Align.CENTER);
  while(t.measureText(text)>145&&t.getTextSize()>14)t.setTextSize(t.getTextSize()-1);
  c.drawText(TextUtils.ellipsize(text,t,145,TextUtils.TruncateAt.END).toString(),99,55,t);
  p.setColor(gold);c.drawRect(62,69,138,70,p);c.drawCircle(100,69,3,p);c.restore();
 }
}
