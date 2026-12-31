using System;
using System.Linq;
using System.Collections.Generic;
using System.Windows;
using System.Windows.Threading;
partial class Pad {
 // Rows: left, top, right, bottom, estimated slant; output dx, dy, scaleY, shear, pivotX, pivotY, scaleX.
 static float limit(float x,float cap){return x < -cap ? -cap : x>cap ? cap : x;}
 static float abs(float x){return x<0?-x:x;}
 static float median(float[] a,int n){
  for(int i=1;i<n;i++){float v=a[i];int j=i;while(j>0&&a[j-1]>v){a[j]=a[j-1];j--;}a[j]=v;}
  return (a[n/2]+a[(n-1)/2])*.5f;
 }
 static bool arrange(float[][] p,int mode){
  int n=p.Length;if(n<3||n>192||mode<2)return false;
  float[] heights=new float[n],bottoms=new float[n],slants=new float[n];int[] order=new int[n];int count=0;
  for(int i=0;i<n;i++){
   float[] q=p[i];float h=q[3]-q[1],w=q[2]-q[0];if(h>135||w>330||w>55&&h<4)return false;
   int j=i;while(j>0&&p[order[j-1]][0]>q[0]){order[j]=order[j-1];j--;}order[j]=i;
   if(h>=5&&w<4*h){heights[count]=h;bottoms[count]=q[3];slants[count++]=q[4];}
  }
  if(count<3)return false;
  float H=median(heights,count),line=median(bottoms,count),lean=limit(median(slants,count),.18f);
  float strength=mode==3?.94f:.67f;
  int groups=0;float previous=0,shift=0;
  for(int start=0;start<n;){
   int stop=start+1;float[] first=p[order[start]];float l=first[0],r=first[2],top=first[1],bot=first[3];
   while(stop<n){
    float[] q=p[order[stop]];if(q[0]>r+.035f*H)break;
    if(q[2]>r)r=q[2];if(q[1]<top)top=q[1];if(q[3]>bot)bot=q[3];stop++;
   }
   float h=bot-top,gap=l-previous;
   if(h>H*2.1f||h>H*.55f&&abs(bot-line)>H*.62f)return false;
   if(h>=H*.62f&&h<=H*1.65f&&r-l<4*H&&abs(bot-line)<H*.5f){
    if(groups>0&&gap<.56f*H)shift=limit(shift+strength*limit(H*.17f-gap,.16f*H),.34f*H);
    else shift=0;
    float dy=strength*limit(line-bot,H*.32f);
    float sy=1+strength*limit(H/h-1,.19f);
    float shape=(r-l>H*.23f&&r-l<H*1.25f)?strength*limit((H*.57f-(r-l))/H,.09f):0;
    float tilt=strength*limit(lean-first[4],.13f);
    for(int k=start;k<stop;k++){
     float[] q=p[order[k]];q[5]=shift;q[6]=dy;q[7]=sy;q[8]=tilt;q[9]=(l+r)*.5f;q[10]=bot;q[11]=1+shape;
    }
    groups++;
   }else shift=0;
   previous=r;start=stop;
  }
  return groups>=3;
 }

 public int Mode;
 readonly DispatcherTimer pause=new(){Interval=TimeSpan.FromMilliseconds(820)};
 readonly List<Mark> run=new();
 public void Forget(){pause.Stop();run.Clear();}
 void QueueInk(Mark m){
  pause.Stop();
  if(Mode<2||Shape||m.Tool!=0&&m.Tool!=4){Forget();return;}
  if(run.Count>0&&Math.Abs(run[^1].Points[^1].Y-m.Points[0].Y)>80)run.Clear();
  if(run.Count==192)run.Clear();run.Add(m);pause.Start();
 }
 public void FlushLine(){
  pause.Stop();if(Active)return;
  if(run.Count>=3&&Mode>=2&&Page.Marks.TakeLast(run.Count).SequenceEqual(run))FitLetters(run,Mode,false);
  run.Clear();
 }
 public void TidySelection(){
  Forget();if(!FitLetters(Selected.ToList(),Mode==3?3:2,true))Report?.Invoke("Pilih minimal tiga bentuk huruf dalam satu baris");
 }
 bool FitLetters(List<Mark> items,int mode,bool manual){
  if(Page.Locked||items.Count<3||items.Count>192||items.Any(m=>m.Tool!=4&&m.Tool!=0||m.Points.Count==0))return false;
  var p=new float[items.Count][];
  for(int i=0;i<items.Count;i++){
   var pts=items[i].Points;float l=pts.Min(t=>t.X),r=pts.Max(t=>t.X),t=pts.Min(v=>v.Y),b=pts.Max(v=>v.Y);
   double sum=0,weight=0;
   for(int j=1;j<pts.Count;j++){
    double x=pts[j].X-pts[j-1].X,y=pts[j].Y-pts[j-1].Y;
    if(Math.Abs(y)>Math.Abs(x)){sum+=x*y;weight+=y*y;}
   }
   p[i]=new float[]{l,t,r,b,(float)(sum/(weight+.01)),0,0,0,0,0,0,0};
  }
  if(!arrange(p,mode))return false;
  var changes=new Dictionary<Mark,Mark>();
  for(int i=0;i<p.Length;i++){
   var q=p[i];if(q[7]==0)continue;
   var copy=Map(items[i],v=>new Point(q[9]+(v.X-q[9])*q[11]+q[5]+(v.Y-q[10])*q[8],q[10]+(v.Y-q[10])*q[7]+q[6]));
   Neaten(copy);if(mode==3)Neaten(copy);changes[items[i]]=copy;
  }
  Record();
  for(int j=manual?0:Page.Marks.Count-items.Count;j<Page.Marks.Count;j++)if(changes.TryGetValue(Page.Marks[j],out var to))Page.Marks[j]=to;
  if(manual)Selected=new(changes.Values);
  foreach(var block in blocks){
   bool touched=false;for(int j=0;j<block.Items.Count;j++)if(changes.TryGetValue(block.Items[j],out var to)){block.Items[j]=to;block.Include(to);touched=true;}
   if(touched)block.Render();
  }
  SelectionFrame();Page.Changed=true;Dirty?.Invoke();Report?.Invoke("Baris dirapikan  ·  Ctrl+Z untuk kembali");return true;
 }
 public void CheckLetters(){
  Load(Book.Blank("Uji").Pages[0]);Mode=2;
  for(int i=0;i<5;i++){
   var m=new Mark();float x=30+i*23+(i%2)*4,y=45+i%2*5;
   m.Points.Add(new Sample(x,24,.5f));m.Points.Add(new Sample(x+5,y,1.1f));m.Points.Add(new Sample(x+12,26,.4f));CommitInk(m);QueueInk(m);
  }
  var original=Page.Ink();FlushLine();Bin.Must(!Page.Ink().SequenceEqual(original)&&Page.Marks[1].Points[1].Y<50&&Page.Marks[1].Points[1].P==1.1f);
  Undo();Bin.Must(Page.Ink().SequenceEqual(original));Undo(true);Bin.Must(!Page.Ink().SequenceEqual(original));
  Console.WriteLine("PASS Smart baseline, pressure, original bytes undo/redo");
 }
}
