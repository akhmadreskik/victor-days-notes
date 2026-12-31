using System.Windows.Media.Animation;
using System.Windows.Controls.Primitives;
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
 static Brush night=Hex("0C1914"),tint=Hex("144331"),edge=Hex("254339");
 static void Dock(DockPanel parent,FrameworkElement child,Dock side){DockPanel.SetDock(child,side);parent.Children.Add(child);}
 static Button Icon(Panel panel,string icon,string hint,Action op,bool on=false,double radius=7){
  var b=Btn(panel,icon,op,hint,radius);if(icon is "\uE700" or "\uE80A" or "\uE8FD")b.Content=LibraryMark(icon,on,20);b.FontFamily=new FontFamily("Segoe MDL2 Assets");b.FontSize=18;b.FontWeight=FontWeights.Normal;b.Foreground=on?green:text;b.Background=on?tint:Brushes.Transparent;b.Padding=new Thickness(6);b.Margin=new Thickness(1,2,1,2);return b;
 }
 static TextBlock Caption(string s,int size=18){var t=Label(s,text,size+2);t.FontFamily=ReadingFace;t.FontWeight=FontWeights.SemiBold;t.Margin=new Thickness(0,12,0,12);return t;}
 static Border Card(UIElement c)=>new(){Background=night,BorderBrush=edge,BorderThickness=new Thickness(1),CornerRadius=new CornerRadius(10),Child=c};
 static void Detach(FrameworkElement e){if(e.Parent is Panel p)p.Children.Remove(e);else if(e.Parent is Decorator d)d.Child=null;}
 static void Gold(TextBlock t){t.FontFamily=new FontFamily("Georgia");t.FontWeight=FontWeights.Bold;t.Foreground=gold;}
 void Go(int i,string f=null){search="";filter=i;folder=f;Dashboard();}
 TextBlock navStatus;Button navCloud;
 void Settings(){Choose("Pengaturan",new[]{"Pena & sentuhan","Impor cadangan VDB","Ekspor cadangan VDB","Tata letak sidebar"},i=>{if(i==0)Palm();if(i==1)Transfer(false);if(i==2)Transfer(true);if(i==3){flip?.Invoke();}});}
 void Palm(){Choose("Pena & sentuhan",new[]{"Adaptif · pena dan mouse","Ketat · jeda sentuh 600 ms","Hanya pena · matikan gestur","Pena dan mouse · tanpa gestur"},i=>{pad.Strict=i==1;pad.OnlyPen=i==1||i==2;pad.NoTouch=i>=2;info.Text="Mode pena diperbarui";});}
 static string[] nav={"Beranda","Semua buku","Terakhir dibuka","Disematkan","Favorit","Sampah"};
 static string[] icons={"\uE80F","\uE8F1","\uE823","\uE718","\uE734","\uE74D"};
 HashSet<string> emptyFolders=new();
 IEnumerable<string> Folders()=>data.Books.Select(b=>b.Folder).Concat(emptyFolders).Where(s=>s!="").Distinct().OrderBy(s=>s);
 internal void CheckShelf(){
  var panel=root.Children[1];
  flip();flip();flip();
  Bin.Must(compact&&root.Children[1]==panel);
  var frame=new DispatcherFrame();
  var timer=new DispatcherTimer{Interval=TimeSpan.FromMilliseconds(600)};
  timer.Tick+=(_,_)=>{timer.Stop();frame.Continue=false;};timer.Start();System.Windows.Threading.Dispatcher.PushFrame(frame);
  Bin.Must(((Border)root.Children[0]).Width==68&&root.Children[1]==panel);
 }
 internal void EmptyTest(){emptyFolders.Clear();compact=false;data.Books.Clear();Dashboard();}
 Action flip;
 static void Glide(Animatable target,DependencyProperty prop,double start,double end,int ms){
  if(!SystemParameters.ClientAreaAnimation)return;
  var anim=new DoubleAnimationUsingKeyFrames{FillBehavior=FillBehavior.Stop};
  anim.KeyFrames.Add(new DiscreteDoubleKeyFrame(start,KeyTime.FromTimeSpan(TimeSpan.Zero)));
  anim.KeyFrames.Add(new SplineDoubleKeyFrame(end,KeyTime.FromTimeSpan(TimeSpan.FromMilliseconds(ms)),new KeySpline(.22,1,.36,1)));
  target.BeginAnimation(prop,anim);
 }
 static void Lift(FrameworkElement item){
  var move=new TranslateTransform();item.RenderTransform=move;
  void Fly(double to){double y=move.Y;move.Y=to;Glide(move,TranslateTransform.YProperty,y,to,240);}
  item.MouseEnter+=(_,_)=>Fly(-4);item.MouseLeave+=(_,_)=>Fly(0);
 }
 static void Arrive(FrameworkElement item,int delay){
  if(!SystemParameters.ClientAreaAnimation)return;
  var move=new TranslateTransform();item.RenderTransform=move;
  item.Loaded+=(_,_)=>{
   Glide(move,TranslateTransform.YProperty,16,0,580+delay);
   item.BeginAnimation(OpacityProperty,new DoubleAnimation(.18,1,TimeSpan.FromMilliseconds(260+delay)){FillBehavior=FillBehavior.Stop});
  };
 }
 static TextBlock Serif(string s,int size){
  var t=Label(s,Hex("FFF3DE"),size);t.FontFamily=DisplayFace;t.FontWeight=FontWeights.Bold;t.TextTrimming=TextTrimming.CharacterEllipsis;t.Margin=new Thickness(0,4,0,6);return t;
 }
 void Dashboard(){
  pad.Finish();pad.FlushLine();book=null;reading=false;root.Children.Clear();cloudBadge=null;
  bool slim=mobile||compact;
  var sidebar=new DockPanel{Width=236,HorizontalAlignment=HorizontalAlignment.Left,Background=night};
  var lake=Latveria();lake.Visibility=slim?Visibility.Collapsed:Visibility.Visible;
  var shell=new Border{Margin=new Thickness(8,9,0,9),Child=sidebar,Width=slim?68:236,ClipToBounds=true,Background=night};
  shell.SizeChanged+=(_,_)=>shell.Clip=new RectangleGeometry(new Rect(shell.RenderSize),28,28);
  Dock(root,shell,System.Windows.Controls.Dock.Left);
  var brand=new StackPanel{Orientation=Orientation.Horizontal,Margin=new Thickness(11,16,0,20)};
  var labels=new List<FrameworkElement>();
  var items=new List<Button>();
  void ResizeNav(Button b,bool small){
   var w=small?46:196;
   b.Width=w;((StackPanel)b.Content).Width=w;
  }
  flip=()=>{
   if(mobile){Choose("Koleksi",nav.Concat(Folders()).ToArray(),i=>{if(i<6)Go(i);else Go(0,Folders().ElementAt(i-6));});return;}
   compact=!compact;foreach(var item in items)ResizeNav(item,compact);lake.Visibility=compact?Visibility.Collapsed:Visibility.Visible;
   double from=shell.Width,to=compact?68:236;shell.Width=to;
   if(SystemParameters.ClientAreaAnimation){
    var slide=new DoubleAnimationUsingKeyFrames{FillBehavior=FillBehavior.Stop};
    slide.KeyFrames.Add(new DiscreteDoubleKeyFrame(from,KeyTime.FromTimeSpan(TimeSpan.Zero)));
    slide.KeyFrames.Add(new SplineDoubleKeyFrame(to,KeyTime.FromTimeSpan(TimeSpan.FromMilliseconds(335)),new KeySpline(.22,1,.36,1)));
    shell.BeginAnimation(WidthProperty,slide);
   }
   foreach(var l in labels){double v=l.Opacity;l.Opacity=compact?0:1;if(SystemParameters.ClientAreaAnimation)l.BeginAnimation(OpacityProperty,new DoubleAnimation(v,l.Opacity,TimeSpan.FromMilliseconds(compact?100:220)){FillBehavior=FillBehavior.Stop});}
  };
  Icon(brand,"\uE700","Menu",flip);
  var logo=new StackPanel{Margin=new Thickness(8,0,0,0)};labels.Add(logo);brand.Children.Add(logo);
  var word=Label("Victor Days",gold,21);word.FontFamily=DisplayFace;word.FontWeight=FontWeights.Bold;word.Margin=new Thickness(0,4,0,1);logo.Children.Add(word);
  var sub=Label("Imperial Notes",muted,12);sub.Margin=new Thickness(0);logo.Children.Add(sub);
  Dock(sidebar,brand,System.Windows.Controls.Dock.Top);
  var down=new StackPanel{Margin=new Thickness(0,5,0,14)};Dock(sidebar,down,System.Windows.Controls.Dock.Bottom);
  var links=new StackPanel();
  void Link(Panel host,string glyph,string name,Action op,bool selected=false,bool syncLink=false){
   var b=Icon(host,glyph,name,op,selected,22);b.Margin=new Thickness(10,2,10,2);b.Padding=new Thickness(0);b.Width=210;b.HorizontalAlignment=HorizontalAlignment.Left;
   var row=new StackPanel{Orientation=Orientation.Horizontal,Width=210};var ic=LibraryMark(glyph,selected);ic.Margin=new Thickness(12,0,6,0);row.Children.Add(ic);
   var label=Label(name,selected?green:text,15);label.FontFamily=ReadingFace;label.FontWeight=selected?FontWeights.Bold:FontWeights.Medium;label.MaxWidth=134;label.TextTrimming=TextTrimming.CharacterEllipsis;labels.Add(label);
   if(syncLink){
    navCloud=b;
    var column=new StackPanel{VerticalAlignment=VerticalAlignment.Center};
    label.Margin=new Thickness(10,0,0,0);column.Children.Add(label);
    navStatus=Label(network,green,11);navStatus.Margin=new Thickness(10,1,0,0);navStatus.FontFamily=ReadingFace;
    labels.Add(navStatus);column.Children.Add(navStatus);row.Children.Add(column);
   }else row.Children.Add(label);
   b.Content=row;row.ClipToBounds=true;items.Add(b);ResizeNav(b,slim);
   if(!selected){var fill=new SolidColorBrush(Color.FromArgb(0,96,208,166));b.Background=fill;
    void Light(byte a){var v=fill.Color;var c=Color.FromArgb(a,96,208,166);fill.Color=c;if(SystemParameters.ClientAreaAnimation)fill.BeginAnimation(SolidColorBrush.ColorProperty,new ColorAnimation(v,c,TimeSpan.FromMilliseconds(150)){FillBehavior=FillBehavior.Stop});}
    b.MouseEnter+=(_,_)=>Light(42);b.MouseLeave+=(_,_)=>Light(0);}
  }
  Link(down,"\uE753","Sinkronisasi",Connect,false,true);
  for(int i=0;i<6;i++){int j=i;Link(i==5?down:links,icons[i],nav[i],()=>Go(j),filter==i&&folder==null);}
  Link(down,"\uE713","Pengaturan",Settings);
  links.Children.Add(new Border{Background=edge,Height=1,Margin=new Thickness(18,18,22,16)});
  var section=Label("Folder",gold,14);section.FontWeight=FontWeights.SemiBold;section.Margin=new Thickness(25,5,0,9);links.Children.Add(section);labels.Add(section);
  foreach(var f in Folders())Link(links,"\uE8B7",f,()=>Go(0,f),folder==f);
  Link(links,"\uE8F4","Folder baru",()=>{var f=Ask("Nama folder");if(f!=null){emptyFolders.Add(f);Preferences(false);Go(0,f);}});
  links.Children.Add(lake);labels.Add(lake);
  foreach(var l in labels)l.Opacity=slim?0:1;
  sidebar.Children.Add(new ScrollViewer{Content=links,VerticalScrollBarVisibility=ScrollBarVisibility.Auto});
  var main=new DockPanel{Margin=new Thickness(mobile?6:22,14,mobile?12:24,4)};root.Children.Add(main);System.Windows.Documents.TextElement.SetFontFamily(main,ReadingFace);
  var head=new Grid{Margin=new Thickness(0,3,6,19)};Dock(main,head,System.Windows.Controls.Dock.Top);
  var find=Field("Cari buku atau folder");Input(find);find.Text=search;find.Margin=new Thickness(0);find.FontSize=14;find.BorderThickness=new Thickness(0);find.Background=Brushes.Transparent;
  var fg=new Grid{Margin=new Thickness(36,0,0,0)};fg.Children.Add(find);var hint=Label(mobile?"Cari buku":"Cari buku atau folder",muted,14);hint.IsHitTestVisible=false;hint.Visibility=search==""?Visibility.Visible:Visibility.Hidden;fg.Children.Add(hint);
  var glass=LibraryMark("\uE721",false,20);glass.HorizontalAlignment=HorizontalAlignment.Left;glass.Margin=new Thickness(14,0,0,0);glass.IsHitTestVisible=false;
  var field=new Grid();field.Children.Add(glass);field.Children.Add(fg);var clear=Icon(field,"\uE711","Hapus pencarian",()=>{find.Clear();find.Focus();});
  clear.HorizontalAlignment=HorizontalAlignment.Right;clear.FontSize=12;clear.MinHeight=38;clear.Margin=new Thickness(0);
  clear.Visibility=search==""?Visibility.Collapsed:Visibility.Visible;fg.Margin=new Thickness(35,0,42,0);
  find.KeyDown+=(_,e)=>{if(e.Key==Key.Escape&&find.Text.Length>0){find.Clear();e.Handled=true;}};
  var searchBox=Card(field);searchBox.CornerRadius=new CornerRadius(22);
  if(!mobile){
   head.ColumnDefinitions.Add(new ColumnDefinition{Width=new GridLength(1,GridUnitType.Star)});
   head.ColumnDefinitions.Add(new ColumnDefinition{Width=new GridLength(1.25,GridUnitType.Star),MaxWidth=440});
   var title=Label("Perpustakaan",text,29);title.FontFamily=DisplayFace;title.FontWeight=FontWeights.Bold;title.Margin=new Thickness(1,0,10,0);
   title.TextTrimming=TextTrimming.CharacterEllipsis;head.Children.Add(title);Grid.SetColumn(searchBox,1);
  }
  head.Children.Add(searchBox);
  var bar=new DockPanel();Dock(main,bar,System.Windows.Controls.Dock.Bottom);Detach(state);bar.Children.Add(state);UpdateStatus();
  var shelf=new StackPanel{Margin=new Thickness(0,0,6,20)};
  main.Children.Add(new ScrollViewer{Content=shelf,VerticalScrollBarVisibility=ScrollBarVisibility.Auto});
  bool first=true;
  void Render(){
   shelf.Children.Clear();var all=data.Books.Where(b=>!b.Erased&&(b.Deleted!=0)==(filter==5)&&(folder==null||b.Folder==folder)&&(filter!=3||(b.Flags&2)!=0)&&(filter!=4||(b.Flags&1)!=0)&&(filter!=2||b.LastOpen>0)&&(b.Name+" "+b.Folder).Contains(search,StringComparison.OrdinalIgnoreCase)).OrderByDescending(b=>filter==2?b.LastOpen:b.Updated).ToList();
   double space=Span-(mobile?132:330);
   if(filter==0&&folder==null&&search==""){
    var last=all.OrderByDescending(b=>b.LastOpen).FirstOrDefault();
    bool fresh=last==null,wide=space>=620;
    var feature=new Grid{Height=fresh?264:210,ClipToBounds=true};
    var frame=Card(feature);frame.CornerRadius=new CornerRadius(20);frame.Margin=new Thickness(0,0,0,12);
    frame.Background=new LinearGradientBrush(Color.FromRgb(18,38,36),Color.FromRgb(25,88,70),17);frame.BorderBrush=Hex("346051");
    if(space>=1100&&!fresh&&all.Any(v=>v!=last&&v.LastOpen>0)){
     var pair=new DockPanel();shelf.Children.Add(pair);var recent=new StackPanel{Width=320,Margin=new Thickness(18,0,0,0)};
     Dock(pair,recent,System.Windows.Controls.Dock.Right);pair.Children.Add(frame);
     var others=all.Where(v=>v!=last&&v.LastOpen>0).OrderByDescending(v=>v.LastOpen).Take(3).ToList();
     recent.Children.Add(Caption("Terakhir dibuka",16));
     foreach(var other in others){var btn=Btn(recent,other.Name,()=>Open(other));btn.Content=new TextBlock{Text=other.Name,MaxWidth=268,TextTrimming=TextTrimming.CharacterEllipsis};}
    }else shelf.Children.Add(frame);
    if(first)Arrive(frame,0);
    var art=new Canvas{Width=385,HorizontalAlignment=HorizontalAlignment.Right,IsHitTestVisible=false};
    feature.Children.Add(art);
    for(int i=0;i<6;i++){
     var circle=new System.Windows.Shapes.Ellipse{Width=350+i*49,Height=350+i*49,Stroke=gold,Opacity=.12-i*.015,StrokeThickness=1};
     Canvas.SetLeft(circle,32-i*26);Canvas.SetTop(circle,-85-i*17);art.Children.Add(circle);
    }
    if(wide){
     void Place(FrameworkElement obj,int x,int y,int angle){
      obj.RenderTransform=new RotateTransform(angle);obj.RenderTransformOrigin=new Point(.5,.5);Canvas.SetLeft(obj,x);Canvas.SetTop(obj,y);art.Children.Add(obj);
     }
     if(fresh){
      Place(new Cover(Book.Blank("Jurnal",1),142,3),187,47,14);
      Place(new Cover(Book.Blank("Ide",2),142,1),45,49,-14);
      Place(new Cover(Book.Blank("Catatan",0),159,0),112,28,-3);
     }else{
      Place(new Mini(last.Pages[last.Last],236,318),97,27,8);
      Place(new Cover(last,129),14,25,-9);
     }
     if(SystemParameters.ClientAreaAnimation){
      var drift=new TranslateTransform();art.RenderTransform=drift;
      art.Loaded+=(_,_)=>drift.BeginAnimation(TranslateTransform.YProperty,new DoubleAnimation(0,-5,TimeSpan.FromSeconds(4.4)){AutoReverse=true,RepeatBehavior=new RepeatBehavior(2),EasingFunction=new SineEase{EasingMode=EasingMode.EaseInOut},FillBehavior=FillBehavior.Stop});
     }
    }
    var details=new StackPanel{Margin=new Thickness(mobile?18:32,0,wide?390:18,0),VerticalAlignment=VerticalAlignment.Center};
    var kicker=Label(fresh?"Victor Days":"Lanjutkan menulis",gold,15);kicker.FontWeight=FontWeights.SemiBold;kicker.Margin=new Thickness(0,0,0,7);details.Children.Add(kicker);
    var title=Serif(fresh?"Ruang catatan Anda":last.Name,wide?36:27);details.Children.Add(title);
    var meta=Label(fresh?"Pilih sampul dan kertas untuk buku pertama Anda.":"Halaman "+(last.Last+1)+" dari "+last.Pages.Count+(last.Folder==""?"":"     /     "+last.Folder),Hex("BFD9D0"),14);
    meta.TextTrimming=TextTrimming.CharacterEllipsis;meta.Margin=new Thickness(0,0,0,14);details.Children.Add(meta);
    var acts=new WrapPanel();details.Children.Add(acts);
    var go=Btn(acts,fresh?"Buat buku pertama":"Buka halaman   →",()=>{if(fresh)NewBook();else Open(last);});go.FontSize=14;go.Foreground=night;go.Background=green;go.Margin=new Thickness(0,3,9,3);go.Padding=new Thickness(17,4,17,4);
    feature.Children.Add(details);
    if(fresh){
     shelf.Children.Add(Serif("Mulai dari kertas",23));
     var papers=new UniformGrid{Columns=space<590?2:space<820?3:5,Margin=new Thickness(-7,11,-7,5)};shelf.Children.Add(papers);
     if(first)Arrive(papers,160);
     foreach(int p in new[]{0,1,2,3,4,5,6,7,14,17}){
      var tile=Btn(papers,Papers[p],()=>WithPaper(p));tile.Margin=new Thickness(7);tile.Background=night;tile.Padding=new Thickness(8,10,8,9);Lift(tile);
      var content=new StackPanel();content.Children.Add(new Viewbox{Height=92,StretchDirection=StretchDirection.DownOnly,Child=new Mini(Book.Blank("",p).Pages[0],150,96)});var caption=Label(Papers[p],text,13);caption.HorizontalAlignment=HorizontalAlignment.Center;content.Children.Add(caption);tile.Content=content;
     }
     return;
    }
    var pins=all.Where(x=>(x.Flags&2)!=0).Take(space<580?2:3).ToList();if(pins.Count>0){
     shelf.Children.Add(Caption("Disematkan",15));var pinrow=new UniformGrid{Columns=space<580?2:3,Margin=new Thickness(-6,0,-6,12)};shelf.Children.Add(pinrow);if(first)Arrive(pinrow,90);
     foreach(var x in pins){var pb=Btn(pinrow,x.Name,()=>Open(x));pb.Margin=new Thickness(6,0,6,0);pb.Background=Hex("132820");pb.Padding=new Thickness(10,9,10,9);Lift(pb);
      var strip=new DockPanel{Width=Math.Max(120,space/pinrow.Columns-45)};
      Dock(strip,new Cover(x,34),System.Windows.Controls.Dock.Left);var name=Label(x.Name,text,14);name.TextTrimming=TextTrimming.CharacterEllipsis;strip.Children.Add(name);pb.Content=strip;}
    }
   }
   if(filter==0&&folder==null&&search==""&&all.Count>0)Quick(shelf,space);
   var header=new DockPanel();shelf.Children.Add(header);var layout=new StackPanel{Orientation=Orientation.Horizontal};Dock(header,layout,System.Windows.Controls.Dock.Right);
   Icon(layout,"\uE80A","Galeri",()=>{gridMode=true;Render();},gridMode);Icon(layout,"\uE8FD","Daftar",()=>{gridMode=false;Render();},!gridMode);
   header.Children.Add(Caption(search!=""?"Hasil pencarian":folder??(filter==0?"Koleksi buku":nav[filter])));
   if(all.Count==0){
    shelf.Children.Add(WrapText(search!=""?"Tidak ada judul atau folder yang cocok.":filter==0?"Buat buku pertama atau buka Sinkronisasi di sidebar.":"Belum ada buku di sini.",muted));
    if(filter==0&&search==""){var actions=Row(shelf);Btn(actions,"Buat buku",NewBook);}return;
   }
   int cols=gridMode?Math.Clamp((int)(space/174),2,6):1;double width=Math.Floor(space/cols);
   var list=new UniformGrid{Columns=cols,Margin=new Thickness(-8,5,-8,0)};shelf.Children.Add(list);if(first)Arrive(list,160);
   foreach(var b in all){
    if(!gridMode){LibraryRow(list,b,space);continue;}
    var tile=new StackPanel{Margin=new Thickness(8,5,8,13)};
    list.Children.Add(tile);var open=Btn(tile,b.Name,()=>{if(b.Deleted!=0)Options(b);else Open(b);});open.Padding=new Thickness(0);open.Margin=new Thickness(0);open.Background=Brushes.Transparent;
    var wrap=new StackPanel{Orientation=Orientation.Horizontal};wrap.Children.Add(new Cover(b,gridMode?Math.Min(width-18,212):62));
    open.Content=wrap;Lift(open);open.MouseRightButtonUp+=(_,e)=>{e.Handled=true;Options(b);};
    var line=new DockPanel();tile.Children.Add(line);var dots=Icon(null,"\uE712","Pilihan "+b.Name,()=>Options(b));Dock(line,dots,System.Windows.Controls.Dock.Right);
    var label=Label((b.Conflict?"Salinan · ":"")+b.Name,text,14);label.Margin=new Thickness(0);label.TextTrimming=TextTrimming.CharacterEllipsis;label.ToolTip=b.Name;line.Children.Add(label);
    var note=Label((b.Pending!=""?"Lokal · ":"")+b.Pages.Count+" hal. "+(b.Folder==""?"":" · "+b.Folder),muted,12);note.Margin=new Thickness(0);note.TextTrimming=TextTrimming.CharacterEllipsis;tile.Children.Add(note);
   }
  }
  find.TextChanged+=(_,_)=>{search=find.Text.Trim();clear.Visibility=find.Text==""?Visibility.Collapsed:Visibility.Visible;hint.Visibility=find.Text==""?Visibility.Visible:Visibility.Hidden;Render();};Render();first=false;
 }
 internal ScrollViewer CoverPanel(Book b,out Func<int> result){
  int chosen=b.Cover;var list=new WrapPanel();var grid=new ScrollViewer{Content=list,Height=335};
  for(int j=0;j<52;j++){
   int n=j;var c=Btn(list,"Sampul "+(j+1),()=>{});c.Padding=new Thickness(5);c.Margin=new Thickness(2);c.Content=new Cover(b,79,j);c.Background=j==chosen?green:night;
   c.Click+=(_,_)=>{((Button)list.Children[chosen]).Background=night;chosen=n;c.Background=green;};
  }
  result=()=>chosen;return grid;
 }
 bool CoverChoice(Book b){
  var grid=CoverPanel(b,out var choice);
  if(!Dialog("Pilih sampul",grid,"Gunakan"))return false;b.Cover=choice();return true;
 }
 async void Purge(Book b){
  if(busy||syncing){Notice("Tunggu sebentar","Coba lagi setelah sinkronisasi selesai.");return;}
  if(!Dialog("Hapus permanen?",WrapText("“"+b.Name+"” tidak dapat dipulihkan dari Sampah. Penghapusan ikut disinkronkan. Cadangan ekspor dan riwayat terenkripsi di server tetap ada.",text),"Hapus permanen"))return;
  if(busy||syncing||!data.Books.Contains(b)||b.Deleted<=0||b.Erased)return;
  busy=true;root.IsEnabled=false;
  try{
   await Drain();var marker=b.Marker();
   await Task.Run(()=>vault.Save(marker));
   data.Books[data.Books.IndexOf(b)]=marker;tabs.Remove(b);changes.Remove(b);
   localStatus=marker.Pending==""?"Buku dihapus permanen":"Buku dihapus · menunggu sinkronisasi";
   checkAt=DateTime.UtcNow;Dashboard();
  }catch{Notice("Penghapusan tertunda","Periksa ruang penyimpanan dan coba lagi.");}
  finally{busy=false;root.IsEnabled=true;}
 }
 void Options(Book b){
  if(b.Deleted!=0){Choose(b.Name,new[]{"Pulihkan buku","Hapus permanen"},i=>{if(i==1){Purge(b);return;}if(!data.Books.Contains(b)||b.Erased)return;b.Deleted=0;Touch(b);Go(0);});return;}
  Choose(b.Name,new[]{"Ubah judul","Ganti sampul",(b.Flags&2)==0?"Sematkan":"Lepas sematan",(b.Flags&1)==0?"Favorit":"Hapus dari favorit","Pindah folder","Duplikasi","Pindah ke Sampah"},i=>{
   switch(i){
    case 0:var name=Ask("Ubah judul",b.Name);if(name==null)return;b.Name=name;break;
    case 1:if(!CoverChoice(b))return;break;
    case 2:b.Flags^=2;break;
    case 3:b.Flags^=1;break;
    case 4:var folders=Folders().ToArray();Choose("Pindah folder",new[]{"Tanpa folder","Folder baru"}.Concat(folders).ToArray(),j=>{var target=j==0?"":j==1?Ask("Nama folder"):folders[j-2];if(target==null)return;b.Folder=target;Touch(b);Dashboard();});return;
    case 5:var copy=b.Snapshot();copy.Id=copy.Local=Guid.NewGuid().ToString();copy.Seen.Clear();copy.Rev="";copy.Name=("Salinan "+b.Name)[..Math.Min(128,b.Name.Length+8)];data.Books.Add(copy);Touch(copy);Go(0);return;
    case 6:if(!Confirm("Pindah ke Sampah?",b.Name+" dapat dipulihkan dari Sampah."))return;b.Deleted=DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();tabs.Remove(b);break;
   }Touch(b);Dashboard();
  });
 }
}
