using System;
using System.Windows;
using System.Windows.Interop;
using System.Runtime.InteropServices;
static class Chrome {
 [DllImport("dwmapi.dll")] static extern int DwmSetWindowAttribute(IntPtr h,int key,ref int value,int size);
 [DllImport("dwmapi.dll")] static extern int DwmGetWindowAttribute(IntPtr h,int key,out int value,int size);
 const int Emerald=0x14190C;
 static int Color(IntPtr h){
  if(SystemParameters.HighContrast)return 1;
  void Apply(int k,int v)=>DwmSetWindowAttribute(h,k,ref v,4);
  int dark=1;
  if(DwmSetWindowAttribute(h,20,ref dark,4)!=0)Apply(19,1);
  int bg=Emerald;int hr=DwmSetWindowAttribute(h,35,ref bg,4);Apply(36,0xECF3EB);Apply(34,0x394325);return hr;
 }
 internal static void Attach(Window w){
  w.SourceInitialized+=(_,_)=>Color(new WindowInteropHelper(w).Handle);
  w.StateChanged+=(_,_)=>{var h=new WindowInteropHelper(w).Handle;if(h!=IntPtr.Zero)Color(h);};
 }
 internal static void Probe(){
  var w=new Window{ShowInTaskbar=false};Attach(w);var h=new WindowInteropHelper(w).EnsureHandle();
  int hr=Color(h);Console.WriteLine("Native caption set HRESULT = "+hr);
  if(!SystemParameters.HighContrast&&DwmGetWindowAttribute(h,35,out int color,4)==0){
   Bin.Must(color==Emerald);Console.WriteLine("PASS native caption emerald");
  }else Console.WriteLine("Caption readback unavailable");
  w.Close();
 }
}
