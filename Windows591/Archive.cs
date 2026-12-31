using System;
using System.Collections.Generic;
using System.Security.Cryptography;
using System.Text;
using System.IO;
using System.Buffers.Binary;
using System.Linq;
using System.Text.RegularExpressions;

sealed class Bin:MemoryStream {
 public Bin(){}
 public Bin(byte[] data):base(data,false){}
 public static void Must(bool good){if(!good)throw new InvalidDataException("Format atau ukuran tidak didukung.");}
 public int Left=>(int)(Length-Position);
 public byte[] Take(int n){Must(n>=0&&n<=Left);var b=new byte[n];ReadExactly(b);return b;}
 public int Int(){Span<byte> b=stackalloc byte[4];ReadExactly(b);return BinaryPrimitives.ReadInt32BigEndian(b);}
 public int Count(int max,int min=0){int n=Int();Must(n>=min&&n<=max);return n;}
 public float F()=>BitConverter.Int32BitsToSingle(Int());
 public void Put(int n){Span<byte>b=stackalloc byte[4];BinaryPrimitives.WriteInt32BigEndian(b,n);Write(b);}
 public void Put(float f)=>Put(BitConverter.SingleToInt32Bits(f));
 // Java DataOutputStream.writeUTF uses modified UTF-8 per UTF-16 code unit.
 public void Text(string s){
  int n=0;foreach(char c in s)n+=c>0&&c<128?1:c<2048?2:3;
  Must(n<=65535);WriteByte((byte)(n>>8));WriteByte((byte)n);
  foreach(char c in s){
   if(c>0&&c<128){WriteByte((byte)c);continue;}
   if(c>=2048){WriteByte((byte)(224|(c>>12)));WriteByte((byte)(128|((c>>6)&63)));}
   else WriteByte((byte)(192|(c>>6)));
   WriteByte((byte)(128|(c&63)));
  }
 }
 public string Text(){
  int n=ReadByte()*256+ReadByte();Must(n>=0&&n<=Left);long end=Position+n;var s=new StringBuilder();
  int More(){Must(Position<end);int b=ReadByte();Must((b&192)==128);return b&63;}
  while(Position<end){
   int x=ReadByte();
   if(x>=224){Must(x<=239);x=((x&15)<<12)|(More()<<6)|More();Must(x>=2048);}
   else if(x>=192){x=((x&31)<<6)|More();Must(x==0||x>=128);}
   else Must(x>0&&x<128);
   s.Append((char)x);
  }return s.ToString();
 }
}
record struct Sample(float X,float Y,float P);
class Mark {
 public int Tool=4,Color=unchecked((int)0xff173f39); public float Size=3;
 public List<Sample> Points=new();
}
class Leaf {
 public int Start,End,Paper,Format,Bookmark,SourceIndex;public string Source=""; public byte[] Original=[];public HashSet<string> Files=new();
 public Leaf Snapshot(){var l=(Leaf)MemberwiseClone();l.Marks=new(Marks);return l;} public bool Locked,Changed;
 public List<Mark> Marks=new();
 public byte[] Ink(){
  using var b=new Bin();Bin.Must(Marks.Count<=20000&&!Locked);b.Put(Marks.Count);
  foreach(var m in Marks){
   Bin.Must(m.Points.Count>=1&&m.Points.Count<=125000);
   b.Put(m.Tool);b.Put(m.Color);b.Put(m.Size);b.Text("");b.Put(m.Points.Count);
   foreach(var p in m.Points){b.Put(p.X);b.Put(p.Y);b.Put(p.P);}
  }
  Bin.Must(b.Length<=1500000);return b.ToArray();
 }
}
class Book {
 public string Name,Id;public byte[] Raw;public List<Leaf> Pages=new();
 public HashSet<string> Seen=new();
 public string Folder="",Rev="",Parent="",Pending="",Local=Guid.NewGuid().ToString(),Owner="";
 public int Flags,Cover,Paper,Format,Last;public long LastOpen,Deleted,Updated=DateTime.UtcNow.Ticks;public bool Conflict;
 public Dictionary<string,byte[]> Assets=new();
 public bool Erased=>Deleted==long.MaxValue;
 public Book Marker(){
  if(Deleted<=0||Erased)throw new InvalidOperationException();
  var m=Blank("VD-PURGE-52");m.Deleted=long.MaxValue;m.Local=Local;m.Rev=Rev;m.Owner=Owner;m.Seen=new(Seen);
  if(Rev!="")m.Pending=Guid.NewGuid().ToString();
  return m;
 }
 public Book Snapshot(){var b=(Book)MemberwiseClone();b.Seen=new(Seen);b.Pages=Pages.Select(x=>x.Snapshot()).ToList();return b;}
 public void Append(){
  Bin.Must(Pages.Count<500);
  var p=Pages[^1];Pages.Add(new Leaf{Changed=true,Paper=p.Paper,Format=p.Format});
 }
 public override string ToString()=>Name;
 public byte[] Pack(string rev=null,string parent=""){
  using var b=new Bin();b.Text("VD2");b.Text(rev??Id);b.Text(parent);b.Text(Name);b.Text(Folder);b.Put(Pages.Count);
  var files=new SortedSet<string>(StringComparer.Ordinal);
  foreach(var p in Pages){
   b.Text(p.Source);b.Put(p.SourceIndex);var ink=p.Changed&&!p.Locked?p.Ink():p.Original;
   b.Put(ink.Length);b.Write(ink);files.UnionWith(p.Files);
  }
  foreach(var name in files){var bytes=Assets[name];b.Put(bytes.Length);b.Write(bytes);}
  b.Text("complete");b.Text("Imperial4");b.Put(Cover);b.Put(Flags);b.Put((int)(Deleted>>32));b.Put((int)Deleted);b.Put(Paper);b.Put(Format);
  foreach(var p in Pages){b.Put(p.Paper);b.Put(p.Format);b.Put(p.Bookmark);}
  Bin.Must(b.Length<=128000000);return b.ToArray();
 }
 public static Book Blank(string name,int paper=1){
  var id=Guid.NewGuid().ToString();using var b=new Bin();
  b.Text("VD2");b.Text(id);b.Text("");b.Text(name);b.Text("");b.Put(1);b.Text("");b.Put(0);b.Put(0);
  b.Text("complete");b.Text("Imperial4");foreach(int x in new[]{0,0,0,0,paper,0,paper,0,0})b.Put(x);
  return Read(id,b.ToArray());
 }
 public static Book Read(string id,byte[] raw,string parent=""){
  using var b=new Bin(raw);
  Bin.Must(Guid.TryParseExact(id,"D",out _)&&b.Text()=="VD2"&&b.Text()==id&&b.Text()==parent);
  var book=new Book{Id=id,Name=b.Text(),Folder=b.Text(),Raw=raw};Bin.Must(book.Name.Length<=256&&book.Folder.Length<=128);
  int n=b.Count(500,1);var assets=new SortedSet<string>(StringComparer.Ordinal);
  for(int i=0;i<n;i++){
   var p=new Leaf();book.Pages.Add(p);string src=b.Text();
   if(src!=""){Bin.Must(Regex.IsMatch(src,@"\A[a-f0-9-]{36}\.(pdf|img)\z"));assets.Add(src);p.Files.Add(src);p.Source=src;p.Locked=true;}
   p.SourceIndex=b.Count(499);p.Start=(int)b.Position;using var ink=new Bin(p.Original=b.Take(b.Count(1500000)));p.End=(int)b.Position;
   int count=ink.Left==0?0:ink.Count(20000);
   for(int j=0;j<count;j++){
    var m=new Mark{Tool=ink.Count(5),Color=ink.Int(),Size=ink.F()};string file=ink.Text();int k=ink.Count(125000,1);
    Bin.Must(m.Tool!=3&&m.Size>0&&m.Size<=150);
    if(m.Tool==5){Bin.Must(k==4&&Regex.IsMatch(file,@"\A[a-f0-9-]{36}\.png\z"));assets.Add(file);p.Files.Add(file);p.Locked=true;}else Bin.Must(file=="");
    if(m.Tool==2)p.Locked=true;
    for(int u=0;u<k;u++){
     var v=new Sample(ink.F(),ink.F(),ink.F());Bin.Must(Math.Abs(v.X)<100000&&Math.Abs(v.Y)<100000&&Math.Abs(v.P)<=4);m.Points.Add(v);
    }p.Marks.Add(m);
   }Bin.Must(ink.Left==0);
  }
  foreach(var file in assets){int len=b.Count(64000000,1);Bin.Must(len<=b.Left);book.Assets[file]=b.Take(len);}
  Bin.Must(b.Text()=="complete"&&b.Text()=="Imperial4");book.Cover=b.Count(51);book.Flags=b.Count(3);book.Deleted=((long)b.Int()<<32)|(uint)b.Int();book.Paper=b.Count(19);book.Format=b.Count(3);
  foreach(var p in book.Pages){p.Paper=b.Count(19);p.Format=b.Count(3);p.Bookmark=b.Count(1);}
  Bin.Must(b.Left==0);
  if(book.Erased)Bin.Must(book.Name=="VD-PURGE-52"&&book.Folder==""&&n==1&&assets.Count==0&&book.Pages[0].Original.Length==0);
  return book;
 }
}
class Archive {
 public List<Book> Books=new();
 const int Max=128000000;
 static byte[] Key(string pwd,byte[] salt)=>Rfc2898DeriveBytes.Pbkdf2(pwd,salt,600000,HashAlgorithmName.SHA256,32);
 public static Archive Open(string path,string pwd){
  using var file=File.OpenRead(path);Bin.Must(file.Length<=130000000);var data=new byte[(int)file.Length];file.ReadExactly(data);
  using var src=new Bin(data);Bin.Must(src.Text()=="VDB4");var key=Key(pwd,src.Take(16));
  using var plain=new Bin();
  try{using var aes=new AesGcm(key,16);
   for(int i=0;;i++){
    Bin.Must(i<=20000);int size=src.Count(262172,28)-28;
    var nonce=src.Take(12);var cipher=src.Take(size);var tag=src.Take(16);var buf=new byte[size];
    aes.Decrypt(nonce,cipher,tag,buf,Encoding.UTF8.GetBytes("archive/"+i));
    if(size==0)break;Bin.Must(plain.Length+size<=Max);plain.Write(buf);
   }
  }finally{CryptographicOperations.ZeroMemory(key);}
  Bin.Must(src.Left==0);plain.Position=0;int count=plain.Count(10000,1);var result=new Archive();
  for(int i=0;i<count;i++){string id=plain.Text();result.Books.Add(Book.Read(id,plain.Take(plain.Count(Max,1))));}
  Bin.Must(plain.Left==0);return result;
 }
 public void Save(string path,string pwd){
  Bin.Must(pwd.Length>=16&&Books.Count>0&&Books.Count<=10000);
  using var plain=new Bin();plain.Put(Books.Count);
  foreach(var book in Books){
   byte[] raw=book.Pack();Bin.Must(plain.Length+44+raw.Length<=Max);plain.Text(book.Id);plain.Put(raw.Length);plain.Write(raw);
  }
  using var dest=new Bin();dest.Text("VDB4");var salt=RandomNumberGenerator.GetBytes(16);dest.Write(salt);
  var key=Key(pwd,salt);plain.Position=0;
  try{using var aes=new AesGcm(key,16);
   for(int i=0;;i++){
    var bytes=plain.Take(Math.Min(plain.Left,262144));var nonce=RandomNumberGenerator.GetBytes(12);var tag=new byte[16];var cipher=new byte[bytes.Length];
    aes.Encrypt(nonce,bytes,cipher,tag,Encoding.UTF8.GetBytes("archive/"+i));dest.Put(bytes.Length+28);dest.Write(nonce);dest.Write(cipher);dest.Write(tag);if(bytes.Length==0)break;
   }
  }finally{CryptographicOperations.ZeroMemory(key);}
  string temp=path+"."+Guid.NewGuid()+".tmp";
  try{using(var f=new FileStream(temp,FileMode.CreateNew,FileAccess.Write,FileShare.None)){dest.WriteTo(f);f.Flush(true);}
   var check=Open(temp,pwd);Bin.Must(check.Books.Count==Books.Count);File.Move(temp,path,false);
  }finally{if(File.Exists(temp))File.Delete(temp);}
 }
}
