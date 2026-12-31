using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Reflection;
using System.Windows.Forms;
using Microsoft.Win32;
using System.Threading;
using System.Linq;
using System.Runtime.InteropServices;
[assembly:AssemblyTitle("Victor Days Notes Setup")]
[assembly:AssemblyProduct("Victor Days Notes")]
[assembly:AssemblyCompany("Victor Days")]
[assembly:AssemblyVersion("5.9.1.0")]
class Setup:Form{
 static string folder=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"Programs","VictorDays");
 static string exe=Path.Combine(folder,"VictorDays.exe"),setup=Path.Combine(folder,"Setup.exe");
 static string start=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs),"Victor Days Notes.lnk");
 static string desktop=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory),"Victor Days Notes.lnk");
 const string key=@"Software\Microsoft\Windows\CurrentVersion\Uninstall\VictorDaysImperial";
 static string[] names={"VictorDays.exe","Imperial.dll","Imperial.runtimeconfig.json","VictorDays.ico"};
 static byte[] Payload(string name){using(var input=Assembly.GetExecutingAssembly().GetManifestResourceStream(name))using(var mem=new MemoryStream()){input.CopyTo(mem);return mem.ToArray();}}
 static void Stage(string dir){
  Directory.CreateDirectory(dir);
  foreach(string n in names){string path=Path.Combine(dir,n);var data=Payload(n);using(var f=File.Open(path,FileMode.CreateNew,FileAccess.Write)){f.Write(data,0,data.Length);}if(!File.ReadAllBytes(path).SequenceEqual(data))throw new IOException("Verifikasi gagal.");}
 }
 static bool Same(string a,string b){return string.Equals(a,b,StringComparison.OrdinalIgnoreCase);}
 static bool Owned(string file){
  if(!File.Exists(file))return true;
  dynamic shell=Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
  dynamic link=shell.CreateShortcut(file);return Same((string)link.TargetPath,exe);
 }
 static string IconPath {get{return Path.Combine(folder,"VictorDays.ico");}}
 [DllImport("shell32.dll",CharSet=CharSet.Unicode,ExactSpelling=true)]
 static extern void SHChangeNotify(int action,uint flags,string path,IntPtr unused);
 static void Refresh(string path){SHChangeNotify(0x2000,0x1005,path,IntPtr.Zero);}
 static void Link(string path){
  if(!Owned(path))throw new IOException("Sudah ada pintasan lain bernama Victor Days Notes di "+Path.GetDirectoryName(path));
  Directory.CreateDirectory(Path.GetDirectoryName(path));
  dynamic shell=Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
  dynamic link=shell.CreateShortcut(path);link.TargetPath=exe;link.WorkingDirectory=folder;link.IconLocation=IconPath+",0";link.Description="Victor Days Notes";link.Save();
  if(!File.Exists(path)||!Owned(path)||!File.Exists(IconPath))throw new IOException("Pintasan gagal dibuat.");
  Refresh(path);
 }
 static void CheckRunning(){
  Mutex handle;if(Mutex.TryOpenExisting(@"Local\VictorDaysImperial5",out handle)){handle.Dispose();throw new IOException("Tutup Victor Days terlebih dahulu.");}
 }
 static void Install(bool addDesktop){
  CheckRunning();
  if(!Directory.Exists(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),"dotnet","shared","Microsoft.WindowsDesktop.App"))||
   Directory.GetDirectories(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),"dotnet","shared","Microsoft.WindowsDesktop.App"),"8.0.*").Length==0)
   throw new IOException("Memerlukan Microsoft .NET Desktop Runtime 8 x64. Pasang runtime tersebut terlebih dahulu.");
  if(!Owned(start)||addDesktop&&!Owned(desktop))throw new IOException("Pintasan bernama sama sudah digunakan program lain.");
  Directory.CreateDirectory(folder);
  if((File.GetAttributes(folder)&FileAttributes.ReparsePoint)!=0)throw new IOException("Lokasi instalasi tidak valid.");
  string stage=Path.Combine(folder,Guid.NewGuid().ToString("N"));var files=names.Concat(new[]{"Setup.exe"}).ToArray();
  var moved=new System.Collections.Generic.List<string>();
  bool hadStart=File.Exists(start),hadDesktop=File.Exists(desktop);
  try{
   Stage(stage);File.Copy(Application.ExecutablePath,Path.Combine(stage,"Setup.exe"));
   foreach(string n in files){
    string path=Path.Combine(folder,n),temp=Path.Combine(stage,n);
    if(File.Exists(path))File.Replace(temp,path,temp+".old");else File.Move(temp,path);
    moved.Add(n);
   }
   Refresh(IconPath);Refresh(exe);Refresh(setup);
   Link(start);if(addDesktop||(hadDesktop&&Owned(desktop)))Link(desktop);
   using(var reg=Registry.CurrentUser.CreateSubKey(key)){
    reg.SetValue("DisplayName","Victor Days Notes");reg.SetValue("DisplayVersion","5.9.1");reg.SetValue("Publisher","Victor Days");
    reg.SetValue("InstallLocation",folder);reg.SetValue("DisplayIcon",IconPath+",0");reg.SetValue("UninstallString","\""+setup+"\" /uninstall");reg.SetValue("NoModify",1);reg.SetValue("NoRepair",1);
   }
  }catch{
   foreach(var n in moved){var old=Path.Combine(stage,n+".old");var path=Path.Combine(folder,n);if(File.Exists(old))File.Replace(old,path,null);else File.Delete(path);}
   if(!hadStart&&Owned(start))File.Delete(start);if(addDesktop&&!hadDesktop&&Owned(desktop))File.Delete(desktop);throw;
  }finally{
   foreach(var n in files){File.Delete(Path.Combine(stage,n));File.Delete(Path.Combine(stage,n+".old"));}
   if(Directory.Exists(stage)&&!Directory.EnumerateFileSystemEntries(stage).Any())Directory.Delete(stage);
  }
 }
 static void Uninstall(){
  CheckRunning();
  if(!Directory.Exists(folder)||(File.GetAttributes(folder)&FileAttributes.ReparsePoint)!=0)return;
  if(Same(Application.ExecutablePath,setup)){
   string temp=Path.Combine(Path.GetTempPath(),"VictorDays-"+Guid.NewGuid().ToString("N")+".exe");File.Copy(setup,temp);Process.Start(temp,"/finish "+Process.GetCurrentProcess().Id);return;
  }
  if(MessageBox.Show("Hapus aplikasi dan pintasan Victor Days? Buku dan sesi akun Windows tetap tersimpan. Putuskan sesi melalui aplikasi sebelum menghapus jika diperlukan.","Victor Days",MessageBoxButtons.YesNo,MessageBoxIcon.Question,MessageBoxDefaultButton.Button2)!=DialogResult.Yes)return;

  Remove();
 }
 static void Remove(){
  CheckRunning();if(!Directory.Exists(folder)||(File.GetAttributes(folder)&FileAttributes.ReparsePoint)!=0)return;
  using(var k=Registry.CurrentUser.OpenSubKey(key)){if(k==null||!Same(k.GetValue("InstallLocation") as string,folder))return;}
  foreach(string link in new[]{desktop,start})if(File.Exists(link)&&Owned(link))File.Delete(link);
  foreach(string n in names)File.Delete(Path.Combine(folder,n));File.Delete(setup);
  if(!Directory.EnumerateFileSystemEntries(folder).Any())Directory.Delete(folder);
  Registry.CurrentUser.DeleteSubKey(key,false);
  MessageBox.Show("Aplikasi telah dihapus. Buku lokal tetap tersimpan.","Victor Days");
 }
 Label title,body;
 CheckBox shortcut;
 Button next;
 bool ready;
 Label TextAt(string text,int y,int size,Color color,int height){
  Label l=new Label{Text=text,Bounds=new Rectangle(34,y,474,height),ForeColor=color,Font=new Font("Segoe UI",size,size>=18?FontStyle.Bold:FontStyle.Regular)};Controls.Add(l);return l;
 }
 Setup(){
  Text="Victor Days Notes  •  Pemasangan";BackColor=Color.FromArgb(11,28,23);using(var stream=new MemoryStream(Payload("VictorDays.ico")))using(var source=new Icon(stream,48,48)){Icon=(Icon)source.Clone();}
  ClientSize=new Size(542,386);StartPosition=FormStartPosition.CenterScreen;FormBorderStyle=FormBorderStyle.FixedDialog;MaximizeBox=false;AutoScaleMode=AutoScaleMode.Dpi;
  var logo=new PictureBox{Image=Icon.ToBitmap(),Bounds=new Rectangle(36,32,36,36),SizeMode=PictureBoxSizeMode.Zoom};Controls.Add(logo);
  var brand=TextAt("VICTOR DAYS     /     5.1",40,11,Color.FromArgb(238,203,142),29);brand.Left=83;brand.Width=400;
  title=TextAt(File.Exists(exe)?"Perbarui Victor Days":"Pasang Victor Days",89,22,Color.White,54);
  body=TextAt("Aplikasi akan tersedia di menu Start untuk akun Windows ini. Koleksi dan pengaturan lama tetap ada.",155,11,Color.FromArgb(192,217,207),74);
  shortcut=new CheckBox{Text="Buat ikon di desktop",Checked=true,Bounds=new Rectangle(36,232,390,33),Font=new Font("Segoe UI",11),ForeColor=Color.White};Controls.Add(shortcut);
  var cancel=new Button{Text="Tutup",Bounds=new Rectangle(212,304,120,46),FlatStyle=FlatStyle.Flat,ForeColor=Color.White,Font=new Font("Segoe UI",10)};cancel.Click+=(s,e)=>Close();Controls.Add(cancel);
  next=new Button{Text=File.Exists(exe)?"Perbarui":"Pasang",Bounds=new Rectangle(345,304,157,46),Font=new Font("Segoe UI",11,FontStyle.Bold),BackColor=Color.FromArgb(97,222,172),FlatStyle=FlatStyle.Flat,ForeColor=BackColor};Controls.Add(next);
  next.Click+=(s,e)=>{try{if(ready){Process.Start(exe);Close();return;}Install(shortcut.Checked);ready=true;title.Text="Siap digunakan";body.Text="Buka Victor Days Notes dari menu Start"+(shortcut.Checked?" atau ikon di desktop.":".");shortcut.Visible=false;next.Text="Buka aplikasi";}catch(Exception ex){MessageBox.Show(ex.Message,"Victor Days");}};
  AcceptButton=next;CancelButton=cancel;
 }
 [STAThread] static int Main(string[] args){
  try{
   if(args.Length==1&&args[0]=="/check"){var test=Path.Combine("test","stage-"+Guid.NewGuid().ToString("N"));Stage(test);folder=Path.GetFullPath(test);exe=Path.Combine(folder,names[0]);string link=Path.Combine(folder,"Victor Days Notes.lnk");Link(link);Link(link);
    dynamic shell=Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell"));
    if(!((string)shell.CreateShortcut(link).IconLocation).StartsWith(IconPath,StringComparison.OrdinalIgnoreCase))return 2;
    using(var window=new Setup()){if(window.Icon==null)return 3;}return 0;}
   if(args.Length==1&&args[0]=="/uninstall"){Uninstall();return 0;}
   if(args.Length==2&&args[0]=="/finish"){
    int pid=int.Parse(args[1]);try{using(var parent=Process.GetProcessById(pid))parent.WaitForExit(6000);}catch(ArgumentException){}
    Uninstall();return 0;
   }
   Application.EnableVisualStyles();Application.SetCompatibleTextRenderingDefault(false);Application.Run(new Setup());return 0;
  }catch(Exception e){if(args.Length>0&&args[0]=="/check")return 1;MessageBox.Show(e.Message,"Victor Days");return 1;}
 }
}
