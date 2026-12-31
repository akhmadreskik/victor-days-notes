using System;
using System.Windows;
using System.Windows.Input;
using System.Windows.Media;
using System.Linq;
using System.Collections.Generic;

partial class Pad:FrameworkElement {
 public Leaf Page;
 public bool Erase,OnlyPen=true;
 public float Size=3;
 public int Ink=unchecked((int)0xff193d38);
 public Action Dirty;
 public Action<string> Report;
 public Action<double,Point> Zoom;
 Mark current;int pointer=-1;
 readonly DrawingVisual paper=new(),drawing=new(),preview=new();
 readonly ContainerVisual segments=new();int rendered;
 readonly VisualCollection visuals;
 readonly List<List<Mark>> undo=new(),redo=new();
 public bool Active=>current!=null;
 public bool Lasso,Partial,HighlightOnly,Shape,Strict,NoTouch;
 public int Type=4;public double Radius=13;
 public HashSet<Mark> Selected=new();List<Mark> clip=new(); List<Mark> before;
 bool moving;Point start;
 public string StyleName="Pena";
 public void ResetSelection(){Selected.Clear();SelectionFrame();}
 public void Record(){undo.Add(new(Page.Marks));if(undo.Count>32)undo.RemoveAt(0);redo.Clear();}
 public void Transform(string op){
  if(Page.Locked||Active)return;
  if(op=="Tempel"){if(clip.Count==0){Report?.Invoke("Salin pilihan dahulu");return;}Record();Selected=new(clip.Select(m=>Map(m,p=>new Point(p.X+20,p.Y+20))));Page.Marks.AddRange(Selected);Change();return;}
  if(op=="Bersihkan"){Record();Page.Marks.Clear();Selected.Clear();Change();return;}
  if(Selected.Count==0){Report?.Invoke("Lingkari tinta terlebih dahulu");return;}
  if(op=="Salin"||op=="Potong"||op=="Duplikat"){clip=Page.Marks.Where(Selected.Contains).ToList();if(op=="Salin"){Report?.Invoke("Pilihan disalin");return;}if(op=="Duplikat"){Transform("Tempel");return;}}
  if(op=="Hapus"||op=="Potong"){Record();Page.Marks.RemoveAll(Selected.Contains);Selected.Clear();Change();return;}
  var r=Bounds();double x=r.X+r.Width/2,y=r.Y+r.Height/2,z=op=="Perbesar"?1.12:op=="Perkecil"?.89:1;
  double t=op=="Putar 15°"?Math.PI/12:0;
  Move(p=>new Point(x+z*((p.X-x)*Math.Cos(t)-(p.Y-y)*Math.Sin(t)),y+z*((p.X-x)*Math.Sin(t)+(p.Y-y)*Math.Cos(t))),op=="Warna");
 }
 Rect Bounds(){Rect r=Rect.Empty;foreach(var m in Selected)foreach(var p in m.Points)r.Union(new Point(p.X,p.Y));if(!r.IsEmpty)r.Inflate(6,6);return r;}
 Mark Map(Mark m,Func<Point,Point> fn){
  var copy=new Mark{Tool=m.Tool,Size=m.Size,Color=m.Color};
  foreach(var p in m.Points){var q=fn(new Point(p.X,p.Y));copy.Points.Add(new Sample((float)Math.Clamp(q.X,0,Width),(float)Math.Clamp(q.Y,0,Height),p.P));}return copy;
 }
 void Move(Func<Point,Point> fn,bool recolor=false){
  Record();HashSet<Mark> next=new();
  for(int i=0;i<Page.Marks.Count;i++)if(Selected.Contains(Page.Marks[i])){
   var m=Map(Page.Marks[i],fn);if(recolor)m.Color=(m.Color&unchecked((int)0xff000000))|(Ink&0xffffff);
   Page.Marks[i]=m;next.Add(m);
  }Selected=next;Change();
 }
 void Select(Mark polygon){
  if(polygon.Points.Count<3){ResetSelection();return;}
  var geo=new StreamGeometry();using(var ctx=geo.Open()){
   ctx.BeginFigure(start,true,true);foreach(var p in polygon.Points)ctx.LineTo(new Point(p.X,p.Y),true,false);
  }geo.Freeze();
  Selected=new(blocks.Where(b=>geo.Bounds.IntersectsWith(b.Area)).SelectMany(b=>b.Items).Where(m=>m.Points.Any(p=>geo.FillContains(new Point(p.X,p.Y)))));
  SelectionFrame();Report?.Invoke(Selected.Count+" goresan dipilih · seret atau buka menu seleksi");
 }
 readonly Dictionary<int,Point> fingers=new();
 DateTime lastPen;
 float minP,maxP;
 public Pad(){
  pause.Tick+=(_,_)=>FlushLine();
  visuals=new VisualCollection(this){paper,history,drawing,segments,preview};Width=1000;Height=1414;ClipToBounds=true;Focusable=true;
  LostStylusCapture+=(_,e)=>{if(pointer>=0)Finish();};LostMouseCapture+=(_,e)=>{if(pointer==-2)Finish();};
 }
 protected override int VisualChildrenCount=>visuals.Count;
 protected override Visual GetVisualChild(int i)=>visuals[i];
 static SolidColorBrush B(int c){var b=new SolidColorBrush(Color.FromArgb((byte)(c>>24),(byte)(c>>16),(byte)(c>>8),(byte)c));b.Freeze();return b;}
 public static void DrawPaper(DrawingContext d,int n,double h){
  d.DrawRectangle(B(n==7?unchecked((int)0xff202831):n==5?unchecked((int)0xfffff5dc):n==3?unchecked((int)0xfffffdf6):-1),null,new Rect(0,0,1000,h));
  if(n==0||n==5)return;
  var line=new Pen(B(0x55759392),1.25);line.Freeze();void L(double x,double y,double a,double b)=>d.DrawLine(line,new Point(x,y),new Point(a,b));
  int step=n==8?29:n==9||n==10?58:n==11?20:n==12?25:40;
  if(n is 3 or 7){var dot=B(n==3?0x60859a9a:unchecked((int)0xff799598));for(int y=40;y<h;y+=40)for(int x=40;x<1000;x+=40)d.DrawEllipse(dot,null,new Point(x,y),1.8,1.8);return;}
  if(n==6){for(int y=-1000;y<h+1000;y+=44){L(0,y,1000,y+577);L(0,y,1000,y-577);}for(int x=0;x<1000;x+=38)L(x,0,x,h);return;}
  if(n==19){for(int y=50;y<h-76;y+=160)for(int j=0;j<5;j++)L(30,y+j*16,970,y+j*16);return;}
  if(n is 14 or 15){int rows=n==14?7:6;for(int i=0;i<=rows;i++)L(30,60+i*(h-90)/rows,970,60+i*(h-90)/rows);
   for(int i=0;i<=7;i+=n==14?7:1)L(30+940.0*i/7,60,30+940.0*i/7,h-30);return;}
  if(n==4){L(280,0,280,h*.8);L(0,h*.8,1000,h*.8);}
  if(n>=13){
   var name=new[]{"Agenda harian","","","Rapat","Praktikum","Mekanisme reaksi"}[n-13];
   d.DrawText(new FormattedText(name,System.Globalization.CultureInfo.InvariantCulture,FlowDirection.LeftToRight,new Typeface("Segoe UI"),26,Brushes.SlateGray,1),new Point(32,23));
   if(n is 16 or 17)L(500,85,500,h);
   if(n==18){for(int i=100;i<h;i+=250)L(25,i,975,i);return;}
  }
  if(n==2||n>=10&&n<=12)for(int x=step;x<970;x+=step)L(x,30,x,h-30);
  for(int y=step*2;y<h-30;y+=step){L(30,y,970,y);if(n==13)d.DrawRectangle(null,line,new Rect(34,y-26,17,17));}
 }
 public void Load(Leaf page){
  Finish();FlushLine();Selected.Clear();Page=page;Height=page.Format%2==0?1414:707;undo.Clear();redo.Clear();fingers.Clear();
  using(var d=paper.RenderOpen()){
   DrawPaper(d,page.Paper,Height);
   if(page.Locked)d.DrawText(new FormattedText("Halaman dilindungi\nPDF, gambar, atau penghapus piksel.\nIsi asli tetap tersimpan dalam salinan.",System.Globalization.CultureInfo.InvariantCulture,FlowDirection.LeftToRight,new Typeface("Segoe UI"),24,Brushes.SlateGray,1),new Point(80,130));
  }Redraw();
 }
 internal static void Paint(DrawingContext d,Mark m,int start=0){
  var brush=B(m.Color);Pen pen=null;double prev=-1;
  for(int i=start;i<m.Points.Count;i++){
   var p=m.Points[i];var q=m.Points[Math.Max(0,i-1)];double w=m.Size*(m.Tool==4?Math.Clamp(p.P,0.01f,4):1);
   if(i==0){if(m.Points.Count==1)d.DrawEllipse(brush,null,new Point(p.X,p.Y),w/2,w/2);continue;}
   if(Math.Abs(prev-w)>.05){pen=new Pen(brush,w){StartLineCap=PenLineCap.Round,EndLineCap=PenLineCap.Round};pen.Freeze();prev=w;}
   d.DrawLine(pen,new Point(q.X,q.Y),new Point(p.X,p.Y));
  }
 }
 // Immutable strokes are grouped in page order. Edits repaint only touched blocks.
 sealed class Block {
  internal readonly DrawingVisual Visual=new();
  internal readonly List<Mark> Items=new();
  internal Rect Area=Rect.Empty;
  internal void Include(Mark m){
   var r=Rect.Empty;foreach(var p in m.Points)r.Union(new Point(p.X,p.Y));
   if(!r.IsEmpty){r.Inflate(m.Size*2,m.Size*2);Area.Union(r);}
  }
  internal void Render(){
   using var dc=Visual.RenderOpen();foreach(var m in Items)Paint(dc,m);
  }
 }
 readonly ContainerVisual history=new();
 readonly List<Block> blocks=new();
 Block Index(Mark m){
  if(blocks.Count==0||blocks[^1].Items.Count>=32){
   var b=new Block();blocks.Add(b);history.Children.Add(b.Visual);
  }
  var tail=blocks[^1];tail.Items.Add(m);tail.Include(m);return tail;
 }
 void SelectionFrame(){
  using var d=drawing.RenderOpen();
  if(Selected.Count>0)d.DrawRectangle(null,new Pen(Brushes.SeaGreen,2){DashStyle=DashStyles.Dash},Bounds());
 }
 void Redraw(){
  blocks.Clear();history.Children.Clear();
  if(!Page.Locked){foreach(var m in Page.Marks)Index(m);foreach(var b in blocks)b.Render();}
  SelectionFrame();
 }
 void CommitInk(Mark m){
  Record();Page.Marks.Add(m);Index(m).Render();Page.Changed=true;Dirty?.Invoke();
 }
 internal void DenseTest(){
  Load(Book.Blank("Dense").Pages[0]);
  Mark Make(int i){
   var m=new Mark{Tool=0,Size=2};for(int j=0;j<8;j++)m.Points.Add(new Sample(i%100*10+j,i/100*13+j%4,1));return m;
  }
  for(int i=0;i<10000;i++)Page.Marks.Add(Make(i));
  Redraw();var original=blocks[0].Visual;
  var sw=System.Diagnostics.Stopwatch.StartNew();
  for(int i=0;i<5;i++){using var d=drawing.RenderOpen();foreach(var m in Page.Marks)Paint(d,m);}
  double old=sw.Elapsed.TotalMilliseconds/5;SelectionFrame();
  sw.Restart();for(int i=0;i<100;i++)CommitInk(Make(i));double elapsed=sw.Elapsed.TotalMilliseconds/100;
  Bin.Must(original==blocks[0].Visual&&Page.Marks.Count==10100&&blocks.Sum(x=>x.Items.Count)==10100);
  Console.WriteLine($"PASS dense 10k x8 points. Full redraw {old:F3} ms vs append incl undo {elapsed:F3} ms CPU mean");
  Begin(new Point(4,1),44,true);Add(new Point(4,1),1);Finish();Bin.Must(Page.Marks.Count<10100&&blocks.SelectMany(x=>x.Items).SequenceEqual(Page.Marks));Undo();Bin.Must(Page.Marks.Count==10100);
 }
 void Change(){Page.Changed=true;Dirty?.Invoke();Redraw();}
 public void Undo(bool reverse=false){
  Forget();var from=reverse?redo:undo;if(Page.Locked||current!=null||from.Count==0)return;
  (reverse?undo:redo).Add(new(Page.Marks));Page.Marks=from[^1];from.RemoveAt(from.Count-1);Selected.Clear();Change();
 }
  bool Hit(Mark m,Point pt){
  Point a=new(m.Points[0].X,m.Points[0].Y);
  foreach(var p in m.Points){Point b=new(p.X,p.Y);Vector v=b-a;
   double h=v.LengthSquared==0?0:Math.Clamp(Vector.Multiply(pt-a,v)/v.LengthSquared,0,1);
   if((pt-(a+h*v)).Length<Radius+m.Size/2)return true;a=b;
  }return false;
 }
 bool rubber,eraseDirty;
 void Begin(Point pt,int id,bool flip=false){
  if(Page.Locked||pointer!=-1)return;
  pause.Stop();if(Lasso||Erase||flip)FlushLine();
  Focus();pointer=id;rubber=Erase||flip;minP=1;maxP=0;
  start=pt;moving=Lasso&&!rubber&&Bounds().Contains(pt);
  if((!Lasso||rubber)&&Selected.Count>0)ResetSelection();if(rubber)before=new(Page.Marks);
  current=new Mark{Color=Lasso?unchecked((int)0xff008761):Type==1?(Ink&0xffffff)|0x58000000:Ink,Size=Lasso?2:Type==1?Size*5:Size,Tool=Lasso?0:Type==4&&id<0?0:Type};
 }
 void Add(Point pt,float pressure){
  if(current==null||current.Points.Count>=125000)return;
  if(rubber){
   var area=new Rect(pt.X-Radius,pt.Y-Radius,2*Radius,2*Radius);
   foreach(var block in blocks){
    if(!block.Area.IntersectsWith(area))continue;
    bool hit=false;
    for(int i=block.Items.Count-1;i>=0;i--){
    var m=block.Items[i];if(HighlightOnly&&m.Tool!=1||!Hit(m,pt))continue;
    block.Items.RemoveAt(i);hit=true;
    if(Partial){
     List<Mark> pieces=new();Mark piece=null;Sample prev=m.Points[0];
     foreach(var v in m.Points){
      double dx=v.X-prev.X,dy=v.Y-prev.Y;
      int n=Math.Clamp((int)(Math.Sqrt(dx*dx+dy*dy)/Math.Max(1,Radius/2)),1,300);
      for(int k=1;k<=n;k++){
       float f=(float)k/n;var q=new Sample(prev.X+(v.X-prev.X)*f,prev.Y+(v.Y-prev.Y)*f,prev.P+(v.P-prev.P)*f);
       if((pt-new Point(q.X,q.Y)).Length<Radius+m.Size/2){piece=null;continue;}
       if(piece==null||piece.Points.Count==125000){piece=new Mark{Tool=m.Tool,Size=m.Size,Color=m.Color};pieces.Add(piece);}piece.Points.Add(q);
      }prev=v;
     }block.Items.InsertRange(i,pieces);
    }
   }
    if(hit){block.Render();eraseDirty=true;}
   }
   using(var d=preview.RenderOpen())d.DrawEllipse(B(0x33888888),new Pen(Brushes.SeaGreen,1.5),pt,Radius,Radius);return;
  }
  minP=Math.Min(minP,pressure);maxP=Math.Max(maxP,pressure);
  current.Points.Add(new Sample((float)Math.Clamp(pt.X,0,1000),(float)Math.Clamp(pt.Y,0,Height),pointer<0?1:.25f+1.9f*pressure));
 }
 void ShowInk(){
  if(current==null||rubber)return;
  int count=current.Points.Count;
  if(count-rendered>=96){
   var layer=new DrawingVisual();using(var ctx=layer.RenderOpen())Paint(ctx,current,rendered);
   segments.Children.Add(layer);rendered=count;
  }
  using var d=preview.RenderOpen();Paint(d,current,rendered);
 }
 public bool Smooth{get=>Mode!=0;set=>Mode=value?1:0;}
 internal static void Neaten(Mark mark){
  var points=mark.Points;
  if((mark.Tool!=0&&mark.Tool!=4)||points.Count<3)return;
  for(int pass=0;pass<2;pass++){
   var prev=points[0];
   for(int i=1;i<points.Count-1;i++){
    var p=points[i];var next=points[i+1];
    float x=p.X-prev.X,y=p.Y-prev.Y,u=next.X-p.X,v=next.Y-p.Y;
    float a=MathF.Sqrt(x*x+y*y),b=MathF.Sqrt(u*u+v*v);
    if(a>.001f&&b>.001f&&x*u+y*v>0){
     float k=MathF.Min(.48f,2f/(a+b));
     points[i]=new Sample(p.X+k*(a*u-b*x)/(a+b),p.Y+k*(a*v-b*y)/(a+b),p.P);
    }
    prev=p;
   }
  }
 }
 public void Finish(){
  if(current==null)return;
  var m=current;current=null;int id=pointer;pointer=-1;
  using(preview.RenderOpen()){} segments.Children.Clear();rendered=0;
  if(rubber){
   if(eraseDirty){eraseDirty=false;Page.Marks=blocks.SelectMany(b=>b.Items).ToList();undo.Add(before);if(undo.Count>32)undo.RemoveAt(0);redo.Clear();Page.Changed=true;Dirty?.Invoke();}before=null;return;
  }
  if(m.Points.Count>0){
   if(Lasso){if(moving){var q=m.Points[^1];Move(p=>new Point(p.X+q.X-start.X,p.Y+q.Y-start.Y));}else Select(m);return;}
   if(Shape&&m.Points.Count>1){var a=m.Points[0];var b=m.Points[^1];m.Points.Clear();for(int j=0;j<=40;j++)m.Points.Add(new Sample(a.X+(b.X-a.X)*j/40,a.Y+(b.Y-a.Y)*j/40,1));}
   if(Mode==1&&!Shape)Neaten(m);
   CommitInk(m);QueueInk(m);
   Report?.Invoke(id<0?"Mouse  ·  "+m.Points.Count+" titik":$"Pena  ·  {m.Points.Count} titik  ·  tekanan {minP:0.00} – {maxP:0.00}");
  }
 }
 static bool IsPen(StylusEventArgs e)=>e.StylusDevice.TabletDevice.Type==TabletDeviceType.Stylus;
 void Samples(StylusEventArgs e){
  if(pointer!=e.StylusDevice.Id)return;
  lastPen=DateTime.UtcNow;
  foreach(var s in e.GetStylusPoints(this))Add(new Point(s.X,s.Y),s.PressureFactor);
  ShowInk();e.Handled=true;
 }
 protected override void OnStylusDown(StylusDownEventArgs e){
  if(!IsPen(e)||Page.Locked)return;fingers.Clear();Begin(e.GetPosition(this),e.StylusDevice.Id,e.StylusDevice.Inverted);
  CaptureStylus();Samples(e);
 }
 protected override void OnStylusMove(StylusEventArgs e){if(IsPen(e))Samples(e);}
 protected override void OnStylusUp(StylusEventArgs e){
  if(IsPen(e)&&e.StylusDevice.Id==pointer){Finish();ReleaseStylusCapture();e.Handled=true;}
 }
 protected override void OnMouseLeftButtonDown(MouseButtonEventArgs e){
  if(OnlyPen||e.StylusDevice!=null||Page.Locked||pointer!=-1)return;
  Begin(e.GetPosition(this),-2);CaptureMouse();Add(e.GetPosition(this),1);ShowInk();e.Handled=true;
 }
 protected override void OnMouseMove(MouseEventArgs e){if(pointer==-2){Add(e.GetPosition(this),1);ShowInk();}}
 protected override void OnMouseLeftButtonUp(MouseButtonEventArgs e){if(pointer==-2){Finish();ReleaseMouseCapture();}}
 internal void Exercise(){
  var probe=new Mark{Tool=4,Points=new(){new Sample(0,0,.1f),new Sample(4,2,1.8f),new Sample(8,0,.2f)}};
  Neaten(probe);Bin.Must(probe.Points[1].Y<2&&probe.Points[1].P==1.8f&&probe.Points[0].X==0&&probe.Points[2].X==8);
  probe.Points[1]=new Sample(4,4,1);Neaten(probe);Bin.Must(probe.Points[1].Y==4);
  var fresh=new Pad();fresh.Load(Book.Blank("Test").Pages[0]);
  void Trace(){fresh.Begin(new Point(10,10),2);fresh.Add(new Point(10,10),.4f);fresh.Add(new Point(14,12),.7f);fresh.Add(new Point(18,10),.4f);fresh.Finish();}
  Trace();fresh.Smooth=true;Trace();Bin.Must(fresh.Page.Marks[0].Points[1].Y==12&&fresh.Page.Marks[1].Points[1].Y<12);
  fresh.Undo();Bin.Must(fresh.Page.Marks.Count==1&&fresh.Page.Marks[0].Points[1].Y==12);
  Console.WriteLine("PASS smoothing on/off, existing ink, undo, corners, endpoints, pressure");
  Begin(new Point(20,60),44);for(int i=0;i<200;i++){Add(new Point(20+i,60),i/200f);ShowInk();}Finish();
  Bin.Must(Page.Marks.Count==1&&Page.Marks[0].Points[199].P>2);
  Begin(new Point(30,60),44,true);Add(new Point(30,60),1);Finish();Bin.Must(Page.Marks.Count==0);
  Undo();Bin.Must(Page.Marks.Count==1);Undo(true);Bin.Must(Page.Marks.Count==0);
  Undo();Partial=true;Begin(new Point(90,60),44,true);Add(new Point(90,60),1);Finish();Bin.Must(Page.Marks.Count==2);Undo();Partial=false;
  Lasso=true;Begin(new Point(0,10),44);foreach(var v in new[]{new Point(0,10),new Point(250,10),new Point(250,100),new Point(0,100)})Add(v,1);Finish();Bin.Must(Selected.Count==1);
  Transform("Duplikat");Bin.Must(Page.Marks.Count==2&&Page.Marks[1].Points[^1].P==Page.Marks[0].Points[^1].P);Transform("Hapus");Bin.Must(Page.Marks.Count==1);
 }
 public System.Windows.Controls.ScrollViewer Viewport;
 public bool Blocked=>NoTouch||pointer!=-1||(DateTime.UtcNow-lastPen).TotalMilliseconds<(Strict?600:350);
 protected override void OnStylusInAirMove(StylusEventArgs e){if(IsPen(e))lastPen=DateTime.UtcNow;}
 protected override void OnTouchDown(TouchEventArgs e){
  e.Handled=true;if(Blocked||e.GetTouchPoint(this).Bounds.Width>(Strict?54:100))return;fingers[e.TouchDevice.Id]=e.GetTouchPoint(Viewport).Position;e.TouchDevice.Capture(this);
 }
 protected override void OnTouchMove(TouchEventArgs e){
  e.Handled=true;int id=e.TouchDevice.Id;if(Blocked||!fingers.TryGetValue(id,out var old))return;
  var p=e.GetTouchPoint(Viewport).Position;
  if(fingers.Count==1){Viewport.ScrollToHorizontalOffset(Viewport.HorizontalOffset+old.X-p.X);Viewport.ScrollToVerticalOffset(Viewport.VerticalOffset+old.Y-p.Y);}
  if(fingers.Count==2){var other=fingers.First(x=>x.Key!=id).Value;double len=(old-other).Length;if(len>40)Zoom?.Invoke((p-other).Length/len,p);}
  fingers[id]=p;
 }
 protected override void OnTouchUp(TouchEventArgs e){fingers.Remove(e.TouchDevice.Id);e.TouchDevice.Capture(null);e.Handled=true;}
 protected override void OnLostTouchCapture(TouchEventArgs e){fingers.Remove(e.TouchDevice.Id);}
}
