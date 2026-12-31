package id.victordays.paper;
import android.app.*;
import android.os.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.pdf.*;
import android.hardware.biometrics.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import java.io.*;
import java.util.*;

public class Main extends Activity{
 SQLiteDatabase db;SharedPreferences prefs;LinearLayout root;Sheet sheet;
 long book,id;String title;TextView status,counter;boolean dark,open,prompting,library;
 int fg,bg,accent; Studio ui;Gate gate;int newCover,newPaper,newFormat;
 final Set<Dialog> dialogs=new HashSet<>();
 AlertDialog.Builder panel(){return new AlertDialog.Builder(this){
  public AlertDialog create(){AlertDialog dlg=super.create();protect(dlg);return dlg;}
 };}
 void protect(Dialog d){d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);dialogs.add(d);d.setOnDismissListener(x->dialogs.remove(d));}
 void migrate(){
  if(db.getVersion()>=4)return;
  db.beginTransaction();try{
   for(String col:new String[]{"cover","flags","deleted","paper","format"})db.execSQL("ALTER TABLE books ADD COLUMN "+col+" INTEGER NOT NULL DEFAULT 0");
   db.execSQL("UPDATE books SET paper=1");
   for(String col:new String[]{"paper","format","ord","bookmark"})db.execSQL("ALTER TABLE pages ADD COLUMN "+col+" INTEGER NOT NULL DEFAULT 0");
   db.execSQL("UPDATE pages SET paper=1,ord=id");
   try(Cursor c=db.rawQuery("SELECT id FROM books",null)){while(c.moveToNext()){long k=c.getLong(0);db.execSQL("UPDATE books SET cover=? WHERE id=?",new Object[]{prefs.getInt("cover"+k,(int)((k-1)%13)),k});}}
   db.setVersion(4);db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 Handler timer=new Handler(Looper.getMainLooper());
 Runnable commit=()->autosave();
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 protected void onCreate(Bundle b){
  super.onCreate(b);prefs=getSharedPreferences("options",0);
  db=openOrCreateDatabase("paper.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS recovery(id INTEGER PRIMARY KEY AUTOINCREMENT,book INTEGER,rev TEXT,title TEXT,folder TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS folders(name TEXT PRIMARY KEY)");db.execSQL("CREATE TABLE IF NOT EXISTS seen(rev TEXT PRIMARY KEY)");
  db.execSQL("CREATE TABLE IF NOT EXISTS books(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,updated INTEGER,folder TEXT DEFAULT '',rev TEXT DEFAULT '',pending INTEGER DEFAULT 1)");
  db.execSQL("CREATE TABLE IF NOT EXISTS pages(id INTEGER PRIMARY KEY AUTOINCREMENT,book INTEGER NOT NULL,source TEXT,idx INTEGER,ink BLOB)");
  db.execSQL("CREATE INDEX IF NOT EXISTS by_book ON pages(book,id)");
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  root=new LinearLayout(this);root.setOrientation(1);
  root.setOnApplyWindowInsetsListener((v,in)->{Insets a=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(a.left,a.top,a.right,a.bottom);return in;});
  migrate();setContentView(root);theme();ui=new Studio(this);gate=new Gate(this);if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::onBackPressed);
  locked();account.receive(getIntent());
 }
 final Account account=new Account(this);
 protected void onNewIntent(Intent i){super.onNewIntent(i);account.receive(i);}
 void theme(){
  int mode=prefs.getInt("skin4",0);dark=mode!=5&&(mode!=6||(getResources().getConfiguration().uiMode&48)==32);
  int[] shades={0xff080f0c,0xff080909,0xff0b2018,0xff0d172a,0xff24282a,0xfffaf6ea,0xff0b1512};
  bg=dark?shades[mode]:0xfff7f5eb;fg=dark?0xfff6f3e9:0xff17291e;accent=dark?0xff6ee1b4:0xff066a48;
  root.setBackgroundColor(bg);WindowInsetsController ctrl=getWindow().getInsetsController();
  if(ctrl!=null)ctrl.setSystemBarsAppearance(dark?0:24,24);
 }
 public void onConfigurationChanged(android.content.res.Configuration cfg){
  super.onConfigurationChanged(cfg);theme();if(!open){locked();return;}
  if(sheet!=null)ui.editor();else if(!busy)home();else {root.removeAllViews();ui.home();ui.syncing();}
 }
 protected void onDestroy(){writer.shutdown();gate.reset();timer.removeCallbacksAndMessages(null);ui.clear();ui.queue.shutdownNow();super.onDestroy();}
 TextView label(LinearLayout l,String str,int size,int color){
  TextView t=new TextView(this);t.setText(str);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(13),dp(9),dp(13),dp(9));t.setGravity(Gravity.CENTER_VERTICAL);l.addView(t);return t;}
 TextView action(LinearLayout l,String str,Runnable r){
  TextView t=label(l,str,15,accent);t.setTypeface(Typeface.DEFAULT_BOLD);t.setMinWidth(dp(48));t.setMinHeight(dp(48));t.setGravity(Gravity.CENTER);android.util.TypedValue a=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,a,true);t.setBackgroundResource(a.resourceId);t.setOnClickListener(v->r.run());return t;
 }
 void locked(){
  open=false;prompting=false;clip.clear();for(Dialog d:new ArrayList<>(dialogs))d.dismiss();
  ui.clear();gate.show();
 }
 boolean isStoppedNow;
 protected void onStart(){super.onStart();isStoppedNow=false;timer.removeCallbacks(pulse);timer.postDelayed(pulse,6500);}
 public boolean dispatchTouchEvent(MotionEvent event){
  if(open&&sheet!=null&&event.getActionMasked()==MotionEvent.ACTION_DOWN&&sheet.skipFinger(event))return true;
  return super.dispatchTouchEvent(event);
 }
 protected void onPause(){if(sheet!=null){sheet.finish();save();}super.onPause();}
 protected void onStop(){timer.removeCallbacks(pulse);isStoppedNow=true;gate.changing=false;gate.approved=false;if(open)locked();else gate.reset();super.onStop();}
 protected void onResume(){super.onResume();if(!open&&!prompting)gate.show();}
 void home(){
  if(!open||busy)return;
  if(sheet!=null&&!save())return;
  boolean fromEditor=sheet!=null;sheet=null;library=true;root.removeAllViews();
  ui.home();
  if(fromEditor&&prefs.contains("account"))timer.postDelayed(()->{if(library&&open&&!busy&&!isStoppedNow&&getWindow().getDecorView().hasWindowFocus())sync();},500);
 }
 void create(){ui.gallery(null);}
 void addBook(String name,String src,int count){
  if(!open||busy)return;long k;
  db.beginTransaction();try{ContentValues v=new ContentValues();v.put("title",name);v.put("paper",src==null?newPaper:0);v.put("format",src==null?newFormat:0);v.put("cover",src==null?newCover:5);v.put("folder",folder==null?"":folder);v.put("updated",System.currentTimeMillis());k=db.insertOrThrow("books",null,v);
   for(int i=0;i<count;i++)db.execSQL("INSERT INTO pages(book,source,idx,ord,paper,format) VALUES(?,?,?,?,?,?)",new Object[]{k,src,i,i,src==null?newPaper:0,src==null?newFormat:0});db.setTransactionSuccessful();
  }finally{db.endTransaction();}ui.tab=0;ui.query="";edit(k,name);
 }
 ArrayList<Long> ids=new ArrayList<>();int pos;
 void edit(long k,String name){
  if(!open||busy)return;book=k;title=name;library=false;ids.clear();root.removeAllViews();
  try(Cursor c=db.rawQuery("SELECT id FROM pages WHERE book=? ORDER BY ord,id",new String[]{""+k})){while(c.moveToNext())ids.add(c.getLong(0));}
  prefs.edit().putLong("last",k).putLong("visit59."+k,System.currentTimeMillis()).apply();pos=0;sheet=new Sheet(this);
  sheet.stylus=prefs.getBoolean("stylus",false);ui.editor();
  go(Math.min(ids.size()-1,Math.max(0,prefs.getInt("page"+book,0))));
 }
 void newPage(){changePage(0);}
 void changePage(int op){
  if(!open||sheet==null||!save())return;
  if(op<=2&&ids.size()>=500){msg("Batas 500 halaman");return;}
  if(op==3&&ids.size()<=1){msg("Sisakan satu halaman");return;}
  int target=op==0?ids.size():op==4?pos-1:op==5?pos+1:pos;
  if(op==1||op==2)target=pos+1;
  if(target<0||target>ids.size()||op==5&&target==ids.size()){msg("Batas halaman");return;}
  ArrayList<Long> next=new ArrayList<>(ids);
  db.beginTransaction();try{
   if(op<=2){
    if(op==2)db.execSQL("INSERT INTO pages(book,source,idx,ink,paper,format) SELECT book,source,idx,ink,paper,format FROM pages WHERE id=?",new Object[]{id});
    else db.execSQL("INSERT INTO pages(book,paper,format) SELECT id,paper,format FROM books WHERE id=?",new Object[]{book});
    next.add(target,android.database.DatabaseUtils.longForQuery(db,"SELECT last_insert_rowid()",null));
   }else if(op==3){db.execSQL("DELETE FROM pages WHERE id=?",new Object[]{id});next.remove(pos);target=Math.min(pos,next.size()-1);}
   else Collections.swap(next,pos,target);
   for(int j=0;j<next.size();j++)db.execSQL("UPDATE pages SET ord=? WHERE id=?",new Object[]{j,next.get(j)});
   touchBook();db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  ids=next;go(target);
 }
 void touchBook(){db.execSQL("UPDATE books SET pending=1,updated=? WHERE id=?",new Object[]{System.currentTimeMillis(),book});}
 void pen(int t){sheet.tool=t;if(t!=3){sheet.selected.clear();sheet.invalidate();}else msg("Lingkari tulisan atau gambar");}
 final java.util.concurrent.ExecutorService writer=java.util.concurrent.Executors.newSingleThreadExecutor();
 long change;
 java.util.concurrent.Future<Boolean> task;long taskPage,taskChange;
 void schedule(){lastInk=SystemClock.uptimeMillis();change++;status.setText("Menyimpan…");timer.removeCallbacks(commit);timer.postDelayed(commit,650);}
 void autosave(){
  if(sheet==null||!sheet.dirty||isDestroyed())return;
  if(task!=null&&!task.isDone()){timer.postDelayed(commit,250);return;}
  Sheet active=sheet;long page=id,owner=book,revision=change;
  ArrayList<Sheet.Mark> data=new ArrayList<>(active.marks);
  taskPage=page;taskChange=revision;
  task=writer.submit(()->{
   boolean ok=write(data,page,owner);
   timer.post(()->{
    if(sheet!=active||id!=page||change!=revision||isDestroyed())return;
    if(ok){active.dirty=false;ui.cache.remove(page+":"+(-ui.generation));status.setText("Tersimpan");}
    else status.setText("Gagal simpan");
   });return ok;
  });
 }
 boolean write(List<Sheet.Mark> data,long page,long owner){
  try{
   byte[] bytes=Sheet.encode(data);if(bytes.length>1500000||data.size()>20000)throw new IOException();
   Sync.validate(bytes,new HashSet<>());byte[] sealed=Device.lock(bytes);
   db.beginTransaction();try{
    ContentValues cv=new ContentValues();cv.put("ink",sealed);
    if(db.update("pages",cv,"id=? AND book=?",new String[]{""+page,""+owner})!=1)throw new IOException();
    db.execSQL("UPDATE books SET pending=1,updated=? WHERE id=?",new Object[]{System.currentTimeMillis(),owner});db.setTransactionSuccessful();
   }finally{db.endTransaction();}return true;
  }catch(Exception e){return false;}
 }
 boolean save(){
  if(sheet!=null){sheet.finish();sheet.flushLine();}
  timer.removeCallbacks(commit);if(sheet==null||!sheet.dirty)return true;
  try{
   if(task!=null&&!task.isDone())task.get();
   if(task==null||taskPage!=id||taskChange!=change||!task.get())autosave();
   if(task==null||!task.get())throw new IOException();
   ui.cache.remove(id+":"+(-ui.generation));sheet.dirty=false;status.setText("Tersimpan");return true;
  }catch(Exception ex){status.setText("Gagal simpan");msg("Belum tersimpan. Urungkan goresan terakhir atau periksa ruang.");return false;}
 }
 void go(int n){
  if(n<0||n>=ids.size()){msg(n<0?"Halaman pertama":"Tekan + Halaman untuk melanjutkan");return;}
  if(!save())return;
  try{load(sheet,ids.get(n));change++;pos=n;id=ids.get(n);prefs.edit().putInt("page"+book,n).apply();status.setText("Tersimpan");ui.tools();counter.setText((n+1)+" / "+ids.size());ui.pageChanged();ui.arrive(sheet);}
  catch(Exception e){msg("Halaman tidak dapat dibuka");home();}
 }
 void load(Sheet s,long key)throws Exception{
  try(Cursor c=db.rawQuery("SELECT source,idx,ink,paper,format FROM pages WHERE id=?",new String[]{""+key})){
   if(!c.moveToFirst())throw new IOException();Bitmap b=null;String src=c.getString(0);
   if(src!=null){File f=Device.temp(this,new File(getFilesDir(),src));try{
    if(src.endsWith(".pdf")){
     try(PdfRenderer pdf=new PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY));PdfRenderer.Page p=pdf.openPage(c.getInt(1))){
      double r=1600.0/Math.max(p.getWidth(),p.getHeight());b=Bitmap.createBitmap(Math.max(1,(int)(p.getWidth()*r)),Math.max(1,(int)(p.getHeight()*r)),Bitmap.Config.ARGB_8888);b.eraseColor(Color.WHITE);p.render(b,null,null,1);}
    }else b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(f),(d,info,x)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);d.setTargetSampleSize(Math.max(1,Math.max(info.getSize().getWidth(),info.getSize().getHeight())/1400));});
    if(b==null||b.getHeight()>6*b.getWidth()||b.getWidth()>6*b.getHeight())throw new IOException();
   }
   finally{f.delete();}}
   if(s.base!=null)s.base.recycle();s.paper=c.getInt(3);s.format=c.getInt(4);s.reset(b,Device.read(c.getBlob(2)));s.adaptInk();
  }
 }
 void pick(boolean pdf){startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(pdf?"application/pdf":"image/*"),pdf?1:2);}
 long[] exporting;Uri pending;int request;
 void export(){
  if(!save())return;exporting=new long[ids.size()];for(int j=0;j<ids.size();j++)exporting[j]=ids.get(j);
  startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/pdf").putExtra(Intent.EXTRA_TITLE,"Victor-notes.pdf"),3);
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;
  if(!open){pending=data.getData();request=code;msg("Buka kunci untuk melanjutkan");return;}process(code,data.getData());
 }
 void process(int code,Uri u){
  if(code==7||code==8){Archive.prompt(this,u,code==7);return;}

  if(code==4){if(sheet==null){try(Cursor c=db.rawQuery("SELECT book FROM pages WHERE id=?",new String[]{""+insertPage})){if(!c.moveToFirst())return;edit(c.getLong(0),title);go(ids.indexOf(insertPage));}}picture(u);return;}
  if(code==3){
   if(exporting==null){msg("Ulangi ekspor");return;}
   long[] snapshot=exporting;Sheet output=new Sheet(this);
   msg("Menyiapkan PDF.");
   new Thread(()->{
    PdfDocument pdf=new PdfDocument();try(OutputStream out=getContentResolver().openOutputStream(u)){
     for(int j=0;j<snapshot.length;j++){
      load(output,snapshot[j]);PdfDocument.Page p=pdf.startPage(new PdfDocument.PageInfo.Builder(output.base!=null?1000:new int[]{595,842,420,595}[output.format],output.base!=null?(int)output.h:new int[]{842,595,595,420}[output.format],j+1).create());
      if(output.base==null)p.getCanvas().scale(p.getInfo().getPageWidth()/1000f,p.getInfo().getPageHeight()/output.h);output.page(p.getCanvas());pdf.finishPage(p);
     }pdf.writeTo(out);out.flush();
    }catch(Exception e){runOnUiThread(()->msg("Ekspor gagal"));return;}finally{pdf.close();}
    runOnUiThread(()->msg("PDF diekspor"));
   }).start();return;
  }
  File f=new File(getFilesDir(),UUID.randomUUID()+(code==1?".pdf":".img"));
  msg("Mengimpor.");
  new Thread(()->{
   int count=1;
   try{
    try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){
     byte[] buf=new byte[32768];int total=0,n;while((n=in.read(buf))!=-1){total+=n;if(total>64000000)throw new IOException();out.write(buf,0,n);}
    }
    if(code==1){try(PdfRenderer pdf=new PdfRenderer(ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY))){count=pdf.getPageCount();if(count<1||count>500)throw new IOException();}}
    else{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);if(o.outWidth<=0||o.outHeight<=0)throw new IOException();}Device.protect(f);
   }catch(Exception e){f.delete();runOnUiThread(()->msg("Impor gagal. Cek format dan ukuran (64 MB, 500 halaman)."));return;}
   int pages=count;runOnUiThread(()->{if(busy||!open||!library||isDestroyed()){f.delete();return;}addBook((code==1?"PDF - ":"Gambar - ")+android.text.format.DateFormat.format("dd MMM HH:mm",new java.util.Date()),f.getName(),pages);});
  }).start();
 }
 public void onBackPressed(){if(open&&sheet==null&&ui.closeDrawer())return;if(busy){msg("Tunggu sinkronisasi");return;}if(open&&sheet!=null){if(ui.focus){ui.focus=false;ui.editor();}else home();}else if(open&&(ui.tab!=0||folder!=null||!ui.query.isEmpty()))ui.openFolder(null);else moveTaskToBack(true);}
 ArrayList<Sheet.Mark> clip=new ArrayList<>();
 String folder=null;boolean busy;long insertPage;
 void ask(String title,String old,java.util.function.Consumer<String> done){
  EditText t=new EditText(this);t.setSingleLine();t.setText(old);
  panel().setTitle(title).setView(t).setPositiveButton("Simpan",(d,i)->{String v=t.getText().toString().trim();if(!open||busy)return;if(v.isEmpty()||v.length()>100){msg("Gunakan 1–100 karakter");return;}done.accept(v);}).setNegativeButton("Batal",null).show();
 }
 void folders(long k){
  ArrayList<String> names=new ArrayList<>();names.add(k==0?"Semua buku":"Tanpa folder");if(k==0)names.add("＋ Buat folder");
  try(Cursor c=db.rawQuery("SELECT name FROM folders ORDER BY name",null)){while(c.moveToNext())names.add(c.getString(0));}
  panel().setTitle(k==0?"Koleksi":"Pindahkan ke").setItems(names.toArray(new String[0]),(d,i)->{
   if(!open||busy)return;
   if(k!=0){db.execSQL("UPDATE books SET folder=?,pending=1 WHERE id=?",new Object[]{i==0?"":names.get(i),k});home();return;}
   if(i==1){ask("Folder baru","",v->{db.execSQL("INSERT OR IGNORE INTO folders VALUES(?)",new Object[]{v});folder=v;home();});return;}
   folder=i==0?null:names.get(i);home();
  }).show();
 }
 void manage(){
  String old=folder;if(old==null){folders(0);return;}
  panel().setTitle(old).setItems(new String[]{"Ganti nama","Hapus folder, pertahankan buku"},(d,i)->{
   if(!open||busy)return;if(i==0)ask("Nama folder",old,v->rename(old,v));else rename(old,"");
  }).show();
 }
 void rename(String old,String v){
  db.beginTransaction();try{if(!v.isEmpty())db.execSQL("INSERT OR IGNORE INTO folders VALUES(?)",new Object[]{v});
  db.execSQL("UPDATE books SET folder=?,pending=1 WHERE folder=?",new Object[]{v,old});if(!old.equals(v))db.execSQL("DELETE FROM folders WHERE name=?",new Object[]{old});db.setTransactionSuccessful();}finally{db.endTransaction();}
  folder=v.isEmpty()?null:v;home();
 }
 void paste(){
  ClipboardManager cb=getSystemService(ClipboardManager.class);ClipData data=cb.getPrimaryClip();
  Uri pic=data==null||data.getItemCount()==0?null:data.getItemAt(0).getUri();
  panel().setTitle("Sisipkan").setItems(new String[]{"Gambar dari clipboard","Foto dari perangkat","Seleksi Victor"},(d,i)->{
   if(!open||sheet==null)return;
   if(i==2){if(clip.isEmpty()){msg("Salin objek dengan Lasso dahulu");return;}sheet.selected=new ArrayList<>(clip);sheet.transform(5,30,30);sheet.tool=3;ui.tools();return;}
   insertPage=id;
   if(i==1)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),4);
   else if(pic!=null&&"content".equals(pic.getScheme()))picture(pic);else msg("Clipboard tidak berisi gambar. Gunakan Foto dari perangkat.");
  }).show();
 }
 void picture(Uri u){
  long page=insertPage;new Thread(()->{
   try{
    Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(d,info,x)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);d.setTargetSampleSize(Math.max(1,(Math.max(info.getSize().getWidth(),info.getSize().getHeight())+1399)/1400));});
    float ratio=b.getHeight()/(float)b.getWidth();String f=Sync.key()+".png";
    try(OutputStream out=openFileOutput(f,0)){if(!b.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException();}b.recycle();Device.protect(new File(getFilesDir(),f));
    runOnUiThread(()->{if(open&&sheet!=null&&id==page){sheet.insert(f,ratio);ui.tools();}else msg("Halaman berubah. Sisipkan ulang.");});
   }catch(Exception e){runOnUiThread(()->msg("Gambar tidak dapat dibaca. Pilih dari galeri."));}
  }).start();
 }
 void recover(){
  if(!open||busy)return;
  ArrayList<String> names=new ArrayList<>();ArrayList<Long> refs=new ArrayList<>();
  try(Cursor c=db.rawQuery("SELECT id,title FROM recovery ORDER BY id DESC LIMIT 50",null)){while(c.moveToNext()){names.add(c.getString(1)+" / #"+c.getLong(0));refs.add(c.getLong(0));}}
  if(names.isEmpty()){msg("Belum ada versi sebelum sinkronisasi");return;}
  panel().setTitle("Pulihkan sebagai salinan").setItems(names.toArray(new String[0]),(d,i)->{
   if(!open||busy)return;
   db.beginTransaction();try{ContentValues v=new ContentValues();v.put("title","Pulih "+names.get(i));v.put("updated",System.currentTimeMillis());long k=db.insertOrThrow("books",null,v);
    db.execSQL("INSERT INTO pages(book,source,idx,ink,paper,format,ord,bookmark) SELECT ?,source,idx,ink,paper,format,ord,bookmark FROM pages WHERE book=? ORDER BY ord,id",new Object[]{k,-refs.get(i)});db.setTransactionSuccessful();
   }finally{db.endTransaction();}folder=null;ui.tab=0;home();
  }).show();
 }
 EditText field(LinearLayout l,String hint,boolean secret){
  EditText t=new EditText(this);t.setHint(hint);t.setSingleLine();t.setInputType(secret?129:1);t.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);l.addView(t);return t;
 }
 boolean background=false;
 long lastInk=0,nextCheck=0;
 String cloudStatus="Menunggu sinkronisasi";
 final Runnable pulse=new Runnable(){ public void run(){
  if(isDestroyed()||isStoppedNow)return;
  timer.postDelayed(this,4500);
  long now=SystemClock.uptimeMillis();
  if(!open||busy||background||!prefs.contains("account")||!dialogs.isEmpty()||now<nextCheck||now-lastInk<2000||sheet!=null&&(sheet.current!=null||sheet.dirty))return;
  boolean poll=library;
  if(!poll&&DatabaseUtils.longForQuery(db,"SELECT EXISTS(SELECT 1 FROM books WHERE pending=1)",null)==0)return;
  background=true;
  new Thread(()->{
   boolean needsPull=false,failed=false;String result;
   try{
    Cloud c=new Cloud(Main.this);c.restore();Sync job=new Sync(Main.this,c);int sent=job.pushOnly();
    if(poll)for(String name:c.list()){
     if(name.endsWith(".vd3")&&!name.endsWith(Delta.SUFFIX)&&name.length()>=41&&job.lookup("SELECT 1 FROM seen WHERE rev=?",name.substring(0,36))<0){needsPull=true;break;}
    }
    failed=job.failed>0;result=failed?"Perlu sinkronisasi ulang":(poll?"Diperiksa ":"Unggahan selesai ")+android.text.format.DateFormat.getTimeFormat(Main.this).format(new Date());
   }catch(Exception e){failed=true;result=Cloud.explain(e);}
   final boolean pull=needsPull,fail=failed;final String message=result;
   runOnUiThread(()->{background=false;cloudStatus=message;nextCheck=SystemClock.uptimeMillis()+(fail?30000:poll?14000:0);
    if(isDestroyed()||isStoppedNow||!open||busy)return;
    ui.updateSync();if(pull&&library&&!ui.drawerOpen&&dialogs.isEmpty()&&(ui.search==null||!ui.search.hasFocus()))sync();
    else if(sheet!=null&&!sheet.dirty&&status!=null)status.setText(fail?"Lokal · menunggu cloud":"Tersimpan di perangkat");
   });
  }).start();
 }};
 void cloud(){
  if(background){msg("Sinkronisasi sedang berjalan");return;}
  if(busy||!open)return;
  if(prefs.contains("account")){
   panel().setTitle("Akun Victor").setMessage(cloudStatus+"\nSinkronisasi aktif. Putuskan untuk menghapus sesi dari perangkat. Buku lokal tetap tersedia.").setNegativeButton("Batal",null).setPositiveButton("Putuskan",(d,i)->{prefs.edit().remove("account").apply();home();}).show();return;
  }
  account.login("");
 }
 interface Login{void start(Cloud c)throws Exception;}
 void sync(){if(background){msg("Sinkronisasi sedang berjalan");return;}if(!open||busy||!library)return;if(!prefs.contains("account")){cloud();return;}runCloud(null);}
 void runCloud(Login login){
  busy=true;ui.syncing();
  new Thread(()->{
   String result;try{Cloud c=new Cloud(this);if(login!=null)login.start(c);else c.restore();
    Sync job=new Sync(this,c);int n=job.run();result=n+" perubahan tersinkron.";if(job.failed>0||job.conflicts>0){String detail=result+(job.conflicts>0?"\n"+job.conflicts+" konflik disimpan sebagai salinan.":"")+(job.failed>0?"\n"+job.failed+" gagal. "+(job.firstFailure==null?"Periksa riwayat revisi.":job.firstFailure):"");runOnUiThread(()->{busy=false;if(open&&!isDestroyed()){if(sheet==null)home();panel().setTitle("Hasil sinkronisasi").setMessage(detail).setPositiveButton("Tutup",null).show();}});return;}
   }catch(Exception ex){result=null;String reason=Cloud.explain(ex);runOnUiThread(()->{busy=false;if(open&&!isDestroyed()){if(sheet==null)home();panel().setTitle("Akun dan sinkronisasi").setMessage(reason).setPositiveButton("Tutup",null).show();}});return;}
   String text=result;runOnUiThread(()->{busy=false;cloudStatus=text;if(open&&!isDestroyed()){if(sheet==null)home();msg(text);}});
  }).start();
 }
}
