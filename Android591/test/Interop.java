package id.victordays.paper;
import java.io.*;
import java.util.*;
class Interop {
 static String pwd="test fixture only 🖊️";
 static String id="00112233-4455-6677-8899-aabbccddeeff";
 static byte[] asset=new byte[300000];
 static void wire(boolean read)throws Exception{
  String uid="10303000-2222-4cde-8111-333333333333";
  var k=Archive.derive(pwd,("victor3/https://example.invalid"+uid).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  String tag=uid+id+"_"+uid+".vd3";
  if(!read){
   try(var out=new FileOutputStream("test/android.packet")){Vault.transfer(k,tag,new ByteArrayInputStream(asset),out,true);}
   java.nio.file.Files.writeString(java.nio.file.Path.of("test/part.txt"),Delta.name(k,asset,asset.length));
  }else{
   var out=new ByteArrayOutputStream();try(var in=new FileInputStream("test/windows.packet")){Vault.transfer(k,tag,in,out,false);}
   Sync.check(Arrays.equals(asset,out.toByteArray()));System.out.println("PASS Android verified Windows authenticated cloud packet");
  }
 }
 static void prepare()throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream b=new DataOutputStream(bytes);
  b.writeUTF("VD2");b.writeUTF(id);b.writeUTF("");b.writeUTF("Kimia 🧪");b.writeUTF("Kelas");b.writeInt(2);
  b.writeUTF("");b.writeInt(0);ByteArrayOutputStream ib=new ByteArrayOutputStream();DataOutputStream i=new DataOutputStream(ib);
  i.writeInt(1);i.writeInt(4);i.writeInt(0xff125431);i.writeFloat(3);i.writeUTF("");i.writeInt(2);
  for(float v:new float[]{50,80,1,80,90,1.5f})i.writeFloat(v);
  b.writeInt(ib.size());b.write(ib.toByteArray());b.writeUTF(id+".pdf");b.writeInt(0);b.writeInt(0);b.writeInt(asset.length);b.write(asset);
  b.writeUTF("complete");b.writeUTF("Imperial4");for(int x:new int[]{5,2,0,0,1,0,1,0,1,0,0,0})b.writeInt(x);
  ByteArrayOutputStream plain=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(plain);
  out.writeInt(1);out.writeUTF(id);out.writeInt(bytes.size());out.write(bytes.toByteArray());
  try(DataOutputStream to=new DataOutputStream(new FileOutputStream("test/android.vdb"))){
   byte[] salt=new byte[16];new java.security.SecureRandom().nextBytes(salt);to.writeUTF("VDB4");to.write(salt);
   Vault.transfer(Archive.derive(pwd,salt),"archive",new ByteArrayInputStream(plain.toByteArray()),to,true);
  }
 }
 static void check(String file)throws Exception{
  try(DataInputStream from=new DataInputStream(new FileInputStream(file))){
   Sync.check(from.readUTF().equals("VDB4"));byte[] salt=from.readNBytes(16);
   var body=new ByteArrayOutputStream();Vault.transfer(Archive.derive(pwd,salt),"archive",from,body,false);
   DataInputStream a=new DataInputStream(new ByteArrayInputStream(body.toByteArray()));Sync.check(a.readInt()==2);
   for(int n=0;n<2;n++){
    String rev=a.readUTF();Sync.check(Sync.valid(rev));DataInputStream b=new DataInputStream(new ByteArrayInputStream(a.readNBytes(a.readInt())));
    Sync.check(b.readUTF().equals("VD2")&&b.readUTF().equals(rev)&&b.readUTF().isEmpty());
    Sync.check(b.readUTF().equals(n==0?"Kimia 🧪":"Windows 🖊")&&b.readUTF().equals(n==0?"Kelas":""));Sync.check(b.readInt()==3-2*n);
    Sync.check(b.readUTF().isEmpty()&&b.readInt()==0);byte[] ink=b.readNBytes(b.readInt());Sync.validate(ink,new TreeSet<>());
    if(n==0){
     DataInputStream points=new DataInputStream(new ByteArrayInputStream(ink));Sync.check(points.readInt()==2);
     for(float last:new float[]{1.5f,1.2f}){Sync.check(points.readInt()==4);points.readInt();points.readFloat();points.readUTF();Sync.check(points.readInt()==2);points.skipBytes(20);Sync.check(points.readFloat()==last);}
     Sync.check(b.readUTF().equals(id+".pdf")&&b.readInt()==0&&b.readInt()==0&&b.readUTF().isEmpty()&&b.readInt()==0&&b.readInt()==4&&b.readInt()==0&&Arrays.equals(asset,b.readNBytes(b.readInt())));
    }
    Sync.check(b.readUTF().equals("complete")&&b.readUTF().equals("Imperial4"));
    for(int v:n==0?new int[]{5,2,0,0,1,0,1,0,1,0,0,0,0,0,0}:new int[]{0,0,0,0,1,0,1,0,0})Sync.check(b.readInt()==v);
    Sync.check(b.read()==-1);
   }
   Sync.check(a.read()==-1);System.out.println("PASS Java authenticated Windows export: ink + pressure, metadata, Unicode, opaque fixture, new book");
  }
 }
 public static void main(String[] args)throws Exception{new Random(10).nextBytes(asset);wire(args.length!=0);if(args.length==0)prepare();else {check(args[0]);try(var in=new DataInputStream(new FileInputStream("test/marker.bin"))){
  Sync.check(in.readUTF().equals("VD2")&&Sync.valid(in.readUTF())&&Sync.valid(in.readUTF()));
  Sync.check(in.readUTF().equals(Sync.ERASED)&&in.readUTF().isEmpty()&&in.readInt()==1);
  Sync.check(in.readUTF().isEmpty()&&in.readInt()==0&&in.readInt()==0);
  Sync.check(in.readUTF().equals("complete")&&in.readUTF().equals("Imperial4")&&in.readInt()==0&&in.readInt()==0&&in.readLong()==Long.MAX_VALUE);
  System.out.println("PASS Java reads deletion marker without user content");
 }}}
}
