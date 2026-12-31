package id.victordays.paper;
import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
final class Vault {
 static byte[] seal(SecretKey key,String label,byte[] data)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key);c.updateAAD(label.getBytes(StandardCharsets.UTF_8));
  byte[] iv=c.getIV();if(iv.length!=12)throw new IOException();
  ByteArrayOutputStream buf=new ByteArrayOutputStream();buf.write(iv);buf.write(c.doFinal(data));return buf.toByteArray();
 }
 static byte[] open(SecretKey key,String label,byte[] data)throws Exception{
  if(data.length<28)throw new IOException();Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
  c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,data,0,12));c.updateAAD(label.getBytes(StandardCharsets.UTF_8));return c.doFinal(data,12,data.length-12);
 }
 static void transfer(SecretKey key,String tag,InputStream input,OutputStream output,boolean locking)throws Exception{
  DataInputStream in=new DataInputStream(input);DataOutputStream out=new DataOutputStream(output);
  byte[] buf=new byte[262144];int budget=128000000;
  for(int i=0;;i++){
   String label=tag+"/"+i;
   if(locking){
    int n=in.read(buf);if(n<0)n=0;if((budget-=n)<0)throw new IOException();
    byte[] packet=seal(key,label,Arrays.copyOf(buf,n));out.writeInt(packet.length);out.write(packet);if(n==0)break;
   }else{
    int n=in.readInt();if(n<28||n>buf.length+28||i>20000)throw new IOException();
    byte[] packet=new byte[n];in.readFully(packet);byte[] plain=open(key,label,packet);
    if(plain.length==0){if(in.read()!=-1)throw new IOException();break;}
    if((budget-=plain.length)<0)throw new IOException();out.write(plain);
   }
  }out.flush();
 }
}
