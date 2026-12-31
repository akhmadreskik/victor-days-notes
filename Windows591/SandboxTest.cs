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
using System.Net.Http;
using System.Threading;
using System.Text.Json;
class SandboxTest:HttpMessageHandler {
 readonly Dictionary<string,byte[]> items=new();
 protected override async Task<HttpResponseMessage> SendAsync(HttpRequestMessage request,CancellationToken token){
  var path=request.RequestUri.AbsolutePath;
  Bin.Must(request.Headers.Authorization?.Scheme=="Bearer"&&request.Headers.Contains("apikey")&&path.StartsWith("/storage/v1/object/"));
  if(path.Contains("/list/"))return new HttpResponseMessage{Content=new ByteArrayContent(JsonSerializer.SerializeToUtf8Bytes(items.Keys.Select(name=>new{name})))};
  string file=path.Split('/')[^1];
  if(request.Method==HttpMethod.Get)return new HttpResponseMessage{Content=new ByteArrayContent(items[file])};
  Bin.Must(request.Method==HttpMethod.Post&&request.Content.Headers.ContentType.MediaType=="application/octet-stream");
  items.Add(file,await request.Content.ReadAsByteArrayAsync());return new HttpResponseMessage{Content=new StringContent("{}")};
 }
 public static async Task Run(Vault v,Book source,string uid,byte[] key){
  using var store=new SandboxTest();using var http=new HttpClient(store);
  var session=new Session{User=uid,Key=key,Access="test",Until=long.MaxValue};
  var win=new VictorCloud(v,http){S=session};var reader=new VictorCloud(v,http){S=session};
  Book b=source.Snapshot();b.Rev="";b.Pending=Guid.NewGuid().ToString();
  await win.Upload(b,await win.Names());var first=b.Pending;var root=await reader.Fetch(first+"_.vd3");Bin.Must(root.Name==b.Name&&root.Parent=="");
  b.Assets=new(b.Assets);string name=b.Assets.Keys.First();b.Assets[name]=new byte[4400000];
  b.Pending=Guid.NewGuid().ToString();b.Rev=first;b.Name="Revisi offline";
  await win.Upload(b,await win.Names());var names=await reader.Names();Bin.Must(names.Count==4);
  await win.Upload(b,names);var other=await reader.Fetch(b.Pending+"_"+first+".vd3");Bin.Must(other.Parent==first&&other.Assets[name].Length==4400000&&other.Name==b.Name);
  Console.WriteLine("PASS simulated private storage: list, upload, download, parent, chunks and retry");
 }
}
