using System;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;
class Brand{
 static byte[] Layer(int size){
  using(var b=new Bitmap(size,size,PixelFormat.Format32bppArgb))
  using(var g=Graphics.FromImage(b)){
   g.SmoothingMode=SmoothingMode.AntiAlias;g.ScaleTransform(size/256f,size/256f);
   var box=new GraphicsPath();box.AddArc(8,8,95,95,180,90);box.AddArc(153,8,95,95,270,90);box.AddArc(153,153,95,95,0,90);box.AddArc(8,153,95,95,90,90);box.CloseFigure();
   g.FillPath(new LinearGradientBrush(new Rectangle(0,0,256,256),Color.FromArgb(26,115,81),Color.FromArgb(4,34,26),62),box);
   g.DrawPath(new Pen(Color.FromArgb(74,160,117),3),box);
   var ink=new SolidBrush(Color.FromArgb(255,219,146));var line=new Pen(ink,10){StartCap=LineCap.Round,EndCap=LineCap.Round,LineJoin=LineJoin.Round};
   var nib=new PointF[]{new PointF(128,37),new PointF(163,100),new PointF(128,164),new PointF(93,100)};
   g.FillPolygon(ink,nib);
   var cut=new SolidBrush(Color.FromArgb(9,63,46));g.FillRectangle(cut,124,30,8,71);g.FillEllipse(cut,117,86,22,22);
   foreach(int sign in new int[]{-1,1})foreach(int y in new int[]{0,28}){
    g.DrawBezier(line,128,180+y,128+sign*23,143+y,128+sign*53,129+y,128+sign*88,124+y);
   }
   // Native 32-bit icon bitmaps at small sizes, PNG for larger Explorer views.
   if(size<=64){
    using(var mem=new MemoryStream())using(var w=new BinaryWriter(mem)){
     int stride=((size+31)/32)*4;
     w.Write(40);w.Write(size);w.Write(size*2);w.Write((short)1);w.Write((short)32);
     w.Write(0);w.Write(size*size*4);w.Write(0);w.Write(0);w.Write(0);w.Write(0);
     byte[] mask=new byte[stride*size];
     for(int y=0;y<size;y++)for(int x=0;x<size;x++){
      Color pixel=b.GetPixel(x,size-1-y);w.Write(pixel.ToArgb());
      if(pixel.A==0)mask[y*stride+x/8]|=(byte)(128>>(x%8));
     }
     w.Write(mask);return mem.ToArray();
    }
   }
   using(var m=new MemoryStream()){b.Save(m,ImageFormat.Png);return m.ToArray();}
  }
 }
 static void Main(){
  int[] sizes={16,20,24,32,40,48,64,96,128,256};
  using(var f=new BinaryWriter(File.Create("out/VictorDays.ico"))){
   f.Write((short)0);f.Write((short)1);f.Write((short)sizes.Length);int pos=6+16*sizes.Length;
   foreach(int n in sizes){byte[] b=Layer(n);f.Write((byte)n);f.Write((byte)n);f.Write((short)0);f.Write((short)1);f.Write((short)32);f.Write(b.Length);f.Write(pos);long back=f.BaseStream.Position;f.BaseStream.Position=pos;f.Write(b);f.BaseStream.Position=back;pos+=b.Length;}
  }
 }
}
