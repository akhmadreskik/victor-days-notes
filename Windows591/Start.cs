using System;
using System.Diagnostics;
using System.IO;
using System.Windows.Forms;
class Start {
 [STAThread] public static void Main(){
  string dir=AppDomain.CurrentDomain.BaseDirectory;
  try{
   var host=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),"dotnet","dotnet.exe");
   var s=new ProcessStartInfo(host,"\""+Path.Combine(dir,"Imperial.dll")+"\""){UseShellExecute=false,WorkingDirectory=dir,CreateNoWindow=true};
   using(var p=Process.Start(s)){p.WaitForExit();if(p.ExitCode!=0)throw new Exception();}
  }catch{MessageBox.Show("Periksa .NET Desktop Runtime 8 x64 atau pasang ulang Victor Days.","Victor Days");}
 }
}
