using System;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Media;
using System.Linq;
partial class Desk {
 static readonly string[] Colors54="000000 202124 41434B 61636C 81838C A1A4AD BDC1C8 D8DBE0 F4F1DE FFFFFF FAD6DA FAE3D6 FAF0D6 EFFAD6 D6FAE5 D6FAF8 D6EFFA D6E2FA E5D6FA FAD6EF F4A9B0 F4C4A9 F4DFA9 DEF4A9 A9F4C8 A9F4F1 A9DCF4 A9C2F4 C8A9F4 F4A9DE EE7783 EEA377 EECC77 CAEE77 77EEA9 77EEE8 77C8EE 779FEE A977EE EE77CA E94959 E98449 E9BB49 B9E949 49E98C 49E9E1 49B6E9 497EE9 8C49E9 E949B9 DE1B2F DE631B DEA71B A4DE1B 1BDE6D 1BDED5 1BA1DE 1B5CDE 6D1BDE DE1BA4 B51626 B55016 B58816 85B516 16B558 16B5AD 1683B5 164BB5 5816B5 B51685 8D111E 8D3F11 8D6A11 688D11 118D45 118D87 11668D 113A8D 45118D 8D1168 640C15 642C0C 644B0C 4A640C 0C6431 0C645F 0C4864 0C2A64 310C64 640C4A".Split(' ');
 static string Code(int c)=>(c&0xffffff).ToString("X6");
 void ApplyInk(string code){
  pad.Ink=unchecked((int)(0xff000000u|Convert.ToUInt32(code,16)));
  if(pad.Lasso&&pad.Selected.Count>0)pad.Transform("Warna");
  if(pad.Erase){Tool(4);return;}Editor(false);
 }
 void Swatches(Panel row){
  var quick=new[]{"000000","19294F","187E52","BD3846","EAB92D","FFFFFF"};
  string active=Code(pad.Ink);if(!quick.Contains(active))quick[1]=active;
  foreach(string c in quick){
   var b=Icon(row,"","Tinta #"+c,()=>ApplyInk(c));
   b.Content=new System.Windows.Shapes.Ellipse{Width=23,Height=23,Fill=Hex(c),Stroke=c==active?green:muted,StrokeThickness=c==active?3:1};
  }
  var more=Btn(row,"Palet",Palette,"90 warna dan warna khusus");more.FontFamily=ReadingFace;more.FontSize=14;more.Background=tint;more.Foreground=green;
  var smooth=Btn(row,"Rapikan · "+modes[pad.Mode],Modes,"Atur perapian tulisan");smooth.FontFamily=ReadingFace;smooth.FontSize=14;smooth.Background=pad.Smooth?green:night;smooth.Foreground=pad.Smooth?night:text;
 }
 void Palette(){
  var box=ColorPanel(out var input);
  if(Dialog("Palet tinta",box,"Gunakan")){
   string code=input.Text.Trim().TrimStart('#');
   if(!Valid(code)){Notice("Warna belum valid","Masukkan enam digit HEX, misalnya #000000.");return;}
   ApplyInk(code);
  }
 }
 static bool Valid(string c)=>c.Length==6&&c.All(Uri.IsHexDigit);
 StackPanel ColorPanel(out TextBox input){
  var box=new StackPanel();
  var top=new DockPanel{Margin=new Thickness(5,6,5,12)};box.Children.Add(top);
  var sample=new Border{Width=85,Height=44,BorderBrush=muted,BorderThickness=new Thickness(1),CornerRadius=new CornerRadius(8)};
  Dock(top,sample,System.Windows.Controls.Dock.Left);Dock(top,Label("HEX",muted),System.Windows.Controls.Dock.Left);
  var code=Field("Warna HEX");input=code;Input(code);code.MaxLength=7;code.Margin=new Thickness(0);top.Children.Add(code);
  var grid=new UniformGrid{Columns=10,Margin=new Thickness(0,0,0,10)};box.Children.Add(grid);
  var rings=new System.Collections.Generic.Dictionary<string,Border>();
  foreach(string c in Colors54){
   var b=Btn(grid,"#"+c,()=>code.Text="#"+c);b.MinWidth=0;b.MinHeight=0;b.Margin=new Thickness(0);b.Padding=new Thickness(0);b.Height=38;b.Background=Brushes.Transparent;
   b.Content=rings[c]=new Border{Width=32,Height=32,CornerRadius=new CornerRadius(9),Background=Hex(c),BorderBrush=muted,BorderThickness=new Thickness(.5)};
  }
  var sliders=new Slider[3];var values=new TextBlock[3];bool updating=false;
  for(int i=0;i<3;i++){
   var line=new DockPanel{Height=35};box.Children.Add(line);
   var tag=Label(new[]{"Merah","Hijau","Biru"}[i],muted);tag.Width=52;Dock(line,tag,System.Windows.Controls.Dock.Left);
   var value=values[i]=Label("",text);value.Width=30;Dock(line,value,System.Windows.Controls.Dock.Right);
   var s=sliders[i]=new Slider{Maximum=255,TickFrequency=1,IsSnapToTickEnabled=true,ToolTip=tag.Text};line.Children.Add(s);
   s.ValueChanged+=(_,_)=>{if(!updating)code.Text="#"+string.Concat(sliders.Select(v=>((int)v.Value).ToString("X2")));};
  }
  code.TextChanged+=(_,_)=>{
   string c=code.Text.Trim().TrimStart('#').ToUpperInvariant();code.BorderBrush=Valid(c)?edge:Hex("EB786B");if(!Valid(c))return;
   updating=true;sample.Background=Hex(c);
   foreach(var p in rings){p.Value.BorderBrush=p.Key==c?green:muted;p.Value.BorderThickness=new Thickness(p.Key==c?3:.5);}
   for(int i=0;i<3;i++){int n=Convert.ToInt32(c.Substring(i*2,2),16);sliders[i].Value=n;values[i].Text=n.ToString();}
   updating=false;
  };
  code.Text="#"+Code(pad.Ink);return box;
 }
 internal FrameworkElement CheckPalette(){
  var previous=vault;vault=new Vault("test/prefs-"+Guid.NewGuid());pad.Smooth=true;Preferences(false);pad.Smooth=false;Preferences(true);Bin.Must(pad.Smooth);pad.Smooth=false;vault=previous;
  var box=ColorPanel(out var input);Bin.Must(Colors54.Distinct().Count()==90&&Colors54.All(Valid));
  ((Button)((UniformGrid)box.Children[1]).Children[0]).RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
  Bin.Must(input.Text=="#000000");input.Text="#A1B2C3";Bin.Must(Valid(input.Text.Substring(1)));
  input.Text="#000000";box.Background=dark;return box;
 }
}
