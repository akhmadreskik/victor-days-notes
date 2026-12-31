package id.victordays.paper;
import android.graphics.*;
import android.content.*;
import android.view.*;
final class Paper extends View{
 static final String[] names={"HVS putih","Bergaris","Kotak","Titik","Cornell","Krem","Isometrik","Gelap","Garis rapat","Garis lebar","Kotak besar","Grafik","Teknik","Harian","Mingguan","Bulanan","Rapat","Laboratorium","Reaksi","Partitur"};
 int kind;Paper(Context a,int n){super(a);kind=n;setContentDescription(names[n]);}
 protected void onDraw(Canvas c){c.save();c.scale(getWidth()/650f,getHeight()/480f);draw(c,kind,650,480,true);c.restore();}
 static void draw(Canvas c,int n,float w,float h,boolean mini){
  Paint p=new Paint(3);p.setColor(n==7?0xff202831:n==5?0xfffff5dc:Color.WHITE);c.drawRect(0,0,w,h,p);
  if(n==0||n==5)return;
  p.setColor(n==7?0xff899598:mini?0xff91a4b3:0xffc4d0d6);p.setStrokeWidth(mini?4:1.3f);
  int step=n==8?29:n==9||n==10?58:n==11?20:n==12?25:40;
  float margin=mini?0:30;
  if(n==3||n==7){
   for(int y=40;y<h;y+=40)for(int x=40;x<w;x+=40)c.drawCircle(x,y,mini?4:1.8f,p);return;
  }
  if(n==6){c.save();c.clipRect(0,0,w,h);for(int y=(int)(-w);y<h+w;y+=44){c.drawLine(0,y,w,y+.577f*w,p);c.drawLine(0,y,w,y-.577f*w,p);}
   for(int x=0;x<w;x+=38)c.drawLine(x,0,x,h,p);c.restore();return;}
  if(n==19){for(int y=50;y<h-76;y+=160)for(int j=0;j<5;j++)c.drawLine(margin,y+j*16,w-margin,y+j*16,p);return;}
  if(n==14||n==15){int rows=n==14?7:6;
   for(int j=0;j<=rows;j++){float y=60+j*(h-90)/rows;c.drawLine(margin,y,w-margin,y,p);}
   for(int j=0;j<=7;j++){float x=margin+(w-2*margin)*j/7;c.drawLine(x,60,x,h-30,p);if(n==14&&j==0)j=6;}return;}
  if(n==4){c.drawLine(w*.28f,0,w*.28f,h*.8f,p);c.drawLine(0,h*.8f,w,h*.8f,p);}
  if(n>=13){
   p.setTextSize(mini?40:26);p.setColor(0xff566d72);
   c.drawText(new String[]{"Agenda harian","","","Rapat","Praktikum","Mekanisme reaksi"}[n-13],32,50,p);
   p.setColor(0xffbfcbd0);if(n==17||n==16)c.drawLine(w*.5f,85,w*.5f,h,p);
   if(n==18){for(int y=100;y<h;y+=250)c.drawLine(25,y,w-25,y,p);return;}
  }
  if(n==2||n>=10&&n<=12)for(int x=step;x<w-margin;x+=step)c.drawLine(x,margin,x,h-margin,p);
  for(int y=mini?step:step*2;y<h-margin;y+=step){
   if(n==11||n==12)p.setStrokeWidth(y%(5*step)==0?3:1);
   c.drawLine(margin,y,w-margin,y,p);
   if(n==13&&!mini){p.setStyle(Paint.Style.STROKE);c.drawRect(34,y-26,51,y-9,p);}
  }
 }
}
