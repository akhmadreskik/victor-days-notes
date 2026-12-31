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
 Vault vault;VictorCloud cloud;bool syncing,modal,closing,cloudBlocked;
 readonly HashSet<Book> changes=new();
 Task writes=Task.CompletedTask;
 readonly DispatcherTimer tick=new(){Interval=TimeSpan.FromMilliseconds(500)};
 DateTime editAt,checkAt;
 string localStatus="Tersimpan di perangkat",network="Lokal",lastError="";
 int seq;
 void Preferences(bool read){
  if(vault==null)return;
  try{
   if(read){
    if(!File.Exists(Path.Combine(vault.Root,"prefs")))return;
    using var b=new Bin(vault.Get("prefs"));compact=b.Int()==1;gridMode=b.Int()==1;paletteBottom=b.Int()==1;
    pad.OnlyPen=b.Int()==1;pad.NoTouch=b.Int()==1;pad.Strict=b.Int()==1;
    dragX=b.F();dragY=b.F();pad.Ink=b.Int();pad.Size=b.F();
    int count=b.Count(10000);for(int i=0;i<count;i++)emptyFolders.Add(b.Text());if(b.Left>=4)pad.Mode=Math.Clamp(b.Int(),0,3);if(b.Left>=8){panelWidth=Math.Clamp(b.Int(),134,300);showThumbs=b.Int()==1;}
   }else{
    using var b=new Bin();foreach(bool flag in new[]{compact,gridMode,paletteBottom,pad.OnlyPen,pad.NoTouch,pad.Strict})b.Put(flag?1:0);
    b.Put((float)dragX);b.Put((float)dragY);b.Put(pad.Ink);b.Put(pad.Size);b.Put(emptyFolders.Count);foreach(string f in emptyFolders)b.Text(f);
    b.Put(pad.Mode);b.Put((int)panelWidth);b.Put(showThumbs?1:0);vault.Put("prefs",b.ToArray());
   }
  }catch{localStatus="Preferensi tidak tersedia";}
 }
 void StartStorage(string rootPath){
  vault=new Vault(rootPath);
  data.Books=vault.Restore(out var recovered,out var errors);
  if(errors+recovered>0){cloudBlocked=true;localStatus="Pemulihan · "+recovered+" cadangan, "+errors+" gagal";network="Cloud dijeda";}
  try{cloud=new VictorCloud(vault);if(cloud.S!=null&&!cloudBlocked)network="Menunggu cloud";}catch{cloudBlocked=true;network="Sesi tidak terbaca";}
  tick.Tick+=(_,_)=>{
   if(busy||closing)return;
   if(!pad.Active&&changes.Count>0&&writes.IsCompleted&&DateTime.UtcNow>=editAt)Flush();
   if(!modal&&cloud?.S!=null&&!syncing&&!cloudBlocked&&DateTime.UtcNow>=checkAt&&changes.Count==0&&writes.IsCompleted&&!pad.Active)SyncNow();
  };
  tick.Start();
 }
 void Touch(Book b,bool user=true){
  if(user){if(cloud?.S?.Key!=null)network="Menunggu cloud";b.Updated=DateTime.UtcNow.Ticks;b.Pending=Guid.NewGuid().ToString();checkAt=DateTime.UtcNow.AddSeconds(4);}
  changes.Add(b);seq++;localStatus="Menyimpan…";editAt=DateTime.UtcNow.AddMilliseconds(360);UpdateStatus();
 }
 void UpdateStatus(){
  state.Text=localStatus;state.ToolTip=lastError==""?localStatus:lastError;
  if(navStatus!=null){navStatus.Text=network;navCloud.ToolTip="Akun dan sinkronisasi · "+(lastError==""?network:lastError);}
  if(cloudBadge!=null){cloudBadge.Content=network;cloudBadge.ToolTip=lastError==""?network:lastError;}
 }
 void Flush(){
  if(!writes.IsCompleted||changes.Count==0)return;
  var list=changes.ToDictionary(x=>x,x=>x.Snapshot());changes.Clear();writes=SaveGroup(list,seq);
 }
 async Task SaveGroup(Dictionary<Book,Book> list,int number){
  try{
   await Task.Run(()=>{foreach(var b in list.Values)vault.Save(b);});
   if(seq==number)localStatus="Tersimpan di perangkat";
  }catch{
   foreach(var b in list.Keys)if(data.Books.Contains(b))changes.Add(b);
   lastError="Gagal menyimpan. Periksa ruang disk dan batas tinta. Ekspor sebelum keluar.";localStatus="Gagal menyimpan";editAt=DateTime.UtcNow.AddSeconds(6);
  }UpdateStatus();
 }
 async Task Drain(){await writes;Flush();await writes;if(changes.Count!=0)throw new SyncProblem("Penyimpanan masih tertunda.");}
 async void Stop(object sender,System.ComponentModel.CancelEventArgs e){
  if(closing)return;e.Cancel=true;if(busy)return;
  pad.Finish();pad.FlushLine();busy=true;root.IsEnabled=false;
  try{await Drain();Preferences(false);closing=true;tick.Stop();Dispatcher.BeginInvoke(new Action(Close));}
  catch{busy=false;root.IsEnabled=true;Notice("Perubahan belum tersimpan","Bebaskan ruang atau ekspor cadangan. Aplikasi tetap terbuka.");}
 }
 static string Safe(Exception e)=>e is SyncProblem?e.Message:e is CryptographicException?"Frasa berbeda atau integritas data tidak cocok.":e is InvalidDataException?"Format atau ukuran data belum didukung.":"Periksa jaringan atau penyimpanan. Perubahan lokal tetap di antrean.";
 async void Connect(){
  if(cloudBlocked){Notice("Sinkronisasi dijeda","Data lokal atau sesi memerlukan pemulihan. Simpan salinan VDB sebelum melanjutkan.");return;}
  if(syncing){Notice("Sinkronisasi",network);return;}
  if(cloud.S!=null){
   Choose("Akun Victor Note",new[]{network+"  ·  Sinkronkan sekarang","Putuskan sesi Windows"},i=>{
    if(i==0){SyncNow(true);return;}
    if(Confirm("Putuskan sesi?","Buku tetap tersedia di akun Windows ini.")){try{cloud.Logout();network="Lokal";UpdateStatus();}catch{Notice("Sesi","Gagal menghapus sesi lokal.");}}
   },lastError);return;
  }
  var mail=Field("Email");var pass=new PasswordBox();var phrase=new PasswordBox();
  var box=new StackPanel();box.Children.Add(WrapText("Masuk dengan akun Android. Semua buku di Windows akan ikut disinkronkan. Pastikan frasa cloud sama.",muted));
  foreach(var t in new (string,Control)[]{("Email Victor Note",mail),("Kata sandi akun",pass),("Frasa enkripsi cloud · 16+ karakter",phrase)}){
   box.Children.Add(Label(t.Item1,text));Input(t.Item2);box.Children.Add(t.Item2);
  }
  if(!Dialog("Hubungkan perangkat",box,"Hubungkan"))return;
  var email=mail.Text.Trim();var pw=pass.Password;var key=phrase.Password;
  if(!email.Contains("@")||pw.Length==0||key.Length<16){Notice("Periksa isian","Isi email, sandi dan frasa cloud minimal 16 karakter.");return;}
  syncing=true;network="Masuk…";UpdateStatus();var owners=data.Books.Select(b=>b.Owner).ToArray();
  try{await Task.Run(()=>cloud.Login(email,pw,key,owners));}
  catch(Exception e){network="Gagal masuk";Notice(network,Safe(e));}
  finally{syncing=false;UpdateStatus();}
  if(cloud.S!=null)SyncNow(true);
 }
 async void SyncNow(bool manual=false){
  if(syncing||busy||cloudBlocked||cloud?.S==null)return;
  syncing=true;network="Sinkronisasi…";UpdateStatus();bool redraw=false;int conflicts=0;
  try{
   await Drain();var names=await Task.Run(cloud.Names);
   if(closing||busy)return;
   string owner=cloud.S.User;
   foreach(var b in data.Books.Where(b=>b.Pending!="").ToList()){
    if(b.Owner!=""&&b.Owner!=owner)throw new SyncProblem("Pemilik buku berbeda.");
    var snap=b.Snapshot();await Task.Run(()=>cloud.Upload(snap,names));
    if(closing)return;
    b.Owner=owner;b.Rev=snap.Pending;b.Seen.Add(b.Rev);if(b.Pending==snap.Pending)b.Pending="";Touch(b,false);
   }
   var seen=new HashSet<string>(data.Books.SelectMany(b=>b.Seen));var queue=new List<(string file,string id,string parent)>();
   foreach(string file in names)if(VictorCloud.Revision(file,out string rev,out string parent)&&!seen.Contains(rev))queue.Add((file,rev,parent));
   while(queue.Count>0){
    int i=queue.FindIndex(x=>x.parent==""||seen.Contains(x.parent));if(i<0)throw new SyncProblem("Riwayat server belum lengkap. Coba lagi.");
    var r=queue[i];queue.RemoveAt(i);var incoming=await Task.Run(()=>cloud.Fetch(r.file));
    if(closing||busy||modal||pad.Active||!IsEnabled){network="Unduhan tertunda";return;}
    var target=data.Books.FirstOrDefault(b=>r.parent!=""&&b.Rev==r.parent&&b.Pending=="");
    if(target?.Erased==true)target=null;
    if(target!=null){
     incoming.Local=target.Local;incoming.LastOpen=target.LastOpen;incoming.Last=Math.Min(target.Last,incoming.Pages.Count-1);incoming.Seen=new(target.Seen);
     changes.Remove(target);data.Books[data.Books.IndexOf(target)]=incoming;int t=tabs.IndexOf(target);if(t>=0){if(incoming.Deleted>0)tabs.RemoveAt(t);else tabs[t]=incoming;}
     if(book==target){book=incoming.Deleted==0?incoming:null;if(book!=null){index=book.Last;pad.Load(book.Pages[index]);}else Dashboard();}
    }else{
     if(!incoming.Erased&&r.parent!=""){incoming.Conflict=true;incoming.Deleted=0;conflicts++;}
     data.Books.Add(incoming);
    }
    incoming.Seen.Add(r.id);seen.Add(r.id);Touch(incoming,false);redraw=true;
   }
   await Drain();lastError="";network=conflicts>0?"Salinan konflik":data.Books.Any(b=>b.Pending!="")?"Dalam antrean":"Tersinkron "+DateTime.Now.ToString("HH:mm");
   if(conflicts>0)Notice("Perubahan bersamaan",conflicts+" revisi dipertahankan sebagai buku terpisah.");
  }catch(Exception e){lastError=Safe(e);network="Coba lagi";if(manual)Notice("Cloud Victor Note",lastError);}
  finally{
   syncing=false;checkAt=DateTime.UtcNow.AddSeconds(lastError!=""?35:data.Books.Any(b=>b.Pending!="")?5:16);
   if(redraw&&!closing){if(book==null)Dashboard();else Editor(false);}
   UpdateStatus();
  }
 }
}
