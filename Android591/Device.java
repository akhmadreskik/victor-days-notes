package id.victordays.paper;
import android.security.keystore.*;
import java.security.*;
import javax.crypto.*;
import java.io.*;
class Device {
 static synchronized SecretKey key()throws Exception{
  String alias="victor.local.3";KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
  if(store.containsAlias(alias))return (SecretKey)store.getKey(alias,null);
  KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());return g.generateKey();
 }
 static byte[] lock(byte[] b)throws Exception{return b==null?null:Vault.seal(key(),"ink",b);}
 static byte[] read(byte[] b)throws Exception{return b==null?null:Vault.open(key(),"ink",b);}
 static void convert(File a,File b,String label,boolean encrypt)throws Exception{
  try(InputStream i=new BufferedInputStream(new FileInputStream(a));OutputStream o=new BufferedOutputStream(new FileOutputStream(b))){Vault.transfer(key(),"asset/"+label,i,o,encrypt);}
 }
 static File temp(Main app,File f)throws Exception{
  File t=File.createTempFile("plain",".dat",app.getCacheDir());
  try{convert(f,t,f.getName(),false);return t;}catch(Exception e){t.delete();throw e;}
 }
 static void protect(File f)throws Exception{
  File t=File.createTempFile("private",".lock",f.getParentFile());
  try{convert(f,t,f.getName(),true);if(!t.renameTo(f))throw new IOException();}finally{t.delete();}
 }
}
