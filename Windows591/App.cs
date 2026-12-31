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

partial class Desk:Window {
 static Brush Hex(string h)=>(Brush)new BrushConverter().ConvertFromString("#"+h);
 static Brush gold=Hex("E8C88E"),text=Hex("EBF3EC"),muted=Hex("A5C1B7"),green=Hex("6EE1B4"),dark=Hex("10271F");
 readonly Pad pad=new();
 readonly ScrollViewer scroll=new(){HorizontalScrollBarVisibility=ScrollBarVisibility.Auto,VerticalScrollBarVisibility=ScrollBarVisibility.Auto,CanContentScroll=false};
 readonly TextBlock info=Label("Siap menulis",muted),pages=Label("",text),scale=Label("",muted),state=Label("",gold);
 readonly DockPanel root=new();
 readonly WrapPanel tools=new(){Background=dark};

 Archive data=new();Book book;int index;double zoom=0.6;
 bool busy,fit=true;

 static TextBlock Label(string s,Brush color,int size=13)=>new(){Text=s,FontSize=size,Foreground=color,VerticalAlignment=VerticalAlignment.Center,Margin=new Thickness(10,5,10,5)};
 static Button Btn(Panel host,string name,Action op,string tip="",double radius=7){
  var b=new Button{Content=name,Background=Hex("1C3C32"),Foreground=text,FontWeight=FontWeights.SemiBold,Margin=new Thickness(3,5,3,5),MinHeight=44,MinWidth=44,Padding=new Thickness(11,4,11,4),BorderThickness=new Thickness(0),Cursor=Cursors.Hand};
  var template=new ControlTemplate(typeof(Button));
  var border=new FrameworkElementFactory(typeof(Border));border.SetValue(Border.CornerRadiusProperty,new CornerRadius(radius));border.SetValue(Border.BackgroundProperty,new TemplateBindingExtension(Control.BackgroundProperty));border.SetValue(Border.PaddingProperty,new TemplateBindingExtension(Control.PaddingProperty));
  var presenter=new FrameworkElementFactory(typeof(ContentPresenter));presenter.SetValue(FrameworkElement.HorizontalAlignmentProperty,HorizontalAlignment.Center);presenter.SetValue(FrameworkElement.VerticalAlignmentProperty,VerticalAlignment.Center);border.AppendChild(presenter);template.VisualTree=border;
  foreach(var p in new[]{(UIElement.IsMouseOverProperty,.84),(Button.IsPressedProperty,.62)}){var t=new Trigger{Property=p.Item1,Value=true};t.Setters.Add(new Setter(OpacityProperty,p.Item2));template.Triggers.Add(t);}b.Template=template;
  b.ToolTip=tip==""?name:tip;b.Click+=(_,_)=>op();System.Windows.Automation.AutomationProperties.SetName(b,b.ToolTip.ToString());host?.Children.Add(b);return b;
 }
 readonly List<Book> tabs=new();
 Button cloudBadge;
 int filter=0;bool compact,showThumbs=true,reading,gridMode=true;
 string folder=null,search="";
 double Span=>ActualWidth>100?ActualWidth:Width;
 bool mobile=>Span<840;
 public Desk(bool test=false){
  Title="Victor Days Notes  •  Imperial 5.9.1";Chrome.Attach(this);
  var ico=Path.Combine(AppContext.BaseDirectory,"VictorDays.ico");if(File.Exists(ico))base.Icon=BitmapFrame.Create(new Uri(ico));Width=1280;Height=860;MinWidth=525;MinHeight=475;
  WindowStartupLocation=WindowStartupLocation.CenterScreen;FontFamily=new FontFamily("Segoe UI");FontSize=14;
  Emerald.Apply(root);Background=root.Background=Hex("080F0C");Foreground=text;Content=root;
  if(!test){WindowState=WindowState.Maximized;StartStorage(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"VictorDays","Imperial5"));Closing+=Stop;}
  else{
   int i=0;foreach(var name in new[]{"Kimia XI","Informatika X","OSN Kimia","ROOT-CORE","Jurnal Guru"}){
    var sample=Book.Blank(name,3);sample.Cover=i++;sample.Flags=i<4?2:0;sample.Folder=i<3?name.Split(' ')[0]:"Penelitian";sample.Updated=DateTime.UtcNow.AddMinutes(-i).Ticks;data.Books.Add(sample);
   }
  }
  scroll.Content=new Border{Child=pad,Margin=new Thickness(14,12,14,120),HorizontalAlignment=HorizontalAlignment.Center,VerticalAlignment=VerticalAlignment.Top};
  scroll.Background=Hex("0C1914");pad.Viewport=scroll;pad.Zoom=Magnify;pad.Report=s=>info.Text=s;pad.Dirty=()=>{if(book!=null)Touch(book);};pad.OnlyPen=false;Preferences(true);
  scroll.PreviewMouseWheel+=(_,e)=>{if(Keyboard.Modifiers.HasFlag(ModifierKeys.Control)){Magnify(e.Delta>0?1.12:.89,e.GetPosition(scroll));e.Handled=true;}};
  scroll.SizeChanged+=(_,_)=>{if(fit)Fit();};
  var resize=new System.Windows.Threading.DispatcherTimer{Interval=TimeSpan.FromMilliseconds(170)};
  resize.Tick+=(_,_)=>{resize.Stop();if(busy||modal||closing||pad.Active)return;if(book==null)Dashboard();else Editor(false);};
  SizeChanged+=(_,_)=>{resize.Stop();resize.Start();};
  PreviewTouchDown+=(_,e)=>{if(book!=null&&pad.Blocked&&!pad.NoTouch)e.Handled=true;};
  PreviewKeyDown+=(_,e)=>{
   if(busy||Keyboard.FocusedElement is TextBox)return;
   bool ctrl=Keyboard.Modifiers==ModifierKeys.Control;
   if(ctrl&&e.Key==Key.S)Transfer(true);else if(ctrl&&e.Key==Key.O)Transfer(false);else if(ctrl&&e.Key==Key.N)NewBook();
   else if(book==null)return;
   else if(ctrl&&e.Key==Key.W)CloseTab(book);else if(ctrl&&e.Key==Key.Z)pad.Undo();else if(ctrl&&e.Key==Key.Y)pad.Undo(true);
   else if(ctrl&&e.Key==Key.C)pad.Transform("Salin");else if(ctrl&&e.Key==Key.V)pad.Transform("Tempel");
   else if(e.Key==Key.F11||e.Key==Key.Escape&&reading)FocusView();
   else if(e.Key==Key.Escape)Dashboard();else if(e.Key==Key.PageDown)Move(1);else if(e.Key==Key.PageUp)Move(-1);
   else if(e.Key==Key.P)Tool(4);else if(e.Key==Key.E)Tool(2);else if(e.Key==Key.L)Tool(3);else return;e.Handled=true;
  };
  Dashboard();
 }
 static TextBlock WrapText(string t,Brush color)=>new(){Text=t,TextWrapping=TextWrapping.Wrap,Foreground=color,Margin=new Thickness(10,8,10,12),LineHeight=21};
 static TextBox Field(string tip)=>new(){ToolTip=tip,MaxLength=128};
 static void Input(Control c){c.Background=Hex("0A1712");c.Foreground=text;c.BorderBrush=Hex("416358");c.VerticalContentAlignment=VerticalAlignment.Center;c.Padding=new Thickness(10,4,10,4);c.Margin=new Thickness(9,4,9,7);c.MinHeight=42;if(c is TextBox t)t.CaretBrush=green;if(c is PasswordBox p)p.CaretBrush=green;}
 bool Dialog(string title,UIElement child,string ok="OK",bool cancel=true){
  var box=new StackPanel{Margin=new Thickness(15)};
  var dlg=new Window{Title=title,Owner=this,Width=Math.Min(490,Span-26),SizeToContent=SizeToContent.Height,MaxHeight=Math.Max(420,ActualHeight-30),Background=dark,Foreground=text,WindowStartupLocation=WindowStartupLocation.CenterOwner,ResizeMode=ResizeMode.NoResize,Content=new ScrollViewer{Content=box,VerticalScrollBarVisibility=ScrollBarVisibility.Auto}};
  dlg.Icon=base.Icon;Emerald.Apply(dlg);Chrome.Attach(dlg);
  box.Children.Add(Label(title,gold,21));box.Children.Add(child);var row=Row(box);row.HorizontalAlignment=HorizontalAlignment.Right;
  if(cancel)Btn(row,"Batal",dlg.Close).IsCancel=true;
  if(ok!=null){var b=Btn(row,ok,()=>dlg.DialogResult=true);bool destructive=ok=="Hapus permanen";b.IsDefault=!destructive;b.Background=destructive?Hex("A93535"):green;b.Foreground=destructive?Brushes.White:dark;}
  modal=true;try{return dlg.ShowDialog()==true;}finally{modal=false;}
 }
 void Notice(string title,string body)=>Dialog(title,WrapText(body,text),"Tutup",false);
 bool Confirm(string title,string body)=>Dialog(title,WrapText(body,text),"Lanjutkan");
 void Choose(string title,string[] items,Action<int> run,string detail=""){
  int result=-1;var box=new StackPanel();if(detail!="")box.Children.Add(WrapText(detail,muted));
  for(int j=0;j<items.Length;j++){int n=j;var b=Btn(box,items[n],()=>{result=n;Window.GetWindow(box).Close();});b.Margin=new Thickness(5,3,5,3);if(items[n]=="Hapus permanen"){b.Background=Hex("402021");b.Foreground=Hex("FFABA2");}}
  Dialog(title,box,null);if(result>=0)run(result);
 }
 static StackPanel Row(Panel p){var row=new StackPanel{Orientation=Orientation.Horizontal};p.Children.Add(row);return row;}
 string Ask(string title,string value=""){
  var t=Field(title);Input(t);t.Text=value;t.Loaded+=(_,_)=>{t.Focus();t.SelectAll();};
  return Dialog(title,t,"Simpan")&&t.Text.Trim().Length>0?t.Text.Trim():null;
 }
 void NewBook()=>WithPaper(1);
 void WithPaper(int paper){
  var name=Ask("Judul buku");if(name==null)return;
  var b=Book.Blank(name,paper);b.Folder=folder??"";b.Cover=data.Books.Count%52;
  if(!CoverChoice(b))return;data.Books.Add(b);Touch(b);Open(b);
 }
 async void Transfer(bool save){
  if(busy||syncing){Notice("Tunggu sebentar","Proses lain masih berlangsung.");return;}
  pad.Finish();
  if(save&&!data.Books.Any(b=>b.Deleted==0)){Notice("Koleksi kosong","Buat buku terlebih dahulu.");return;}
  FileDialog dlg=save?new SaveFileDialog{FileName="Victor-"+DateTime.Now.ToString("yyyyMMdd-HHmmss")+".vdb"}:new OpenFileDialog();
  dlg.Filter="Victor Days |*.vdb";modal=true;bool picked=dlg.ShowDialog(this)==true;modal=false;if(!picked)return;string path=dlg.FileName;
  if(save&&File.Exists(path)){Notice("Salinan aman","Pilih nama berkas baru.");return;}
  var panel=new StackPanel();panel.Children.Add(WrapText(save?"Ekspor seluruh buku aktif. Simpan frasa terpisah, minimal 16 karakter.":"Impor sebagai salinan baru. Jika cloud aktif, salinan akan ikut diunggah. Gunakan frasa cadangan.",muted));
  var first=new PasswordBox();var again=new PasswordBox();Input(first);Input(again);panel.Children.Add(first);
  if(save){panel.Children.Add(Label("Ulangi frasa",text));panel.Children.Add(again);}
  if(!Dialog(save?"Ekspor VDB":"Impor VDB",panel,save?"Ekspor":"Impor"))return;
  string pwd=first.Password;if(pwd.Length<16||save&&pwd!=again.Password){Notice("Periksa frasa","Minimal 16 karakter dan kedua isian harus sama saat ekspor.");return;}
  try{
   busy=true;root.IsEnabled=false;
   if(save){var snap=new Archive{Books=data.Books.Where(b=>b.Deleted==0).Select(b=>b.Snapshot()).ToList()};await Task.Run(()=>snap.Save(path,pwd));}
   else{var incoming=await Task.Run(()=>Archive.Open(path,pwd));foreach(var b in incoming.Books){b.Raw=null;b.Id=Guid.NewGuid().ToString();data.Books.Add(b);Touch(b);}await Drain();Dashboard();}
   Notice(save?"Salinan diverifikasi":"Buku diimpor",Path.GetFileName(path));
  }catch(Exception ex){Notice("Transfer belum selesai",Safe(ex));}finally{root.IsEnabled=true;busy=false;}
 }
 public void EditorTest(){Open(data.Books[1]);Open(data.Books[0]);book.Append();Move(1);Move(-1);Tool(3);Tool(4);Fit();}
 Point Center()=>new(scroll.ViewportWidth/2,scroll.ViewportHeight/2);
 void Fit(){fit=true;ApplyZoom((scroll.ActualWidth-82)/1000);}
 void ApplyZoom(double z){zoom=Math.Clamp(z,.28,3);scale.Text=zoom.ToString("P0");pad.LayoutTransform=new ScaleTransform(zoom,zoom);}
 void Magnify(double k,Point p){
  fit=false;double old=zoom;ApplyZoom(zoom*k);scroll.ScrollToHorizontalOffset((scroll.HorizontalOffset+p.X)*zoom/old-p.X);scroll.ScrollToVerticalOffset((scroll.VerticalOffset+p.Y)*zoom/old-p.Y);
 }
}
class App {
 [STAThread] static int Main(string[] args){
  AppContext.SetSwitch("Switch.System.Windows.Input.Stylus.EnablePointerSupport",true);
  if(args.Length>0&&args[0]=="test")return Checks.Run(args);
  using var mutex=new System.Threading.Mutex(true,"Local\\VictorDaysImperial5",out bool first);
  if(!first){MessageBox.Show("Victor Days sudah berjalan.");return 0;}
  var app=new Application();return app.Run(new Desk());
 }
}
