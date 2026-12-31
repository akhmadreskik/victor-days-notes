using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Text;
using System.Security.Cryptography;
using System.Text.Json;
using System.Threading.Tasks;
using System.Buffers.Binary;

class Vault {
 public string Root;
 public Vault(string dir){Root=Path.GetFullPath(dir);Directory.CreateDirectory(dir);}
 static readonly byte[] purpose=Encoding.UTF8.GetBytes("VictorDays.Imperial.5");
 public void Put(string name,byte[] bytes,bool erase=false){
  var data=ProtectedData.Protect(bytes,purpose,DataProtectionScope.CurrentUser);
  var path=Path.Combine(Root,name);var tmp=path+"."+Guid.NewGuid()+".tmp";
  try{
   using(var file=File.Open(tmp,FileMode.CreateNew,FileAccess.Write,FileShare.None)){file.Write(data);file.Flush(true);}
   if(erase)File.Delete(path+".prev");
   if(File.Exists(path))File.Replace(tmp,path,erase?null:path+".prev");else File.Move(tmp,path);
  }finally{if(File.Exists(tmp))File.Delete(tmp);}
 }
 public byte[] Get(string name)=>ProtectedData.Unprotect(File.ReadAllBytes(Path.Combine(Root,name)),purpose,DataProtectionScope.CurrentUser);
 public void Save(Book b){
  using var w=new Bin();w.Text(b.Id);w.Text(b.Local);w.Text(b.Owner);w.Text(b.Rev);w.Text(b.Pending);w.Put(b.Last);w.Put(b.Conflict?1:0);
  w.Write(BitConverter.GetBytes(b.LastOpen));w.Write(BitConverter.GetBytes(b.Updated));w.Put(b.Seen.Count);foreach(var s in b.Seen)w.Text(s);
  w.Write(b.Pack());Put(b.Local+".book",w.ToArray(),b.Erased);
 }
 public Book Load(string name){
  using var r=new Bin(Get(name));var id=r.Text();var local=r.Text();var owner=r.Text();var rev=r.Text();var pending=r.Text();int last=r.Int(),flag=r.Int();
  var lastOpen=BitConverter.ToInt64(r.Take(8));var updated=BitConverter.ToInt64(r.Take(8));int count=r.Count(100000);var seen=new HashSet<string>();for(int i=0;i<count;i++)seen.Add(r.Text());
  var b=Book.Read(id,r.Take(r.Left));b.Raw=null;b.Local=local;b.Owner=owner;b.Rev=rev;b.Pending=pending;b.Last=Math.Clamp(last,0,b.Pages.Count-1);b.LastOpen=lastOpen;b.Updated=updated;b.Conflict=flag==1;b.Seen=seen;return b;
 }
 public List<Book> Restore(out int recovered,out int errors){
  var books=new List<Book>();recovered=errors=0;
  foreach(var f in Directory.EnumerateFiles(Root,"*.book")){
   try{books.Add(Load(f));}catch{try{books.Add(Load(f+".prev"));recovered++;}catch{errors++;}}
  }return books;
 }
}
class Session {
 public string User{get;set;} public string Access{get;set;} public string Refresh{get;set;} public long Until{get;set;} public byte[] Key{get;set;}
}
class SyncProblem:Exception{public SyncProblem(string m):base(m){}}
class VictorCloud {
 const string Url="https://example.invalid",Api="CONFIGURE_ME";
 const string Obj="/storage/v1/object/",Zero="00000000-0000-0000-0000-000000000000";
 readonly HttpClient net;
 static readonly HttpClient service=new(new HttpClientHandler{AllowAutoRedirect=false}){Timeout=TimeSpan.FromSeconds(45)};
 public Session S; Vault vault;
 public VictorCloud(Vault v,HttpClient client=null){net=client??service;vault=v;if(File.Exists(Path.Combine(v.Root,"session")))S=JsonSerializer.Deserialize<Session>(v.Get("session"));}
 public void Logout(){
  foreach(string name in new[]{"session.prev","session"})File.Delete(Path.Combine(vault.Root,name));S=null;
 }
 void Persist(){vault.Put("session",JsonSerializer.SerializeToUtf8Bytes(S));}
 async Task<byte[]> Call(string path,object body=null,bool retry=true){
  if(net==service && (Api=="CONFIGURE_ME" || Url=="https://example.invalid"))throw new System.InvalidOperationException("Supabase belum dikonfigurasi.");
  bool storage=path.StartsWith(Obj);
  if(storage&&S.Key!=null&&S.Until<DateTimeOffset.UtcNow.ToUnixTimeSeconds())await Refresh();
  using var msg=new HttpRequestMessage(body==null?HttpMethod.Get:HttpMethod.Post,Url+path);
  msg.Headers.Add("apikey",Api);if(storage)msg.Headers.Authorization=new("Bearer",S.Access);
  if(body is byte[] bin){msg.Content=new ByteArrayContent(bin);msg.Content.Headers.ContentType=new("application/octet-stream");}
  else if(body!=null)msg.Content=new StringContent(JsonSerializer.Serialize(body),Encoding.UTF8,"application/json");
  using var response=await net.SendAsync(msg,HttpCompletionOption.ResponseHeadersRead);
  if(response.StatusCode==HttpStatusCode.Unauthorized&&storage&&retry&&S.Key!=null){await Refresh();return await Call(path,body,false);}
  if(!response.IsSuccessStatusCode)throw new SyncProblem((int)response.StatusCode switch{
   429=>"Terlalu banyak permintaan. Tunggu dan coba lagi.",400 when !storage=>path.Contains("refresh")?"Sesi berakhir. Putuskan lalu hubungkan ulang.":"Periksa email dan sandi akun Victor Note.",
   401=>"Sesi ditolak. Hubungkan ulang akun.",403=>"Akses penyimpanan ditolak.",413=>"Berkas terlalu besar untuk server.",_=>"Layanan cloud mengembalikan HTTP "+(int)response.StatusCode});
  int limit=path.StartsWith(Obj+"victor/")?51000000:4000000;
  await using var input=await response.Content.ReadAsStreamAsync();using var dest=new Bin();var buf=new byte[65536];using var timeout=new System.Threading.CancellationTokenSource(60000);
  int n;while((n=await input.ReadAsync(buf,timeout.Token))>0){Bin.Must(dest.Length+n<=limit);dest.Write(buf,0,n);}return dest.ToArray();
 }
 async Task<Session> Token(string type,object body){
  using var doc=JsonDocument.Parse(await Call("/auth/v1/token?grant_type="+type,body));var o=doc.RootElement;string id=o.GetProperty("user").GetProperty("id").GetString();
  Bin.Must(Guid.TryParseExact(id,"D",out _));return new Session{User=id,Access=o.GetProperty("access_token").GetString(),Refresh=o.GetProperty("refresh_token").GetString(),Until=DateTimeOffset.UtcNow.ToUnixTimeSeconds()+o.GetProperty("expires_in").GetInt32()-90};
 }
 async Task Refresh(){var updated=await Token("refresh_token",new{refresh_token=S.Refresh});Bin.Must(updated.User==S.User);updated.Key=S.Key;S=updated;Persist();}
 public async Task Login(string email,string password,string phrase,IEnumerable<string> owners){
  if(phrase.Length<16)throw new SyncProblem("Frasa enkripsi minimal 16 karakter.");
  try{
   S=await Token("password",new{email,password});
   if(owners.Any(x=>x!=""&&x!=S.User))throw new SyncProblem("Koleksi ini milik akun lain.");
   var key=Rfc2898DeriveBytes.Pbkdf2(phrase,Encoding.UTF8.GetBytes("victor3/"+Url+S.User),600000,HashAlgorithmName.SHA256,32);
   var names=await Names();
   if(!names.Contains("vault.check"))throw new SyncProblem("Hubungkan Android dahulu untuk memulai penyimpanan terenkripsi.");
   var check=await Call(Obj+"victor/"+S.User+"/vault.check");Bin.Must(check.Length==32);
   try{Bin.Must(Encoding.UTF8.GetString(Open(key,S.User,check))=="VD03");}catch(CryptographicException){throw new SyncProblem("Frasa enkripsi berbeda dari Android.");}
   S.Key=key;Persist();
  }catch{S=null;throw;}
 }
 public async Task<HashSet<string>> Names(){
  var names=new HashSet<string>();
  for(int offset=0;offset<20000;offset+=100){
   using var doc=JsonDocument.Parse(await Call(Obj+"list/victor",new{prefix=S.User+"/",offset,limit=100,sortBy=new{column="name",order="asc"}}));
   foreach(var item in doc.RootElement.EnumerateArray())names.Add(item.GetProperty("name").GetString());
   if(doc.RootElement.GetArrayLength()<100)return names;
  }throw new SyncProblem("Terlalu banyak revisi untuk versi ini.");
 }
 static byte[] Open(byte[] key,string aad,byte[] data){
  using var aes=new AesGcm(key,16);var plain=new byte[data.Length-28];aes.Decrypt(data.AsSpan(0,12),data.AsSpan(12,plain.Length),data.AsSpan(data.Length-16),plain,Encoding.UTF8.GetBytes(aad));return plain;
 }
 public static byte[] Packet(byte[] key,string label,byte[] data,bool write){
  using var aes=new AesGcm(key,16);using var src=new Bin(data);using var dst=new Bin();
  for(int i=0;;i++){
   Bin.Must(i<=20000);string aad=label+"/"+i;
   if(write){
    var bytes=src.Take(Math.Min(262144,src.Left));var nonce=RandomNumberGenerator.GetBytes(12);var tag=new byte[16];var cipher=new byte[bytes.Length];
    aes.Encrypt(nonce,bytes,cipher,tag,Encoding.UTF8.GetBytes(aad));dst.Put(bytes.Length+28);dst.Write(nonce);dst.Write(cipher);dst.Write(tag);if(bytes.Length==0)break;
   }else{
    var plain=Open(key,aad,src.Take(src.Count(262172,28)));if(plain.Length==0)break;Bin.Must(dst.Length+plain.Length<=128000000);dst.Write(plain);
   }
  }Bin.Must(src.Left==0);return dst.ToArray();
 }
 public static bool Revision(string file,out string rev,out string parent){
  rev=parent="";if(!file.EndsWith(".vd3",StringComparison.Ordinal))return false;
  var parts=file[..^4].Split('_');if(parts.Length!=2||!Guid.TryParseExact(parts[0],"D",out _)||parts[1]==Zero||parts[1]!=""&&!Guid.TryParseExact(parts[1],"D",out _))return false;
  rev=parts[0];parent=parts[1];return true;
 }
 async Task<byte[]> Get(string file)=>Packet(S.Key,S.User+file,await Call(Obj+"victor/"+S.User+"/"+file),false);
 async Task Post(string file,byte[] data)=>await Call(Obj+"victor/"+S.User+"/"+file,Packet(S.Key,S.User+file,data,true));
 public static string Part(byte[] key,byte[] bytes){
  using var hash=IncrementalHash.CreateHMAC(HashAlgorithmName.SHA256,key);hash.AppendData(new byte[]{4});hash.AppendData(bytes);
  return new Guid(hash.GetHashAndReset().AsSpan(0,16),true).ToString()+"_"+Zero+".vd3";
 }
 public async Task<Book> Fetch(string file){
  Bin.Must(Revision(file,out var id,out var parent));byte[] raw=await Get(file);
  using var b=new Bin(raw);
  if(b.Int()==0x56443444){
   Bin.Must(b.Int()==0);int n=b.Count(128000000,1);using var data=new Bin();
   while(n>0){
    string name=b.Text();int length=b.Count(Math.Min(n,4194304),1);Bin.Must((length>=262144||length==n)&&name.Length==77&&Guid.TryParseExact(name[..36],"D",out _)&&name.EndsWith("_"+Zero+".vd3"));
    byte[] chunk=await Get(name);Bin.Must(chunk.Length==length&&Part(S.Key,chunk)==name);data.Write(chunk);n-=length;
   }Bin.Must(b.Left==0);raw=data.ToArray();
  }
  var book=Book.Read(id,raw,parent);book.Raw=null;book.Rev=id;book.Parent=parent;book.Owner=S.User;return book;
 }
 public async Task Upload(Book book,HashSet<string> names){
  string file=book.Pending+"_"+book.Rev+".vd3";var raw=book.Pack(book.Pending,book.Rev);
  if(names.Contains(file)){var other=await Fetch(file);Bin.Must(raw.AsSpan().SequenceEqual(other.Pack(book.Pending,book.Rev)));return;}
  if(raw.Length>4194304){
   using var idx=new Bin();idx.Put(0x56443444);idx.Put(0);idx.Put(raw.Length);
   for(int pos=0;pos<raw.Length;pos+=4194304){
    var bytes=raw.AsSpan(pos,Math.Min(raw.Length-pos,4194304)).ToArray();string part=Part(S.Key,bytes);
    if(!names.Contains(part)){await Post(part,bytes);names.Add(part);}idx.Text(part);idx.Put(bytes.Length);
   }raw=idx.ToArray();
  }await Post(file,raw);
 }
}
