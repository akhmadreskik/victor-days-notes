package id.victordays.paper;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.widget.*;
import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
final class Archive{
 static void pick(Main a,boolean write){
  Intent intent=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(write?"application/octet-stream":"*/*");
  if(write)intent.putExtra(Intent.EXTRA_TITLE,"VictorDays.vdb");
  a.startActivityForResult(intent,write?7:8);
 }
 static void prompt(Main a,Uri uri,boolean write){
  LinearLayout fields=new LinearLayout(a);fields.setOrientation(1);
  EditText phrase=a.field(fields,"Frasa cadangan (16+ karakter)",true);EditText repeat=write?a.field(fields,"Ulangi frasa",true):null;
  a.panel().setTitle(write?"Cadangan terenkripsi":"Pulihkan sebagai salinan").setMessage(write?"Simpan frasa secara terpisah. Sampah dan sesi akun tidak disertakan.":"Gunakan frasa cadangan. Buku lama tetap ada. Salinan akan ikut sinkronisasi.").setView(fields).setNegativeButton("Batal",null).setPositiveButton(write?"Cadangkan":"Pulihkan",(d,i)->{
   String key=phrase.getText().toString();if(key.length()<16||write&&!key.equals(repeat.getText().toString())){a.msg("Frasa tidak sesuai");return;}
   if(a.busy||!a.open)return;a.busy=true;a.msg("Memproses cadangan…");
   new Thread(()->{String result;try{int n=process(a,uri,write,key);result=(write?"Dicadangkan: ":"Dipulihkan: ")+n+" buku";}catch(Exception ex){result="Gagal. Periksa berkas, ruang dan frasa cadangan.";}
    String message=result;a.runOnUiThread(()->{a.busy=false;if(a.open&&!a.isDestroyed()){a.home();a.msg(message);}});
   }).start();
  }).show();
 }
 static SecretKey derive(String p,byte[] salt)throws Exception{
  PBEKeySpec spec=new PBEKeySpec(p.toCharArray(),salt,600000,256);
  try{return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),"AES");}finally{spec.clearPassword();}
 }
 static int process(Main a,Uri uri,boolean write,String p)throws Exception{
  File tmp=File.createTempFile("archive",".tmp",a.getCacheDir());Sync sync=new Sync(a,null);byte[] salt=new byte[16];int count;
  try{
   if(write){
    try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)));Cursor c=a.db.rawQuery("SELECT id,title,folder FROM books WHERE deleted=0",null)){
     count=c.getCount();Sync.check(count<=10000);out.writeInt(count);
     while(c.moveToNext()){
      String id=Sync.key();File data=sync.pack(c.getLong(0),id,"",c.getString(1),c.getString(2));
      try(InputStream input=new FileInputStream(data)){Sync.check(data.length()+out.size()+44<=128000000);out.writeUTF(id);out.writeInt((int)data.length());Sync.copy(input,out,128000000);}finally{data.delete();}
     }
    }
    try(InputStream in=new FileInputStream(tmp);DataOutputStream to=new DataOutputStream(a.getContentResolver().openOutputStream(uri,"wt"))){
     new SecureRandom().nextBytes(salt);to.writeUTF("VDB4");to.write(salt);Vault.transfer(derive(p,salt),"archive",in,to,true);
    }
   }else{
    try(DataInputStream from=new DataInputStream(a.getContentResolver().openInputStream(uri));OutputStream out=new FileOutputStream(tmp)){
     Sync.check(from.readUTF().equals("VDB4"));from.readFully(salt);Vault.transfer(derive(p,salt),"archive",from,out,false);
    }
    a.db.beginTransaction();try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(tmp)))){
     count=in.readInt();Sync.check(count>=0&&count<=10000);byte[] buf=new byte[65536];
     for(int i=0;i<count;i++){
      Sync.Entry e=new Sync.Entry();e.parent="";e.rev=in.readUTF();Sync.check(Sync.valid(e.rev));int size=in.readInt();Sync.check(size>0&&size<=128000000);
      e.data=File.createTempFile("book",".tmp",a.getCacheDir());
      try{try(OutputStream out=new FileOutputStream(e.data)){while(size>0){int n=Math.min(buf.length,size);in.readFully(buf,0,n);out.write(buf,0,n);size-=n;}}sync.receive(e);}finally{e.data.delete();}
     }
     Sync.check(in.read()==-1);a.db.setTransactionSuccessful();
    }finally{a.db.endTransaction();}
   }return count;
  }finally{tmp.delete();}
 }
}
