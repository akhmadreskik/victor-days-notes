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
partial class Desk {
 int tool=4;bool paletteBottom=false;double dragX,dragY;
 void Open(Book b){
  pad.Finish();pad.FlushLine();tabs.Remove(b);tabs.Add(b);if(tabs.Count>8)tabs.RemoveAt(0);
  book=b;index=Math.Clamp(b.Last,0,b.Pages.Count-1);b.LastOpen=DateTime.UtcNow.Ticks;Touch(b,false);
  pad.Load(b.Pages[index]);scroll.ScrollToTop();Editor(false);Reveal();
 }
 void Move(int step){if(index+step<0)return;if(index+step==book.Pages.Count){Append();return;}GoPage(index+step);}
 void GoPage(int n){
  pad.Finish();pad.FlushLine();book.Last=index=n;Touch(book,false);pad.Load(book.Pages[n]);Editor(false);scroll.ScrollToTop();Reveal();
 }
 void Append(){
  if(book.Pages.Count>=500){Notice("Halaman penuh","Maksimal 500 halaman per buku.");return;}
  book.Append();Touch(book);GoPage(book.Pages.Count-1);
 }
 void PageMenu(){
  pad.Finish();pad.FlushLine();
  Choose("Halaman "+(index+1),new[]{"Ke nomor halaman","Sisipkan setelah ini","Duplikasi halaman","Geser ke kiri","Geser ke kanan",book.Pages[index].Bookmark==0?"Tandai halaman":"Hapus penanda","Lihat penanda","Kertas dan orientasi","Hapus halaman"},i=>{
   var p=book.Pages[index];if(i==0){if(int.TryParse(Ask("Nomor halaman"),out int n)&&n>=1&&n<=book.Pages.Count)GoPage(n-1);return;}
   if(i is 1 or 2){if(book.Pages.Count>=500){Notice("Batas halaman","Maksimal 500 halaman.");return;}
    book.Pages.Insert(++index,i==2?p.Snapshot():new Leaf{Paper=p.Paper,Format=p.Format,Changed=true});}
   if(i is 3 or 4){int target=index+(i==3?-1:1);if(target<0||target>=book.Pages.Count){info.Text="Sudah di batas buku";return;}
    book.Pages.RemoveAt(index);book.Pages.Insert(target,p);index=target;}
   if(i==5)p.Bookmark^=1;
   if(i==6){ShowMarks();return;}
   if(i==7){PaperMenu();return;}
   if(i==8){if(book.Pages.Count==1){Notice("Halaman terakhir","Satu halaman harus tetap tersedia.");return;}if(!Confirm("Hapus halaman ini?","Isi halaman akan dihapus dari revisi terbaru."))return;book.Pages.RemoveAt(index);index=Math.Min(index,book.Pages.Count-1);}
   Touch(book);GoPage(index);
  });
 }
 static readonly string[] Papers={"HVS putih","Bergaris","Kotak","Titik","Cornell","Krem","Isometrik","Gelap","Garis rapat","Garis lebar","Kotak besar","Grafik","Teknik","Harian","Mingguan","Bulanan","Rapat","Laboratorium","Reaksi","Partitur"};
 void PaperMenu(){
  var p=book.Pages[index];if(p.Locked){Notice("Halaman Android","Buka halaman berlampiran atau penghapus piksel di Android.");return;}
  Choose("Kertas · "+Papers[p.Paper],Papers.Concat(new[]{"Ubah orientasi halaman kosong"}).ToArray(),i=>{
   if(i==20){if(p.Marks.Count>0){Notice("Ada tulisan","Ubah orientasi pada halaman kosong agar tulisan tidak terpotong.");return;}p.Format^=1;}else p.Paper=i;
   Touch(book);GoPage(index);
  });
 }
 void ShowMarks(){
  var marks=book.Pages.Where(x=>x.Bookmark==1).ToArray();if(marks.Length==0)Notice("Penanda","Belum ada penanda.");else Choose("Penanda",marks.Select(x=>"Halaman "+(book.Pages.IndexOf(x)+1)).ToArray(),j=>GoPage(book.Pages.IndexOf(marks[j])));
 }
 readonly Dictionary<int,Button> samples=new();
 void RefreshWidths(){
  foreach(var entry in samples){
   bool active=!pad.Erase&&!pad.Lasso&&Math.Abs(pad.Size-entry.Key)<.01;
   entry.Value.Background=active?tint:Brushes.Transparent;
   ((System.Windows.Shapes.Path)entry.Value.Content).Stroke=active?green:text;
  }
 }
 void WidthSample(StackPanel list,int width,string name){
  var b=Btn(list,"",()=>{
   pad.Finish();pad.Size=width;Tool(pad.Erase||pad.Lasso?0:tool);
  },name+" · "+width+" pt",14);
  b.Padding=new Thickness(0);b.Margin=new Thickness(3,1,3,1);
  b.Content=new System.Windows.Shapes.Path{Data=Geometry.Parse("M3 16 C8 4 15 22 23 10"),Width=26,Height=26,
   StrokeThickness=width==1?1.4:width,StrokeStartLineCap=PenLineCap.Round,StrokeEndLineCap=PenLineCap.Round};
  samples[width]=b;
 }
 void OpenBooks(){
  var open=tabs.AsEnumerable().Reverse().ToArray();
  Choose("Buku terbuka",open.Select(b=>b.Name+(b==book?"  ·  Aktif":"")).ToArray(),i=>{if(open[i]!=book)Open(open[i]);});
 }
 void PenRail(StackPanel rail,Grid column){
  var presets=new StackPanel();
  presets.Children.Add(new Border{Background=edge,Height=1,Margin=new Thickness(12,12,12,10)});
  WidthSample(presets,1,"Tipis");WidthSample(presets,3,"Sedang");WidthSample(presets,6,"Tebal");
  RefreshWidths();rail.Children.Add(presets);
  var marks=Btn(rail,"",ShowMarks,"Halaman bertanda",14);
  marks.Background=Brushes.Transparent;marks.Margin=new Thickness(3,7,3,2);marks.Padding=new Thickness(0);
  marks.Content=new System.Windows.Shapes.Path{Data=Geometry.Parse("M5 4H16V22L10.5 18L5 22Z M10 1.5H21V18"),Width=26,Height=26,
    Stroke=gold,StrokeThickness=1.9,StrokeLineJoin=PenLineJoin.Round,StrokeStartLineCap=PenLineCap.Round,StrokeEndLineCap=PenLineCap.Round};
  var cover=Btn(column,"",OpenBooks,"Buku terbuka · "+book.Name,12);
  cover.Background=Brushes.Transparent;cover.Padding=new Thickness(0);cover.Height=58;
  cover.VerticalAlignment=VerticalAlignment.Bottom;cover.Margin=new Thickness(3,0,3,8);
  cover.Content=new Cover(book,36);
  void Adapt(){
   double remaining=rail.ActualHeight-(mobile?5:6)*48;
   presets.Visibility=remaining>=216?Visibility.Visible:Visibility.Collapsed;
   marks.Visibility=remaining>=54?Visibility.Visible:Visibility.Collapsed;
   cover.Visibility=remaining>=298?Visibility.Visible:Visibility.Collapsed;
  }
  rail.SizeChanged+=(_,_)=>Adapt();rail.Loaded+=(_,_)=>Adapt();
 }
 void Tool(int t){
  pad.Finish();tool=t;pad.Erase=t==2;pad.Lasso=t==3;pad.Shape=t==6;pad.Type=t==1?1:t==4?4:0;
  if(t!=3)pad.ResetSelection();Editor(false);
 }
 void ToolSettings(){
  if(tool==3){Choose("Pilihan tinta",new[]{"Salin","Potong","Tempel","Duplikat","Perbesar","Perkecil","Putar 15°","Warna","Hapus","Rapikan pilihan"},i=>{if(i==9)pad.TidySelection();else pad.Transform(new[]{"Salin","Potong","Tempel","Duplikat","Perbesar","Perkecil","Putar 15°","Warna","Hapus"}[i]);},"Lingkari goresan lalu seret untuk memindahkannya.");return;}
  if(tool==2){Choose("Penghapus",new[]{"Satu goresan","Sebagian goresan","Hanya stabilo","Bersihkan seluruh tinta"},i=>{
   if(i==3){if(Confirm("Bersihkan tinta?","Anda bisa membatalkan dengan Ctrl+Z."))pad.Transform("Bersihkan");return;}
   pad.Partial=i==1;pad.HighlightOnly=i==2;info.Text=new[]{"Hapus goresan","Hapus sebagian","Hapus stabilo"}[i];
  });return;}
  Choose("Alat tulis",new[]{"Pena bertekanan","Pulpen","Fineliner","Stabilo","Garis lurus"},i=>{pad.Size=new float[]{3,3,1,4,2}[i];Tool(new[]{4,0,0,1,6}[i]);});
 }
 void Reveal(){if(SystemParameters.ClientAreaAnimation)scroll.BeginAnimation(OpacityProperty,new System.Windows.Media.Animation.DoubleAnimation(.7,1,TimeSpan.FromMilliseconds(160)){FillBehavior=System.Windows.Media.Animation.FillBehavior.Stop});}
 void FocusView(){reading=!reading;WindowStyle=reading?WindowStyle.None:WindowStyle.SingleBorderWindow;if(reading)WindowState=WindowState.Maximized;Editor(false);}
 void Editor(bool reload){
  if(book==null)return;
  samples.Clear();
  if(reload)pad.Load(book.Pages[index]);
  Detach(scroll);Detach(info);Detach(scale);Detach(state);root.Children.Clear();cloudBadge=null;navStatus=null;navCloud=null;
  if(!reading){
   var h=new DockPanel{Background=night,Height=58};Dock(root,h,System.Windows.Controls.Dock.Top);
   var back=Icon(null,"\uE72B","Beranda",Dashboard);Dock(h,back,System.Windows.Controls.Dock.Left);
   var right=new StackPanel{Orientation=Orientation.Horizontal};Dock(h,right,System.Windows.Controls.Dock.Right);
   if(Span>=1390){
    var paper=Btn(right,Papers[pad.Page.Paper],PaperMenu,"Pilih kertas");paper.FontSize=14;paper.FontFamily=ReadingFace;paper.Foreground=green;paper.Background=tint;
    Icon(right,"\uE8A5","Navigasi halaman",PageMenu);
    Icon(right,"\uE753","Sinkronisasi",Connect);
   }
   state.FontFamily=ReadingFace;state.FontSize=13;state.Foreground=muted;
   if(Span>=1070)right.Children.Add(state);
   Icon(right,"\uE7A7","Urungkan",()=>pad.Undo());Icon(right,"\uE7A6","Ulangi",()=>pad.Undo(true));Icon(right,"\uE740","Fokus",FocusView);
   Icon(right,"\uE712","Menu editor",()=>Choose("Editor",new[]{"Pena & sentuhan","Kelola halaman","Ekspor VDB","Sinkronisasi","Pindah toolbar atas / bawah","Buka tab lain","Tutup tab"},i=>{
    if(i==0)Palm();if(i==1)PageMenu();if(i==2)Transfer(true);if(i==3)Connect();if(i==4){paletteBottom=!paletteBottom;dragX=dragY=0;Editor(false);}
    if(i==5)OpenBooks();if(i==6)CloseTab(book);
   }));
   BookTabs(h);
  }
  var foot=new DockPanel{Background=night};Dock(root,foot,System.Windows.Controls.Dock.Bottom);
  var left=new StackPanel{Orientation=Orientation.Horizontal};Dock(foot,left,System.Windows.Controls.Dock.Left);
  if(reading)Icon(left,"\uE73F","Keluar dari fokus",FocusView);
  var prev=Icon(left,"\uE76B","Sebelumnya",()=>Move(-1));prev.IsEnabled=index>0;prev.Opacity=index>0?1:.35;
  Btn(left,(index+1)+" / "+book.Pages.Count,PageMenu,"Kelola halaman");Icon(left,"\uE76C","Berikutnya",()=>Move(1));Icon(left,"\uE710","Tambah halaman",Append);
  var zoomBar=new StackPanel{Orientation=Orientation.Horizontal};Dock(foot,zoomBar,System.Windows.Controls.Dock.Right);
  Icon(zoomBar,"\uE738","Perkecil",()=>Magnify(.85,Center()));zoomBar.Children.Add(scale);Icon(zoomBar,"\uE710","Perbesar",()=>Magnify(1.15,Center()));Icon(zoomBar,"\uE9A6","Pas lebar",Fit);
  if(!mobile){cloudBadge=Btn(null,network,Connect);Dock(foot,cloudBadge,System.Windows.Controls.Dock.Right);}
  info.Text=pad.Page.Locked?"Halaman terlindungi · buka di Android":pad.Lasso?"Lingkari tinta · ketuk lasso lagi untuk opsi":pad.Erase?"Ketuk penghapus lagi untuk opsi":Papers[pad.Page.Paper]+"   ·   "+(tool==4?"Pena":tool==1?"Stabilo":tool==6?"Garis":"Pulpen")+"   ·   #"+Code(pad.Ink)+"   ·   "+pad.Size.ToString("0.#")+" pt";
  info.FontFamily=ReadingFace;scale.FontFamily=ReadingFace;scale.FontWeight=FontWeights.SemiBold;
  info.TextTrimming=TextTrimming.CharacterEllipsis;foot.Children.Add(info);
  if(!reading){
   var column=new Grid{Width=52,Background=night};Dock(root,column,System.Windows.Controls.Dock.Left);
   var rail=new StackPanel();column.Children.Add(rail);
   Icon(rail,"\uE8A5","Kelola halaman",PageMenu);Icon(rail,"\uE70F","Alat aktif",ToolSettings,true);Icon(rail,"\uE8A9","Kertas",PaperMenu);
   Icon(rail,"\uE734","Tandai atau lepas penanda",()=>{pad.Page.Bookmark^=1;Touch(book);Editor(false);},pad.Page.Bookmark==1).Content=LibraryMark("\uE734",pad.Page.Bookmark==1);
   Icon(rail,"\uE713","Pena & sentuhan",Palm).Content=LibraryMark("\uE713");
   if(!mobile)Icon(rail,"\uE8FD","Panel halaman",()=>{showThumbs=!showThumbs;Editor(false);},showThumbs);
   PenRail(rail,column);
   if(showThumbs&&!mobile)PageRail();
  }
  var canvas=new Grid{ClipToBounds=true};root.Children.Add(canvas);canvas.Children.Add(scroll);
  if(!reading&&!pad.Page.Locked){
   bool bottom=paletteBottom||Span<ActualHeight;var row=new WrapPanel{HorizontalAlignment=HorizontalAlignment.Center};
   var tray=Card(row);tray.VerticalAlignment=bottom?VerticalAlignment.Bottom:VerticalAlignment.Top;tray.HorizontalAlignment=HorizontalAlignment.Center;tray.Margin=new Thickness(6,10,6,10);tray.Background=Hex("11261E");
   var translation=new TranslateTransform();tray.RenderTransform=translation;canvas.Children.Add(tray);
   void PositionTray(){double x=Math.Max(0,(canvas.ActualWidth-tray.ActualWidth)/2-6),y=Math.Max(0,canvas.ActualHeight-tray.ActualHeight-20);translation.X=dragX=Math.Clamp(dragX,-x,x);translation.Y=dragY=Math.Clamp(dragY,bottom?-y:0,bottom?0:y);}
   tray.Loaded+=(_,_)=>PositionTray();canvas.SizeChanged+=(_,_)=>PositionTray();
   var grip=Label("⠿",muted,20);grip.Cursor=Cursors.SizeAll;grip.ToolTip="Geser palet";row.Children.Add(grip);Point anchor=new();
   grip.MouseLeftButtonDown+=(_,e)=>{anchor=e.GetPosition(canvas);grip.CaptureMouse();};
   grip.MouseMove+=(_,e)=>{if(grip.IsMouseCaptured){var p=e.GetPosition(canvas);dragX+=p.X-anchor.X;dragY+=p.Y-anchor.Y;anchor=p;PositionTray();}};
   grip.MouseLeftButtonUp+=(_,_)=>grip.ReleaseMouseCapture();
   foreach(var t in new[]{(4,"\uEDC6","Pena"),(0,"\uE70F","Pulpen"),(1,"\uEDFB","Stabilo"),(2,"\uE75C","Penghapus"),(3,"\uEF20","Lasso"),(6,"\uE8AB","Garis")}){
    var btn=Icon(row,t.Item2,t.Item3,()=>{if(tool==t.Item1)ToolSettings();else Tool(t.Item1);},tool==t.Item1);
    if(t.Item1==1)btn.Foreground=gold;
   }
   Swatches(row);
   var size=new Slider{Width=74,Margin=new Thickness(9),VerticalAlignment=VerticalAlignment.Center,Minimum=1,Maximum=pad.Erase?48:12,Value=pad.Erase?pad.Radius:pad.Size,ToolTip="Ketebalan"};size.ValueChanged+=(_,_)=>{if(pad.Erase)pad.Radius=size.Value;else pad.Size=(float)size.Value;RefreshWidths();info.Text="Ketebalan  ·  "+size.Value.ToString("0.#")+" pt";};row.Children.Add(size);
  }
  UpdateStatus();
 }
}
