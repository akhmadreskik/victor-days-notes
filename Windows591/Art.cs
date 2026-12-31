using System;
using System.IO;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Input;
using Microsoft.Win32;
using System.Security.Cryptography;
using System.Collections.Generic;
using System.Windows.Threading;
class Cover:FrameworkElement{
 public Book Book;public int Design;
 public Cover(Book b,double w,int design=-1){Book=b;Design=design<0?b.Cover:design;Width=w;Height=w*1.27;SnapsToDevicePixels=true;}
 public static string[] colors={"0D4736","172F53","6B202B","45512F","865028","35454C","28334D","693C27","37485E","5D3346","412D4A","4F3321","172331"};
 protected override void OnRender(DrawingContext d){
  double z=ActualWidth/200;d.PushTransform(new ScaleTransform(z,z));
  int n=Design%13,k=Design/13;
  Color col=(Color)ColorConverter.ConvertFromString("#"+(k==0?colors[n]:new[]{"","115544","303B40","601D31"}[k]));
  var fill=new LinearGradientBrush(col,Color.FromRgb((byte)(col.R*.53),(byte)(col.G*.53),(byte)(col.B*.53)),46);
  var g=new SolidColorBrush(k==2?Color.FromRgb(214,227,232):Color.FromRgb(233,199,128));var p=new Pen(g,1.25);
  d.DrawRoundedRectangle(fill,new Pen(new SolidColorBrush(Color.FromArgb(95,210,190,136)),1),new Rect(1,1,197,251),7,7);
  var grain=new Pen(new SolidColorBrush(Color.FromArgb(12,255,244,208)),.65);
  for(int j=3;j<250;j+=2){d.DrawLine(grain,new Point(1,j),new Point(198,j));if(j<198)d.DrawLine(grain,new Point(j,2),new Point(j,251));}
  d.DrawRoundedRectangle(new LinearGradientBrush(Color.FromRgb(8,14,13),col,0),null,new Rect(1,1,14,250),4,4);
  foreach(int y in new[]{20,25,220,225})d.DrawLine(p,new Point(2,y),new Point(14,y));
  d.DrawRoundedRectangle(null,p,new Rect(20,8,170,235),4,4);
  d.DrawRectangle(null,new Pen(g,.6),new Rect(23,11,164,229));
  foreach(int x in new[]{24,186})foreach(int y in new[]{12,239})d.DrawEllipse(g,null,new Point(x,y),2.6,2.6);
  var title=new FormattedText(string.IsNullOrWhiteSpace(Book.Name)?"VICTOR":Book.Name.ToUpperInvariant(),System.Globalization.CultureInfo.InvariantCulture,FlowDirection.LeftToRight,new Typeface("Georgia"),Book.Name.Length>14?15:19,g,1){MaxTextWidth=154,MaxLineCount=2,TextAlignment=TextAlignment.Center,Trimming=TextTrimming.CharacterEllipsis};
  d.DrawText(title,new Point(28,48));d.PushTransform(new TranslateTransform(105,158));
  void L(double x,double y,double a,double b)=>d.DrawLine(p,new Point(x,y),new Point(a,b));
  void C(double x,double y,double r)=>d.DrawEllipse(null,p,new Point(x,y),r,r);
  d.PushTransform(new RotateTransform(n>4?22:0));if(n==0||n==5){for(int i=0;i<6;i++){L(0,-36,31.18,-18);L(0,-36,0,-56);C(0,-57,4);C(0,-36,3);d.PushTransform(new RotateTransform(60));}for(int i=0;i<6;i++)d.Pop();if(n==5)C(0,0,19);}
  else if(n==1||n==8){for(int i=-2;i<=2;i++){double x=i*17;L(x,-42,x,x*.55);L(x,x*.55,x+16,x*.55+16);L(x+16,x*.55+16,x+16,48);C(x,-45,3);C(x+16,51,3);}}
  else if(n==3||n==7){L(0,0,0,-38);L(-51,0,51,0);for(int i=-2;i<=2;i++){L(0,0,i*20,40-Math.Abs(i)*5);L(i*10,18,i*14+6,39);d.PushTransform(new RotateTransform(i*31));d.DrawEllipse(null,p,new Point(0,-37),9,20);L(0,-16,0,-50);d.Pop();}}
  else if(n==2||n==6){for(int i=0;i<3;i++){d.DrawEllipse(null,p,new Point(),56,18);d.DrawEllipse(g,null,new Point(56,0),3,3);d.PushTransform(new RotateTransform(60));}for(int i=0;i<3;i++)d.Pop();C(0,0,6);}
  else if(n==9){for(int i=0;i<18;i++){L(0,-26,0,-58);d.PushTransform(new RotateTransform(20));}for(int i=0;i<18;i++)d.Pop();C(0,0,20);}
  else if(n==10){for(int i=0;i<12;i++){d.DrawRectangle(null,p,new Rect(-37,-37,74,74));d.PushTransform(new RotateTransform(7.5));}for(int i=0;i<12;i++)d.Pop();}
  else if(n==11){for(int j=0;j<3;j++)d.DrawRectangle(null,p,new Rect(-57+j*5,-37+j*5,114-j*10,74-j*10));C(0,0,12);}
  else if(n==12){var r=new Random(45);double x=0,y=0;for(int j=0;j<13;j++){int a=r.Next(-54,55),b=r.Next(-54,55);C(a,b,3);L(x,y,a,b);x=a;y=b;}}
  else{C(0,0,48);C(0,0,44);for(int i=0;i<8;i++){L(0,-57,8,0);L(0,-57,-8,0);d.PushTransform(new RotateTransform(45));}for(int i=0;i<8;i++)d.Pop();}
  d.Pop();d.Pop();d.Pop();
 }
}
class Mini:FrameworkElement{
 Leaf leaf;
 public Mini(Leaf p,double w,double h){leaf=p;Width=w;Height=h;ClipToBounds=true;}
 protected override void OnRender(DrawingContext d){
  d.DrawRoundedRectangle(leaf.Paper==7?Brushes.DarkSlateGray:Brushes.FloralWhite,null,new Rect(0,0,Width,Height),4,4);
  if(leaf.Locked){d.DrawText(new FormattedText("Android",System.Globalization.CultureInfo.InvariantCulture,FlowDirection.LeftToRight,new Typeface("Segoe UI"),12,Brushes.SlateGray,1),new Point(12,20));return;}
  d.PushTransform(new ScaleTransform(Width/1000,Width/1000));
  Pad.DrawPaper(d,leaf.Paper,leaf.Format%2==0?1414:707);
  foreach(var m in leaf.Marks)Pad.Paint(d,m);d.Pop();
 }
}
