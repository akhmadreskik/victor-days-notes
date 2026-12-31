using System;
using System.Linq;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Threading.Tasks;
partial class Desk {
 double panelWidth=166;
 static readonly string[] modes={"OFF","Natural","Smart","Elegant"};
 void Modes(){
  Choose("Rapikan tulisan",new[]{"Nonaktif","Natural · haluskan goresan","Smart · selaraskan satu baris","Elegant · perapian lebih kuat"},i=>{
   pad.Finish();pad.Forget();pad.Mode=i;Preferences(false);Editor(false);
  },"Smart dan Elegant bekerja sesudah jeda menulis. Gunakan lasso untuk tulisan lama. Periksa rumus dan simbol. Ctrl+Z mengembalikan perubahan.");
 }
 async void CloseTab(Book target,FrameworkElement tab=null){
  if(busy||target==null||!tabs.Contains(target))return;
  if(syncing){Notice("Sinkronisasi","Tunggu proses selesai lalu tutup tab.");return;}
  pad.Finish();pad.FlushLine();busy=true;root.IsEnabled=false;
  try{
   await Drain();
   if(tab!=null&&SystemParameters.ClientAreaAnimation){
    tab.BeginAnimation(OpacityProperty,new DoubleAnimation(1,0,TimeSpan.FromMilliseconds(130)));
    await Task.Delay(135);
   }
   tabs.Remove(target);
   if(book!=target){Editor(false);return;}
   if(tabs.Count==0){if(reading)WindowStyle=WindowStyle.SingleBorderWindow;Dashboard();}
   else Open(tabs[^1]);
  }catch{Notice("Tab tetap terbuka","Penyimpanan belum berhasil. Periksa ruang disk.");}
  finally{root.IsEnabled=true;busy=false;}
 }
 void BookTabs(DockPanel h){

  var docs=new StackPanel{Orientation=Orientation.Horizontal};
  var sc=new ScrollViewer{Content=docs,VerticalScrollBarVisibility=ScrollBarVisibility.Disabled,HorizontalScrollBarVisibility=ScrollBarVisibility.Hidden,PanningMode=PanningMode.HorizontalOnly};
  sc.PreviewMouseWheel+=(_,e)=>{sc.ScrollToHorizontalOffset(sc.HorizontalOffset-e.Delta);e.Handled=true;};h.Children.Add(sc);
  var plus=Icon(docs,"\uE710","Buku baru",NewBook);docs.Children.Remove(plus);
  foreach(var b in tabs.AsEnumerable().Reverse()){
   var group=new StackPanel{Orientation=Orientation.Horizontal};
   var pill=new Border{Background=b==book?tint:night,CornerRadius=new CornerRadius(10),Child=group,Margin=new Thickness(2,4,2,4)};
   docs.Children.Add(pill);
   var tab=Btn(group,b.Name,()=>{if(b==book)PageMenu();else Open(b);});tab.Background=Brushes.Transparent;tab.Padding=new Thickness(2);tab.Margin=new Thickness(0);
   var caption=Label(b.Name,b==book?green:text,17);caption.FontFamily=DisplayFace;caption.FontWeight=FontWeights.Bold;caption.MaxWidth=mobile?108:150;caption.TextTrimming=TextTrimming.CharacterEllipsis;tab.Content=caption;
   var close=Icon(group,"\uE711","Tutup "+b.Name,()=>CloseTab(b,pill));close.FontSize=13;close.Foreground=muted;
  }
  docs.Children.Add(plus);
 }
 internal void SingleShelf(){
  data.Books.RemoveRange(1,data.Books.Count-1);data.Books[0].Flags=0;data.Books[0].Name="Project Myself";gridMode=false;compact=false;Dashboard();
 }
 void PageRail(){
  var strip=new DockPanel{Width=panelWidth,Background=night};Dock(root,strip,System.Windows.Controls.Dock.Right);
  var resize=new Thumb{Width=9,Cursor=System.Windows.Input.Cursors.SizeWE,ToolTip="Geser untuk mengubah lebar panel"};
  var bar=new FrameworkElementFactory(typeof(Border));bar.SetValue(Border.BackgroundProperty,edge);
  resize.Template=new ControlTemplate(typeof(Thumb)){VisualTree=bar};
  Dock(root,resize,System.Windows.Controls.Dock.Right);
  resize.DragDelta+=(_,e)=>strip.Width=panelWidth=Math.Clamp(strip.Width-e.HorizontalChange,134,Math.Min(300,Span*.32));
  resize.DragCompleted+=(_,_)=>Preferences(false);
  var head=new DockPanel();Dock(strip,head,System.Windows.Controls.Dock.Top);
  Dock(head,Icon(null,"\uE711","Sembunyikan panel",()=>{showThumbs=false;Editor(false);}),System.Windows.Controls.Dock.Right);
  var heading=Label("Halaman",text,16);heading.FontFamily=DisplayFace;heading.FontWeight=FontWeights.Bold;heading.Margin=new Thickness(6,0,0,0);head.Children.Add(heading);
  Dock(strip,Btn(null,"+ Halaman",Append),System.Windows.Controls.Dock.Bottom);
  var thumbs=new StackPanel();var sc=new ScrollViewer{Content=thumbs,VerticalScrollBarVisibility=ScrollBarVisibility.Auto};strip.Children.Add(sc);
  Button active=null;
  int first=Math.Max(0,index-4),last=Math.Min(index+7,book.Pages.Count);
  if(first>0)Btn(thumbs,"↑  Sebelumnya",()=>GoPage(first-1));
  for(int j=first;j<last;j++){
   int k=j;var btn=Btn(thumbs,"Halaman "+(k+1),()=>GoPage(k));btn.Padding=new Thickness(6);var column=new StackPanel();
   var page=book.Pages[k];column.Children.Add(new Mini(page,100,page.Format%2==0?141:71));var label=Label((k+1)+(page.Bookmark==1?"   ★":""),k==index?green:text,12);
   label.HorizontalAlignment=HorizontalAlignment.Center;column.Children.Add(label);
   btn.Content=new Viewbox{Child=column,Stretch=Stretch.Uniform,MaxWidth=235};btn.Background=k==index?tint:night;if(k==index)active=btn;
  }
  if(last<book.Pages.Count)Btn(thumbs,"Berikutnya ↓",()=>GoPage(last));
  sc.Loaded+=(_,_)=>active?.BringIntoView();
 }
 void LibraryRow(Panel list,Book b,double space){
  var row=new DockPanel{Margin=new Thickness(8,4,8,4),Background=night};list.Children.Add(row);
  Dock(row,Icon(null,"\uE712","Pilihan "+b.Name,()=>Options(b)),System.Windows.Controls.Dock.Right);
  if(space>680)Dock(row,Label(b.Pages.Count+" hal.    ·    "+(b.Pending!=""?"Lokal":b.Owner!=""?"Cloud":"Perangkat"),muted),System.Windows.Controls.Dock.Right);
  var btn=Btn(null,b.Name,()=>{if(b.Deleted!=0)Options(b);else Open(b);});btn.HorizontalAlignment=HorizontalAlignment.Left;btn.Background=Brushes.Transparent;
  var line=new StackPanel{Orientation=Orientation.Horizontal};line.Children.Add(new Cover(b,48));var detail=new StackPanel{VerticalAlignment=VerticalAlignment.Center};
  var name=Label((b.Conflict?"Salinan · ":"")+b.Name,text,17);name.FontWeight=FontWeights.SemiBold;name.MaxWidth=Math.Max(110,space-340);name.TextTrimming=TextTrimming.CharacterEllipsis;detail.Children.Add(name);
  var sub=Label((b.Folder==""?"Tanpa folder":b.Folder)+"   ·   Halaman "+(b.Last+1)+" dari "+b.Pages.Count,muted,13);
  sub.MaxWidth=Math.Max(120,space-320);sub.TextTrimming=TextTrimming.CharacterEllipsis;detail.Children.Add(sub);line.Children.Add(detail);btn.Content=line;row.Children.Add(btn);Lift(btn);
 }
 void Quick(Panel shelf,double space){
  var header=new DockPanel{Margin=new Thickness(0,14,0,6)};shelf.Children.Add(header);
  Dock(header,Btn(null,"Semua kertas",()=>Choose("Jenis kertas",Papers,WithPaper)),System.Windows.Controls.Dock.Right);
  header.Children.Add(Caption("Mulai catatan",17));
  var cards=new UniformGrid{Columns=space>820?6:space>490?4:3};shelf.Children.Add(cards);
  foreach(int n in new[]{0,1,2,3,4,17}.Take(cards.Columns)){
   var b=Btn(cards,Papers[n],()=>WithPaper(n));b.Background=night;b.Padding=new Thickness(6,10,6,4);
   var v=new StackPanel();v.Children.Add(SampleSheet(n));var label=Label(Papers[n],text,14);label.FontWeight=FontWeights.SemiBold;label.HorizontalAlignment=HorizontalAlignment.Center;v.Children.Add(label);b.Content=new Viewbox{Child=v,MaxHeight=106};Lift(b);
  }
 }
}
