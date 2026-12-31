using System;using System.Threading.Tasks;
using System.IO;
using System.Security.Cryptography;
using System.Windows;
using System.Windows.Media;
using System.Windows.Media.Imaging;
class Checks {
 public static int Run(string[] args){
  try{
   var pwd="test fixture only 🖊️";
   var a=Archive.Open("test/android.vdb",pwd);var book=a.Books[0];var p=book.Pages[0];
   Bin.Must(book.Name=="Kimia 🧪"&&book.Pages.Count==2&&p.Marks.Count==1&&p.Marks[0].Points[1].P==1.5f&&book.Pages[1].Locked);
   Bin.Must(book.Pack().AsSpan().SequenceEqual(book.Raw));
   var m=new Mark();m.Points.Add(new Sample(120,300,.6f));m.Points.Add(new Sample(130,302,1.2f));p.Marks.Add(m);p.Changed=true;
   book.Append();a.Books.Add(Book.Blank("Windows 🖊"));a.Save(args[1],pwd);
   try{Archive.Open(args[1],pwd+"x");return 3;}catch(CryptographicException){}
   Console.WriteLine("PASS Windows import, edit, export, wrong phrase");
   var pad=new Pad();pad.Load(Book.Blank("Sample").Pages[0]);pad.Exercise();new Pad().DenseTest();new Pad().CheckLetters();Console.WriteLine("PASS synthetic pressure, stroke eraser, undo/redo");
   var uid="10303000-2222-4cde-8111-333333333333";var tag=uid+book.Id+"_"+uid+".vd3";
   var key=Rfc2898DeriveBytes.Pbkdf2(pwd,System.Text.Encoding.UTF8.GetBytes("victor3/https://example.invalid"+uid),600000,HashAlgorithmName.SHA256,32);
   var wire=File.ReadAllBytes("test/android.packet");var clear=VictorCloud.Packet(key,tag,wire,false);
   Bin.Must(VictorCloud.Part(key,clear)==File.ReadAllText("test/part.txt"));File.WriteAllBytes("test/windows.packet",VictorCloud.Packet(key,tag,clear,true));
   Console.WriteLine("PASS cloud packet and Delta name");
   var folder="test/store-"+Guid.NewGuid();var v=new Vault(folder);book.Pending=Guid.NewGuid().ToString();v.Save(book);v.Save(book);v.Load(book.Local+".book");var loaded=v.Restore(out int rec,out int err);Bin.Must(err==0&&loaded[0].Pending==book.Pending);
   File.WriteAllBytes(Path.Combine(folder,book.Local+".book"),new byte[]{0});loaded=v.Restore(out rec,out err);Bin.Must(err==0&&rec==1);
   var sample=Book.Blank("Private test");sample.Deleted=123;sample.Rev=Guid.NewGuid().ToString();sample.Seen.Add(sample.Rev);
   v.Save(sample);v.Save(sample);var marker=sample.Marker();v.Save(marker);
   var saved=v.Load(sample.Local+".book");Bin.Must(saved.Erased&&saved.Pending!=""&&saved.Seen.Contains(sample.Rev)&&!File.Exists(Path.Combine(folder,sample.Local+".book.prev")));
   var packet=marker.Pack(marker.Pending,marker.Rev);
   Bin.Must(Book.Read(marker.Pending,packet,marker.Rev).Erased);
   File.WriteAllBytes("test/marker.bin",packet);
   Console.WriteLine("PASS marker persistence, removal of previous version, sync encoding");
   Chrome.Probe();
   Console.WriteLine("PASS DPAPI pending queue and recovery");
   Task.Run(()=>SandboxTest.Run(v,book,uid,key)).GetAwaiter().GetResult();
   var window=new Desk(true);window.Width=1280;window.Height=860;
   var content=(FrameworkElement)window.Content;var size=new Size(1280,860);content.Measure(size);content.Arrange(new Rect(size));content.UpdateLayout();
   var image=new RenderTargetBitmap(1280,860,96,96,PixelFormats.Pbgra32);image.Render(content);
   var enc=new PngBitmapEncoder();enc.Frames.Add(BitmapFrame.Create(image));using var f=File.Create("test/render.png");enc.Save(f);
   void Shot(string name,int w,int h){
    var sz=new Size(w,h);content.Measure(sz);content.Arrange(new Rect(sz));content.UpdateLayout();
    var m=new RenderTargetBitmap(w,h,96,96,PixelFormats.Pbgra32);m.Render(content);var e=new PngBitmapEncoder();e.Frames.Add(BitmapFrame.Create(m));using var file=File.Create("test/"+name+".png");e.Save(file);
   }
   var before=content;content=window.CheckPalette();Emerald.Apply(content);Shot("palette",430,540);content=before;
   var covers=window.CoverPanel(Book.Blank("Tes"),out var chosen);Emerald.Apply(covers);
   content=covers;Shot("covers",440,335);covers.ScrollToBottom();covers.UpdateLayout();Bin.Must(covers.VerticalOffset>0);
   content=before;Console.WriteLine("PASS 90 colors, black selection, preferences, gallery scroll");
   window.CheckShelf();Shot("compact",1280,860);Console.WriteLine("PASS interrupted sidebar toggle and retained main panel");
   window.EditorTest();
   content.Measure(size);content.Arrange(new Rect(size));content.UpdateLayout();
   var img=new RenderTargetBitmap(1280,860,96,96,PixelFormats.Pbgra32);img.Render(content);var png=new PngBitmapEncoder();png.Frames.Add(BitmapFrame.Create(img));using var output=File.Create("test/editor.png");png.Save(output);
   foreach(var sz in new[]{new Size(620,900),new Size(950,620),new Size(1280,860)}){
    window.Width=sz.Width;window.Height=sz.Height;window.EditorTest();content.Measure(sz);content.Arrange(new Rect(sz));content.UpdateLayout();
   }
   window.Width=1680;window.SingleShelf();Shot("single",1680,910);
   window.ManyFolders();Shot("folders",1280,630);window.EmptyTest();Shot("empty",1280,860);window.Width=525;window.EmptyTest();Shot("narrow",525,765);
   Console.WriteLine("PASS WPF layout portrait and landscape");return 0;
  }catch(Exception e){Console.WriteLine(e.ToString());return 1;}
 }
}
