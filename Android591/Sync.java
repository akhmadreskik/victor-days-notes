package id.victordays.paper;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.util.*;
import java.io.*;
import java.util.zip.*;

class Sync {
 Main app;SQLiteDatabase db;Cloud cloud;
 Sync(Main a,Cloud remote){app=a;db=a.db;cloud=remote;}
 static void check(boolean ok)throws IOException{if(!ok)throw new IOException("Dokumen tidak valid");}
 static void copy(InputStream in,OutputStream out,int limit)throws IOException{
  byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1){limit-=n;check(limit>=0);out.write(b,0,n);}
 }
 static String key(){return UUID.randomUUID().toString();}
 static boolean valid(String s){return s.matches("[a-f0-9-]{36}");}
 static void validate(byte[] ink,Set<String> files)throws IOException{
  if(ink.length==0)return;
  DataInputStream in=new DataInputStream(new ByteArrayInputStream(ink));int n=in.readInt();check(n>=0&&n<=20000);
  for(int i=0;i<n;i++){
   int t=in.readInt();in.readInt();float width=in.readFloat();String f=in.readUTF();int k=in.readInt();
   check(t>=0&&t<=5&&t!=3&&width>0&&width<=150&&k>=1&&k<=125000);
   if(t==5){check(f.matches("[a-f0-9-]{36}[.]png")&&k==4);files.add(f);}else check(f.isEmpty());
   for(int j=0;j<k;j++)check(Math.abs(in.readFloat())<100000&&Math.abs(in.readFloat())<100000&&Math.abs(in.readFloat())<=4);
  }check(in.available()==0);
 }
 File file(String name){return new File(app.getFilesDir(),name);}
 File pack(long id,String rev,String parent,String title,String folder)throws Exception{
  File tmp=File.createTempFile("send",".tmp",app.getCacheDir());
  boolean complete=false;try{
   Set<String> assets=new TreeSet<>();
   try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)));Cursor c=db.rawQuery("SELECT source,idx,ink,paper,format,bookmark FROM pages WHERE book=? ORDER BY ord,id",new String[]{""+id})){
    check(c.getCount()>0&&c.getCount()<=500&&title.length()<=256&&folder.length()<=128);out.writeUTF("VD2");out.writeUTF(rev);out.writeUTF(parent);out.writeUTF(title);out.writeUTF(folder);out.writeInt(c.getCount());
    while(c.moveToNext()){String f=c.getString(0);out.writeUTF(f==null?"":f);if(f!=null)assets.add(f);out.writeInt(c.getInt(1));byte[] b=Device.read(c.getBlob(2));if(b==null)b=new byte[0];if(b.length>1500000)throw new Cloud.Failure("Halaman terlalu padat. Pindahkan sebagian tulisan ke halaman baru.");validate(b,assets);out.writeInt(b.length);out.write(b);}
    for(String f:assets){File src=Device.temp(app,file(f));try{check(src.isFile()&&src.length()<=64000000);out.writeInt((int)src.length());try(InputStream in=new FileInputStream(src)){copy(in,out,64000000);}}finally{src.delete();}}
    out.writeUTF("complete");
    out.writeUTF("Imperial4");
    try(Cursor meta=db.rawQuery("SELECT cover,flags,deleted,paper,format FROM books WHERE id=?",new String[]{""+id})){
     check(meta.moveToFirst());out.writeInt(meta.getInt(0));out.writeInt(meta.getInt(1));out.writeLong(meta.getLong(2));out.writeInt(meta.getInt(3));out.writeInt(meta.getInt(4));
    }
    c.moveToPosition(-1);while(c.moveToNext()){out.writeInt(c.getInt(3));out.writeInt(c.getInt(4));out.writeInt(c.getInt(5));}
   }
   check(tmp.length()<=128000000);
   complete=true;return tmp;
  }finally{if(!complete)tmp.delete();}
 }
 void send(long id,String rev,String parent,String title,String folder,long stamp,boolean retry)throws Exception{
  File tmp=pack(id,rev,parent,title,folder);try{
   String filename=rev+"_"+parent+".vd3";
   if(retry&&cloud.list().contains(filename)){
    File prior=Delta.pull(cloud,filename);
    try{if(!same(prior,tmp)){app.prefs.edit().remove("outbox-"+id).apply();throw new Cloud.Failure("Revisi berbeda. Salinan akan dipertahankan.");}}finally{prior.delete();}
   }else if(app.prefs.getBoolean("delta4",false))Delta.push(cloud,rev+"_"+parent+".vd3",tmp);
   else{if(tmp.length()>49980000)throw new Cloud.Failure("Buku melebihi batas unggah. Aktifkan sinkronisasi delta atau perkecil lampiran.");cloud.upload(rev+"_"+parent+".vd3",tmp);}
   db.beginTransaction();try{db.execSQL("UPDATE books SET rev=?,pending=CASE WHEN updated=? THEN 0 ELSE 1 END WHERE id=? AND rev=?",new Object[]{rev,stamp,id,parent});seen(rev);if(ERASED.equals(title)&&lookup("SELECT 1 FROM books WHERE pending=0 AND deleted=9223372036854775807 AND id=?",""+id)>0)eraseRows(id,false,new HashSet<>());db.setTransactionSuccessful();}finally{db.endTransaction();}
  }finally{tmp.delete();}
 }
 static boolean same(File a,File b)throws Exception{
  if(a.length()!=b.length())return false;
  try(DataInputStream x=new DataInputStream(new FileInputStream(a));DataInputStream y=new DataInputStream(new FileInputStream(b))){
   byte[] p=new byte[32768],q=new byte[32768];for(long left=a.length();left>0;left-=p.length){
    int n=(int)Math.min(left,p.length);x.readFully(p,0,n);y.readFully(q,0,n);if(!Arrays.equals(p,q))return false;
   }return true;
  }
 }
 void seen(String rev){db.execSQL("INSERT OR IGNORE INTO seen VALUES(?)",new Object[]{rev});}
 long lookup(String sql,String rev){try(Cursor c=db.rawQuery(sql,new String[]{rev})){return c.moveToFirst()?c.getLong(0):-1;}}
 static class Entry{String rev,parent;File data;}
 long receive(Entry e)throws Exception{long result=-1;Set<String> obsolete=new HashSet<>();boolean erase=false;
  Set<String> assets=new TreeSet<>();ArrayList<File> temp=new ArrayList<>();
  boolean ok=false;
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(e.data)))){
   check(in.readUTF().equals("VD2")&&in.readUTF().equals(e.rev)&&in.readUTF().equals(e.parent));
   String title=in.readUTF(),folder=in.readUTF();check(title.length()<=256&&folder.length()<=128);
   int count=in.readInt();check(count>0&&count<=500);
   db.beginTransaction();try{
    long k=lookup("SELECT id FROM books WHERE pending=0 AND rev=? AND rev<>''",e.parent);
    boolean conflict=k<0&&!e.parent.isEmpty();if(k<0){
     if(conflict)conflicts++;if(!e.parent.isEmpty())title="Salinan · "+title;
     ContentValues v=new ContentValues();v.put("title",title);k=db.insertOrThrow("books",null,v);
    }else{
     db.execSQL("INSERT INTO recovery(book,rev,title,folder) SELECT id,rev,title,folder FROM books WHERE id=?",new Object[]{k});
     long backup=android.database.DatabaseUtils.longForQuery(db,"SELECT last_insert_rowid()",null);
     db.execSQL("UPDATE pages SET book=? WHERE book=?",new Object[]{-backup,k});
    }
    db.execSQL("UPDATE books SET title=?,folder=?,rev=?,pending=0,updated=? WHERE id=?",new Object[]{title,folder,e.rev,System.currentTimeMillis(),k});
    if(!folder.isEmpty())db.execSQL("INSERT OR IGNORE INTO folders VALUES(?)",new Object[]{folder});
    int budget=128000000;
    for(int i=0;i<count;i++){
     String f=in.readUTF();if(!f.isEmpty()){check(f.matches("[a-f0-9-]{36}[.](pdf|img)"));assets.add(f);}
     int idx=in.readInt(),len=in.readInt();check(idx>=0&&idx<500&&len>=0&&len<=1500000&&(budget-=len)>=0);
     byte[] ink=new byte[len];in.readFully(ink);validate(ink,assets);
     db.execSQL("INSERT INTO pages(book,source,idx,ink,ord,paper) VALUES(?,?,?,?,?,1)",new Object[]{k,f.isEmpty()?null:f,idx,len==0?null:Device.lock(ink),i});
    }
    byte[] buf=new byte[32768];
    for(String f:assets){int n=in.readInt();check(n>0&&n<=64000000&&(budget-=n)>=0);File dest=file(f);boolean exists=dest.exists();
     if(!exists)temp.add(dest);
     try(OutputStream out=exists?null:new FileOutputStream(dest)){while(n>0){int len=Math.min(n,buf.length);in.readFully(buf,0,len);if(out!=null)out.write(buf,0,len);n-=len;}}if(!exists)Device.protect(dest);
    }
    check(in.readUTF().equals("complete"));
    if(in.available()>0){
     check(in.readUTF().equals("Imperial4"));int cover=in.readInt(),flags=in.readInt();long deleted=in.readLong();int paper=in.readInt(),format=in.readInt();
     erase=cloud!=null&&deleted==Long.MAX_VALUE&&count==1&&folder.isEmpty()&&assets.isEmpty()&&title.equals((conflict?"Salinan · ":"")+ERASED);
     check(deleted!=Long.MAX_VALUE||erase);
     check(cover>=0&&cover<52&&flags>=0&&flags<=3&&deleted>=0&&paper>=0&&paper<20&&format>=0&&format<4);
     db.execSQL("UPDATE books SET cover=?,flags=?,deleted=?,paper=?,format=? WHERE id=?",new Object[]{cover,flags,conflict?0:deleted,paper,format,k});
     for(int i=0;i<count;i++){
      int p=in.readInt(),fmt=in.readInt(),marked=in.readInt();check(p>=0&&p<20&&fmt>=0&&fmt<4&&(marked==0||marked==1));
      db.execSQL("UPDATE pages SET paper=?,format=?,bookmark=? WHERE book=? AND ord=?",new Object[]{p,fmt,marked,k,i});
     }check(in.read()==-1);
    }else db.execSQL("UPDATE books SET paper=1,deleted=0 WHERE id=?",new Object[]{k});
    if(cloud==null)db.execSQL("UPDATE books SET title='Pulih '||substr(title,1,100),rev='',pending=1,deleted=0 WHERE id=?",new Object[]{k});
    else {seen(e.rev);if(erase){eraseRows(k,false,obsolete);if(conflict)conflicts--;}}result=k;db.setTransactionSuccessful();
   }finally{db.endTransaction();}ok=true;
  }finally{if(!ok)for(File f:temp)f.delete();}cleanup(obsolete);return result;
 }
 // A marker carries no book content. Keep its revision for offline delivery.
 static final String ERASED="VD-PURGE-52";
 void purge(long id,long stamp)throws Exception{
  Set<String> files=new HashSet<>();
  db.beginTransaction();try{
   boolean send;
   try(Cursor c=db.rawQuery("SELECT rev FROM books WHERE id=? AND deleted=? AND deleted>0 AND deleted<9223372036854775807",new String[]{""+id,""+stamp})){
    check(c.moveToFirst());send=!c.getString(0).isEmpty();
   }
   eraseRows(id,send,files);db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  cleanup(files);
 }
 void refs(Cursor c,Set<String> files)throws Exception{
  String src=c.getString(0);if(src!=null&&src.matches("[a-f0-9-]{36}[.](img|pdf)"))files.add(src);
  if(!c.isNull(1))validate(Device.read(c.getBlob(1)),files);
 }
 void eraseRows(long id,boolean send,Set<String> files){
  String clause="book=? OR book IN (SELECT -id FROM recovery WHERE book=?)";
  String[] args={""+id,""+id};
  try(Cursor c=db.rawQuery("SELECT source,ink FROM pages WHERE "+clause,args)){while(c.moveToNext())refs(c,files);}catch(Exception ignored){files.clear();}
  db.delete("pages",clause,args);db.delete("recovery","book=?",new String[]{""+id});
  if(send){
   db.execSQL("UPDATE books SET title=?,folder='',pending=1,updated=?,cover=0,flags=0,paper=1,format=0,deleted=? WHERE id=?",new Object[]{ERASED,System.currentTimeMillis(),Long.MAX_VALUE,id});
   db.execSQL("INSERT INTO pages(book,idx,ord,paper,format,bookmark) VALUES(?,0,0,1,0,0)",new Object[]{id});
  }else db.delete("books","id=?",new String[]{""+id});
 }
 void cleanup(Set<String> files){
  if(files.isEmpty())return;
  try(Cursor c=db.rawQuery("SELECT source,ink FROM pages",null)){
   Set<String> used=new HashSet<>();
   while(c.moveToNext()){used.clear();refs(c,used);files.removeAll(used);if(files.isEmpty())return;}
   for(String f:files)file(f).delete();
  }catch(Exception ignored){} // Never remove an asset if ownership is uncertain.
 }
 int failed=0,conflicts=0;
 String firstFailure;
 void report(Exception e){failed++;if(firstFailure==null)firstFailure=Cloud.explain(e);}
 int pushOnly()throws Exception{
  int total=0;
  try(Cursor c=db.rawQuery("SELECT id,rev,title,folder,updated FROM books WHERE pending=1",null)){
   while(c.moveToNext()){try{
    String tag="outbox-"+c.getLong(0), stamp=c.getString(1)+":"+c.getLong(4)+":";
    String existing=app.prefs.getString(tag,"");
    String revision=existing.startsWith(stamp)?existing.substring(stamp.length()):key();
    if(!existing.startsWith(stamp)&&!app.prefs.edit().putString(tag,stamp+revision).commit())throw new IOException();
    send(c.getLong(0),revision,c.getString(1),c.getString(2),c.getString(3),c.getLong(4),existing.startsWith(stamp));app.prefs.edit().remove(tag).apply();total++;
   }catch(Exception err){report(err);}}
  }
  return total;
 }
 int run()throws Exception{
  int total=pushOnly();
  Map<String,Entry> changes=new LinkedHashMap<>();
  for(String name:cloud.list()){
   if(!name.endsWith(".vd3")||name.endsWith(Delta.SUFFIX))continue;
   String[] parts=name.substring(0,name.length()-4).split("_",-1);
   check(parts.length==2&&valid(parts[0])&&(parts[1].isEmpty()||valid(parts[1])));
   if(lookup("SELECT 1 FROM seen WHERE rev=?",parts[0])>0)continue;
   Entry e=new Entry();e.rev=parts[0];e.parent=parts[1];changes.put(e.rev,e);
  }
  Set<String> blocked=new HashSet<>();
  while(!changes.isEmpty()){
   int before=changes.size();Iterator<Entry> it=changes.values().iterator();
   while(it.hasNext()){
    Entry e=it.next();if(changes.containsKey(e.parent))continue;
    try{
     if(blocked.contains(e.parent)||!e.parent.isEmpty()&&lookup("SELECT 1 FROM seen WHERE rev=?",e.parent)<0)throw new IOException();
     e.data=Delta.pull(cloud,e.rev+"_"+e.parent+".vd3");receive(e);total++;
    }catch(Exception error){report(error);blocked.add(e.rev);}finally{if(e.data!=null)e.data.delete();}
    it.remove();
   }
   if(changes.size()==before){failed+=before;break;}
  }return total;
 }
}
