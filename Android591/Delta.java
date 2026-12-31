package id.victordays.paper;
import java.io.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;

final class Delta{
 static final String SUFFIX="_00000000-0000-0000-0000-000000000000.vd3";
 static final int MAGIC=0x56443444;
 static final int MIN=262144,MAX=4194304;
 static String name(SecretKey k,byte[] b,int n)throws Exception{
  Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(k.getEncoded(),"HmacSHA256"));mac.update((byte)4);mac.update(b,0,n);
  java.nio.ByteBuffer bytes=java.nio.ByteBuffer.wrap(mac.doFinal());return new UUID(bytes.getLong(),bytes.getLong()).toString()+SUFFIX;
 }
 static int next(InputStream in,byte[] b)throws IOException{
  int n=0,hash=0,x;
  while(n<MAX&&(x=in.read())!=-1){b[n++]=(byte)x;hash=(hash<<1)+Integer.rotateLeft(x*0x9e3779b9,x&31);if(n>=MIN&&(hash&0xfffff)==0)break;}
  return n;
 }
 static void push(Cloud c,String file,File data)throws Exception{
  if(data.length()<MIN){c.upload(file,data);return;}
  Set<String> names=new HashSet<>(c.list());File part=c.tmp(),index=c.tmp();
  try{
   try(InputStream in=new BufferedInputStream(new FileInputStream(data));DataOutputStream out=new DataOutputStream(new FileOutputStream(index))){
    out.writeInt(MAGIC);out.writeLong(data.length());byte[] b=new byte[MAX];int n;
    while((n=next(in,b))>0){
     String key=name(c.key,b,n);
     if(!names.contains(key)){
      try(OutputStream os=new FileOutputStream(part)){os.write(b,0,n);}
      c.upload(key,part);names.add(key);
     }
     out.writeUTF(key);out.writeInt(n);
    }
   }
   c.upload(file,index);
  }finally{index.delete();part.delete();}
 }
 static File pull(Cloud c,String file)throws Exception{
  File index=c.download(file),output=null;boolean raw=false,done=false;
  try(DataInputStream in=new DataInputStream(new FileInputStream(index))){
   if(in.readInt()!=MAGIC){raw=true;return index;}
   long left=in.readLong();Sync.check(left>0&&left<=128000000);output=c.tmp();
   try(OutputStream os=new FileOutputStream(output)){
    byte[] buf=new byte[MAX];
    while(left>0){
     String key=in.readUTF();int n=in.readInt();
     Sync.check(key.endsWith(SUFFIX)&&key.length()==36+SUFFIX.length()&&Sync.valid(key.substring(0,36))&&n>0&&n<=MAX&&n<=left&&(n>=MIN||n==left));
     File part=c.download(key);try(DataInputStream chunk=new DataInputStream(new FileInputStream(part))){
      Sync.check(part.length()==n);chunk.readFully(buf,0,n);Sync.check(key.equals(name(c.key,buf,n)));os.write(buf,0,n);
     }finally{part.delete();}
     left-=n;
    }
    Sync.check(in.read()==-1);
   }done=true;return output;
  }finally{if(!raw)index.delete();if(!done&&output!=null)output.delete();}
 }
}
