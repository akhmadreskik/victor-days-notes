using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;

partial class Desk {
 static readonly FontFamily DisplayFace=new("Palatino Linotype, Georgia");
 static readonly FontFamily ReadingFace=new("Segoe UI, Arial");
 static Image LibraryMark(string key,bool active=false,double size=22){
  // Silhouette, then internal lines. The transparent bounds keep every icon on one grid.
  (string outline,string detail)=key switch {
   "\uE80F"=>("M3 10L12 2.5 21 10V19Q21 21 19 21H5Q3 21 3 19Z","M9 21V14Q12 11 15 14V21"),
   "\uE8F1"=>("M3 4H7V20H3Z M8 4H12V20H8Z M14 6L18 5 22 19 18 20Z","M3 8H7 M8 16H12 M17 15L20 14"),
   "\uE823"=>("M21.5 12A9.5 9.5 0 1 1 2.5 12A9.5 9.5 0 1 1 21.5 12Z","M12 6.5V12L16 14.5"),
   "\uE718"=>("M13 2L22 11 19 12 15 16 14 20 4 10 8 9 12 5Z","M9 15L3 21 M12 5L19 12"),
   "\uE734"=>("M12 2L15 8.5 22 9.4 16.9 14.3 18.2 21 12 17.7 5.8 21 7 14.3 2 9.4 9 8.5Z",""),
   "\uE74D"=>("M5 6H19L18 20Q18 21 16 21H8Q6 21 6 20Z","M3 6H21 M9 6V3H15V6 M10 10V17 M14 10V17"),
   "\uE753"=>("M7 19C0 19 0 9 6 9C8 1 19 3 19 11C24 12 23 19 18 19Z","M12 16V9 M9 12L12 9 15 12"),
   "\uE713"=>("M9 2H15L16 5 19 5 22 10 20 12 22 15 19 20 16 19 15 22H9L8 19 5 20 2 15 4 12 2 10 5 5 8 5Z","M16 12A4 4 0 1 1 8 12A4 4 0 1 1 16 12Z"),
   "\uE8B7" or "\uE8F4"=>("M2 7Q2 5 4 5H9L11 7H20Q22 7 22 9V18Q22 20 20 20H4Q2 20 2 18Z",key=="\uE8F4"?"M12 10V17 M8.5 13.5H15.5":"M3 10H21"),
   "\uE700"=>("","M3 6H21 M3 12H16 M3 18H21"),
   "\uE721"=>("M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10Z","M15 15L21 21"),
   "\uE80A"=>("M3 3H10V10H3Z M14 3H21V10H14Z M3 14H10V21H3Z M14 14H21V21H14Z",""),
   "\uE8FD"=>("M3 5H5V7H3Z M3 11H5V13H3Z M3 17H5V19H3Z","M10 6H21 M10 12H21 M10 18H21"),
   _=>throw new System.ArgumentException(key)
  };
  var accent=active?green:key switch {
   "\uE734" or "\uE8B7" or "\uE8F4" or "\uE718"=>gold,
   "\uE74D"=>Hex("E3A69B"),_=>Hex("94D6BD")};
  var wash=accent.Clone();wash.Opacity=active||key=="\uE734"?.38:.16;
  var group=new DrawingGroup();
  using(var dc=group.Open()){
   dc.DrawRectangle(Brushes.Transparent,null,new Rect(0,0,24,24));
   Pen Line(Brush c)=>new(c,1.8){LineJoin=PenLineJoin.Round,StartLineCap=PenLineCap.Round,EndLineCap=PenLineCap.Round};
   if(outline!="")dc.DrawGeometry(wash,Line(accent),Geometry.Parse(outline));
   if(detail!="")dc.DrawGeometry(null,Line(active?text:accent),Geometry.Parse(detail));
  }
  group.Freeze();
  return new Image{Source=new DrawingImage(group),Width=size,Height=size,IsHitTestVisible=false};
 }
 static Image SampleSheet(int n){
  var group=new DrawingGroup();
  using(var dc=group.Open()){
   dc.DrawRoundedRectangle(Hex(n==3?"F7EED7":"F3F5EF"),null,new Rect(0,0,112,63),4,4);
   var ink=Hex("97B6AE");var pen=new Pen(ink,.8);
   void Line(int x,int y,int a,int b)=>dc.DrawLine(pen,new Point(x,y),new Point(a,b));
   if(n==3){
    var dot=Hex("79968B");for(int y=7;y<60;y+=8)for(int x=8;x<109;x+=8)dc.DrawEllipse(dot,null,new Point(x,y),.94,.94);
   }else if(n!=0){
    for(int y=n==17||n==4?16:8;y<58;y+=8)Line(7,y,105,y);
    if(n==2)for(int x=8;x<106;x+=8)Line(x,5,x,58);
    if(n==4){Line(33,16,33,48);Line(7,48,105,48);}
    if(n==17){dc.DrawRectangle(Hex("6D9187"),null,new Rect(7,7,45,4));Line(56,16,56,56);Line(82,16,82,56);}
   }
  }
  group.Freeze();return new Image{Source=new DrawingImage(group),Width=112,Height=63};
 }
}
