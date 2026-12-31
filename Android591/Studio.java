package id.victordays.paper;
import android.app.*;
import android.content.*;
import android.content.res.*;
import android.database.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

final class Studio {
 final Main a;
 int ink,sub,paper,card,blue,tint,line;
 boolean wide,shortScreen,focus,grid;
 int tab=0;
 String query="";
 LinearLayout shelf,body,toolbar,footer,top;
 EditText search;
 View progress;
 final ThreadPoolExecutor queue=new ThreadPoolExecutor(1,1,5,TimeUnit.SECONDS,new LinkedBlockingQueue<>());
 final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<String,Bitmap>(24);
 volatile int generation;
 Studio(Main main){a=main;grid=a.prefs.getBoolean("grid",false);}
 int d(int x){return a.dp(x);}
 boolean dark(){return a.dark;}
 void style(){
  Configuration c=a.getResources().getConfiguration();
  wide=c.screenWidthDp>=680&&c.screenHeightDp>=480;
  shortScreen=c.screenHeightDp<480;
  ink=a.fg;paper=a.bg;blue=a.accent;sub=dark()?0xffacc1b7:0xff5c657a;
  card=dark()?0xff0c1914:0xffffffff;tint=dark()?0xff144331:0xffe7edff;line=dark()?0xff30473d:0xffe1e5ef;
 }
 LinearLayout box(boolean vertical){LinearLayout v=new LinearLayout(a);v.setOrientation(vertical?1:0);v.setGravity(vertical?Gravity.START:Gravity.CENTER_VERTICAL);return v;}
 <T extends View>T add(LinearLayout p,T child,int w,int h,float weight){
  p.addView(child,new LinearLayout.LayoutParams(w>0?d(w):w,h>0?d(h):h,weight));return child;
 }
 void gap(LinearLayout p,int n){boolean v=p.getOrientation()==1;add(p,new Space(a),v?1:n,v?n:1,0);}
 void pad(View v,int x,int y){v.setPadding(d(x),d(y),d(x),d(y));}
 GradientDrawable shape(int color,int radius){GradientDrawable b=new GradientDrawable();b.setCornerRadius(d(radius));b.setColor(color);return b;}
 void click(View v,String name,int color,int radius,Runnable fn){
  v.setContentDescription(name);v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x444ed5a2),shape(color,radius),shape(Color.WHITE,radius)));
  v.setOnClickListener(x->{if(!a.open)return;if(a.busy){a.msg("Sedang menyinkronkan buku");return;}fn.run();});
 }
 TextView text(String s,int sp,int col,boolean bold){
  TextView t=new TextView(a);t.setText(s);t.setTextSize(sp);t.setTextColor(col);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",0));t.setGravity(Gravity.CENTER_VERTICAL);
  t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);return t;
 }
 Drawable icon(String key,int color){
  Drawable i=a.getDrawable(a.getResources().getIdentifier("ic_"+key,"drawable",a.getPackageName())).mutate();i.setTint(color);return i;
 }
 ImageView img(String key,int col){ImageView v=new ImageView(a);v.setImageDrawable(icon(key,col));v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);return v;}
 ImageView buttonIcon(String key){
  if(a.sheet==null&&(key.equals("grid")||key.equals("list")||key.equals("bars")||key.equals("settings")||key.equals("cloud")))return libraryIcon(key,false);
  return img(key,ink);
 }
 ImageView button(LinearLayout p,String key,String desc,Runnable fn){
  ImageView v=add(p,buttonIcon(key),48,48,0);click(v,desc,0,20,fn);v.setTooltipText(desc);return v;
 }
 void menu(String title,String[] names,java.util.function.IntConsumer fn){
  Dialog dialog=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
  a.protect(dialog);LinearLayout box=box(true);GradientDrawable surface=shape(card,22);surface.setStroke(d(1),line);box.setBackground(surface);pad(box,14,10);
  LinearLayout header=add(box,box(false),-1,55,0);
  TextView titleView=add(header,text(title,21,ink,true),0,-2,1);titleView.setTypeface(Typeface.SERIF,1);pad(titleView,10,0);button(header,"close","Tutup",dialog::dismiss);
  ScrollView scroll=add(box,new ScrollView(a),-1,0,1);LinearLayout choices=box(true);scroll.addView(choices,-1,-2);
  for(int i=0;i<names.length;i++){
   int n=i;String label=names[i];boolean danger=label.startsWith("Hapus")||label.contains("ke Sampah");
   int col=danger?0xffff817b:ink;LinearLayout row=add(choices,box(false),-1,-2,0);row.setMinimumHeight(d(52));pad(row,10,6);
   String key=danger?"trash":label.contains("Favorit")?"star":label.contains("folder")?"folder":label.contains("PIN")?"lock":label.contains("PDF")?"pdf":label.contains("gambar")?"image":label.contains("akun")?"user":"next";
   add(row,img(key,danger?col:blue),23,24,0);gap(row,12);TextView item=add(row,text(label,15,col,false),0,-2,1);item.setMaxLines(2);
   click(row,label,0,11,()->{dialog.dismiss();fn.accept(n);});
  }
  dialog.setContentView(box);dialog.show();Window win=dialog.getWindow();win.setBackgroundDrawable(new ColorDrawable(0));win.setGravity(wide?17:Gravity.BOTTOM);
  int height=Math.min(d(82+names.length*54),(int)(a.getResources().getDisplayMetrics().heightPixels*.79));
  win.setLayout(Math.min(d(480),a.getResources().getDisplayMetrics().widthPixels-d(18)),height);
  if(!wide){WindowManager.LayoutParams params=win.getAttributes();params.y=d(10);win.setAttributes(params);}

 }
 void newItem(){
  menu("Tambahkan",new String[]{"Buku baru","Impor PDF","Impor gambar","Folder baru"},i->{if(i==0)a.create();if(i==1)a.pick(true);if(i==2)a.pick(false);if(i==3)newFolder();});
 }
 void newFolder(){a.ask("Folder baru","",s->{a.db.execSQL("INSERT OR IGNORE INTO folders VALUES(?)",new Object[]{s});openFolder(s);});}
 void openFolder(String f){a.folder=f;tab=0;query="";a.home();}
 final String[] sections={"Beranda","Folder","Favorit","Disematkan","Dokumen PDF","Sampah","Terakhir dibuka","Semua buku"};
 final String[] glyphs={"home","folder","star","pin","pdf","trash","clock","book"};
 boolean collapsed;int sort;int limit=32;
 void palmMenu(){
  String[] labels={"Adaptif · prioritaskan pena","Ketat · jari untuk navigasi","Hanya pena · tanpa gestur","Gambar dengan jari"};
  menu("Pena & sentuhan",labels,i->{
   boolean pen=i==1||i==2;
   a.prefs.edit().putInt("palm5",i).putBoolean("stylus",pen).apply();
   if(a.sheet!=null)a.sheet.stylus=pen;a.msg(labels[i]);
  });
 }
 void settings(){
  menu("Pengaturan",new String[]{"Tema tampilan",a.prefs.getBoolean("bio4",false)?"Nonaktifkan biometrik":"Aktifkan biometrik","Kunci sekarang","Pulihkan versi buku","Dokumen PDF","Cadangkan koleksi","Impor cadangan","Sinkronisasi hemat data","Ganti PIN","Pena & sentuhan","Buat atau impor"},i->{
   if(i==10)newItem();if(i==9)palmMenu();
   if(i==8){a.gate.changing=true;a.locked();}
   if(i==0)menu("Tema tampilan",new String[]{"Imperial Emerald","Obsidian","Emerald Forest","Midnight Navy","Titanium","Ivory","Ikuti sistem"},j->{a.prefs.edit().putInt("skin4",j).apply();a.theme();a.home();});
   if(i==1){if(a.prefs.getBoolean("bio4",false)){a.prefs.edit().putBoolean("bio4",false).apply();a.msg("Gunakan PIN untuk masuk");}else a.gate.bio(true);}
   if(i==2)a.locked();if(i==3)a.recover();if(i==4)section(4);if(i==5||i==6)Archive.pick(a,i==5);
   if(i==7){if(a.prefs.getBoolean("delta4",false))a.msg("Mode hemat data aktif. Gunakan versi 4 di semua perangkat.");else confirm("Semua perangkat harus memakai Victor 4. Versi 3 tidak dapat membaca potongan terenkripsi baru. Aktifkan?","Aktifkan",()->{a.prefs.edit().putBoolean("delta4",true).apply();a.msg("Sinkronisasi hemat data aktif");});}
  });
 }
 void section(int i){tab=i;query="";limit=32;a.folder=null;a.home();}
 ImageView libraryIcon(String key,boolean active){
  int id=a.getResources().getIdentifier("library_"+key,"drawable",a.getPackageName());
  if(id==0)return img(key,active?blue:ink);
  int color=active?blue:dark()?0xff94d6bd:0xff336657;
  if(!active&&(key.equals("star")||key.equals("pin")||key.equals("folder")||key.equals("plus")))color=dark()?0xffe8c88e:0xff885218;
  if(key.equals("trash")&&!active)color=dark()?0xffe3a69b:0xff973b32;
  ImageView v=new ImageView(a);v.setImageResource(id);v.setColorFilter(color);v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);return v;
 }
 void sideItem(LinearLayout p,String key,String caption,boolean active,Runnable fn){
  LinearLayout row=add(p,box(false),-1,49,0);click(row,caption,active?tint:0,25,()->{closeDrawer();fn.run();});row.setSelected(active);row.setTooltipText(caption);row.setGravity(collapsed?17:Gravity.CENTER_VERTICAL);
  if(!collapsed)gap(row,12);add(row,libraryIcon(key,active),24,24,0);
  if(!collapsed){
    gap(row,13);LinearLayout words=add(row,box(true),0,-2,1);
    add(words,text(caption,15,active?blue:ink,active),-1,-2,0);
    if(key.equals("cloud")){syncLabel=add(words,text("",11,blue,false),-1,-2,0);updateSync();}
   }
 }
 void logo(LinearLayout parent){
  ImageView v=add(parent,new ImageView(a),43,44,0);v.setImageResource(a.getResources().getIdentifier("logo","drawable",a.getPackageName()));v.setScaleX(1.45f);v.setScaleY(1.45f);
  gap(parent,6);TextView t=add(parent,text("Victor Days",wide?19:18,dark()?0xffe6c78c:ink,true),0,-2,1);t.setTypeface(Typeface.SERIF,1);
 }
 LibraryLayout layout;
 LinearLayout drawer;
 View shade;
 boolean drawerOpen;
 TextView syncLabel;
 void updateSync(){
  if(syncLabel!=null)syncLabel.setText(!a.prefs.contains("account")?"Lokal":a.busy||a.background?"Menyinkronkan…":a.cloudStatus);
 }
 void syncPanel(){
  if(!a.prefs.contains("account")){a.cloud();return;}
  menu("Sinkronisasi",new String[]{"Sinkronkan sekarang","Akun Victor Days"},i->{if(i==0)a.sync();else a.cloud();});
 }
 boolean closeDrawer(){
  if(!drawerOpen)return false;
  drawerOpen=false;
  final LinearLayout panel=drawer;
  final View mask=shade;
  panel.animate().cancel();mask.animate().cancel();
  body.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
  panel.animate().translationX(-d(layout.sidebar+10)).setDuration(190).withEndAction(()->panel.setVisibility(View.GONE)).start();
  mask.animate().alpha(0).setDuration(190).withEndAction(()->mask.setVisibility(View.GONE)).start();
  return true;
 }
 void showDrawer(){
  if(drawerOpen||drawer==null||a.busy)return;
  drawerOpen=true;
  if(search!=null)search.clearFocus();
  a.getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(body.getWindowToken(),0);
  body.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
  drawer.animate().cancel();shade.animate().cancel();
  shade.setVisibility(View.VISIBLE);drawer.setVisibility(View.VISIBLE);
  shade.animate().alpha(1).setDuration(215).start();
  drawer.animate().translationX(0).setDuration(270).setInterpolator(new android.view.animation.PathInterpolator(.22f,1,.36f,1)).start();
 }
 void toggleSidebar(LinearLayout panel){
  if(layout.overlay){closeDrawer();return;}
  FrameLayout holder=(FrameLayout)panel.getParent();
  int start=holder.getWidth();
  Configuration cfg=a.getResources().getConfiguration();
  layout=new LibraryLayout(cfg.screenWidthDp,cfg.screenHeightDp,!collapsed);
  collapsed=layout.compact;available=layout.available;
  a.prefs.edit().putBoolean("compact59",collapsed).apply();
  if(sideAnimation!=null)sideAnimation.cancel();
  int end=d(layout.sidebar);
  if(!collapsed)installSidebar(holder);
  sideAnimation=android.animation.ValueAnimator.ofInt(start,end);
  sideAnimation.setDuration(260);
  sideAnimation.setInterpolator(new android.view.animation.PathInterpolator(.22f,1,.36f,1));
  sideAnimation.addUpdateListener(anim->{
   ViewGroup.LayoutParams lp=holder.getLayoutParams();lp.width=(Integer)anim.getAnimatedValue();holder.setLayoutParams(lp);
  });
  sideAnimation.addListener(new android.animation.AnimatorListenerAdapter(){
   boolean cancelled;
   public void onAnimationCancel(android.animation.Animator animator){cancelled=true;}
   public void onAnimationEnd(android.animation.Animator animator){
    if(cancelled||!holder.isAttachedToWindow()||!a.open||a.sheet!=null)return;
    if(collapsed)installSidebar(holder);
    if(shelf!=null)render();
    sideAnimation=null;
   }
  });
  sideAnimation.start();
 }
 android.animation.ValueAnimator sideAnimation;
 void installSidebar(FrameLayout holder){
  holder.removeAllViews();LinearLayout panel=box(true);holder.addView(panel,d(layout.sidebar),-1);nav(panel);
 }
 void nav(LinearLayout p){
   p.setBackground(shape(card,28));p.setClipToOutline(true);pad(p,10,8);
   LinearLayout h=add(p,box(false),-1,shortScreen?48:66,0);
   button(h,"bars",layout.overlay?"Tutup sidebar":collapsed?"Perluas sidebar":"Ciutkan sidebar",()->toggleSidebar(p));
   if(!collapsed){
    LinearLayout brand=add(h,box(true),0,-2,1);
    TextView name=add(brand,text("Victor Days",18,dark()?0xffe8c88e:ink,true),-1,28,0);name.setTypeface(Typeface.SERIF,Typeface.BOLD);name.setAutoSizeTextTypeUniformWithConfiguration(12,19,1,2);
    add(brand,text("Imperial Notes",12,sub,false),-1,20,0);
   }
   ScrollView sc=add(p,new ScrollView(a),-1,0,1);LinearLayout l=box(true);sc.addView(l,-1,-2);sc.setVerticalScrollBarEnabled(false);
   for(int k:new int[]{0,7,6,3,2})sideItem(l,glyphs[k],sections[k],tab==k&&a.folder==null,()->section(k));
   gap(l,14);add(l,new View(a),-1,1,0).setBackgroundColor(line);gap(l,8);
   if(collapsed)sideItem(l,"folder","Folder",tab==1,()->section(1));
   else {
    TextView folders=add(l,text("Folder",14,dark()?0xffe8c88e:ink,true),-1,44,0);pad(folders,13,0);
    click(folders,"Kelola folder",0,14,()->{closeDrawer();section(1);});
   }
   if(!collapsed)try(Cursor c=a.db.rawQuery("SELECT name FROM folders UNION SELECT folder FROM books WHERE deleted=0 AND folder<>'' ORDER BY 1 COLLATE NOCASE",null)){
    while(c.moveToNext()){String f=c.getString(0);sideItem(l,"folder",f,f.equals(a.folder),()->openFolder(f));}
   }
   sideItem(l,"plus","Folder baru",false,this::newFolder);
   if(!collapsed){
    int total=0,pages=0;
    try(Cursor c=a.db.rawQuery("SELECT count(*),coalesce(sum((SELECT count(*) FROM pages WHERE book=books.id)),0) FROM books WHERE deleted=0",null)){
     if(c.moveToFirst()){total=c.getInt(0);pages=c.getInt(1);}
    }
    LinearLayout scene=add(l,box(true),-1,-2,0);scene.setBackground(shape(0xff0c241e,20));scene.setClipToOutline(true);
    ((LinearLayout.LayoutParams)scene.getLayoutParams()).topMargin=d(16);
    ImageView art=add(scene,new ImageView(a),-1,-2,0);art.setAdjustViewBounds(true);art.setScaleType(ImageView.ScaleType.FIT_XY);
    art.setImageResource(a.getResources().getIdentifier("latveria","drawable",a.getPackageName()));
    TextView stats=add(scene,text(total+" buku   ·   "+pages+" halaman",13,0xffe8cf99,true),-1,40,0);stats.setGravity(17);
   }
   LinearLayout footer=shortScreen?l:p;
   sideItem(footer,"cloud","Sinkronisasi",false,this::syncPanel);
   sideItem(footer,"trash","Sampah",tab==5,()->section(5));
   sideItem(footer,"settings","Pengaturan",false,this::settings);
 }
 TextView primary(LinearLayout p,String title,Runnable fn){
  TextView v=add(p,text(title,15,0xff071c15,true),-2,48,0);pad(v,16,0);click(v,title,0xff6ee1b4,12,fn);return v;
 }
 int available;
 void home(){
  widths.clear();toolHost=null;zoomLabel=null;style();pageList=null;generation++;focus=false;progress=null;toolbar=top=footer=null;
  Configuration c=a.getResources().getConfiguration();
  layout=new LibraryLayout(c.screenWidthDp,c.screenHeightDp,a.prefs.getBoolean("compact59",false));
  drawerOpen=false;drawer=null;shade=null;syncLabel=null;search=null;collapsed=layout.compact;
  int edge=layout.edge;available=layout.available;
  FrameLayout surface=add(a.root,new FrameLayout(a),-1,0,1);
  LinearLayout frame=box(false);surface.addView(frame,-1,-1);
  if(!layout.overlay){
   FrameLayout side=add(frame,new FrameLayout(a),layout.sidebar,-1,0);
   ((LinearLayout.LayoutParams)side.getLayoutParams()).setMargins(d(6),d(8),0,d(8));installSidebar(side);
  }
  body=add(frame,box(true),0,-1,1);
  body.setPadding(d(edge),d(shortScreen?0:8),d(edge),0);
  if(layout.overlay){
   shade=new View(a);shade.setBackgroundColor(0x92000000);shade.setVisibility(View.GONE);shade.setAlpha(0);
   surface.addView(shade,-1,-1);shade.setOnClickListener(v->closeDrawer());
   drawer=box(true);drawer.setClickable(true);drawer.setVisibility(View.GONE);drawer.setTranslationX(-d(layout.sidebar+10));
   FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(d(layout.sidebar),-1,Gravity.LEFT);
   params.setMargins(d(6),d(6),0,d(6));surface.addView(drawer,params);nav(drawer);
  }
  LinearLayout h=add(body,box(false),-1,shortScreen?50:60,0);
  if(layout.overlay)button(h,"bars","Buka sidebar",this::showDrawer);
  String caption=a.folder!=null&&tab==0?a.folder:tab==0?"Perpustakaan":sections[tab];
  TextView title=add(h,text(caption,available>=540?28:22,ink,true),0,-2,1);title.setTypeface(Typeface.SERIF,Typeface.BOLD);
  if(tab==0&&a.folder!=null)button(h,"more","Kelola folder",a::manage);
  if(tab==1)button(h,"plus","Folder baru",this::newFolder);
  if(tab!=1){
   LinearLayout find=available>=540?add(h,box(false),Math.min(440,available/2),46,0):add(body,box(false),-1,46,0);
   GradientDrawable border=shape(card,23);border.setStroke(d(1),line);find.setBackground(border);gap(find,13);
   add(find,libraryIcon("search",false),22,24,0);gap(find,10);
   search=add(find,new EditText(a),0,-1,1);search.setBackground(null);search.setHint("Cari buku atau folder");search.setTextSize(16);search.setTextColor(ink);search.setHintTextColor(sub);search.setSingleLine();search.setText(query);search.setImeOptions(3);
   ImageView clear=button(find,"close","Hapus pencarian",()->search.setText(""));clear.setVisibility(query.isEmpty()?8:0);
   search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int i,int j,int k){}public void onTextChanged(CharSequence s,int i,int j,int k){}public void afterTextChanged(Editable e){query=e.toString();limit=32;clear.setVisibility(query.isEmpty()?8:0);a.timer.removeCallbacks(refresh);a.timer.postDelayed(refresh,160);}});
  }
  ScrollView sc=add(body,new ScrollView(a),-1,0,1);sc.setVerticalScrollBarEnabled(false);
  shelf=box(true);sc.addView(shelf,-1,-2);render();arrive(shelf);
 }
 final Runnable refresh=()->{if(shelf!=null&&shelf.isAttachedToWindow())render();};
 void syncing(){
  if(body==null||!body.isAttachedToWindow())return;updateSync();
  TextView p=text("Menyinkronkan buku…",14,blue,true);p.setGravity(17);p.setBackground(shape(tint,12));body.addView(p,0,new LinearLayout.LayoutParams(-1,d(34)));progress=p;
 }
 void folderList(){
  gap(shelf,14);
  try(Cursor c=a.db.rawQuery("SELECT name,(SELECT count(*) FROM books WHERE deleted=0 AND folder=folders.name) FROM folders ORDER BY name COLLATE NOCASE",null)){
   if(c.getCount()==0){primary(shelf,"Buat folder",this::newFolder);return;}
   while(c.moveToNext()){
    String f=c.getString(0);LinearLayout row=add(shelf,box(false),-1,76,0);pad(row,14,0);click(row,f,card,18,()->openFolder(f));
    add(row,libraryIcon("folder",false),38,42,0);gap(row,12);LinearLayout words=add(row,box(true),0,-2,1);
    add(words,text(f,17,ink,true),-1,-2,0);add(words,text(c.getInt(1)+" buku",13,sub,false),-1,-2,0);
    button(row,"more","Kelola "+f,()->{a.folder=f;a.manage();});gap(shelf,10);
   }
  }
 }
 static class Book{
  long id,page,updated;String name,folder;int count,cover,flags,pending;long deleted;
  Book(long page,long stamp){this.page=page;updated=stamp;}
  Book(Cursor c){id=c.getLong(0);name=c.getString(1);count=c.getInt(2);folder=c.getString(3);updated=c.getLong(4);cover=c.getInt(5);flags=c.getInt(6);deleted=c.getLong(7);pending=c.getInt(8);}
 }
 void read(Book b){a.prefs.edit().putLong("last",b.id).apply();a.edit(b.id,b.name);}
 void welcome(Book b,ArrayList<Book> books){
  boolean fresh=b==null,large=available>=620;
  gap(shelf,wide?15:12);
  LinearLayout panel=add(shelf,box(false),-1,large?204:164,0);
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff122624,0xff195846});
  g.setCornerRadius(d(18));g.setStroke(d(1),0xff346051);panel.setBackground(g);panel.setClipToOutline(true);
  gap(panel,large?30:16);
  LinearLayout info=add(panel,box(true),0,-2,1);
  TextView label=add(info,text(fresh?"Victor Days":"Lanjutkan menulis",large?15:13,0xffe8c88e,true),-1,23,0);label.setLetterSpacing(.01f);
  TextView title=add(info,text(fresh?"Ruang catatan Anda":b.name,large?32:23,0xfffff3de,false),-1,large?51:36,0);
  title.setTypeface(Typeface.SERIF,Typeface.BOLD);title.setAutoSizeTextTypeUniformWithConfiguration(14,large?32:23,1,2);
  int pos=fresh?0:Math.max(0,Math.min(b.count-1,a.prefs.getInt("page"+b.id,0)));
  String note=fresh?"Pilih sampul dan kertas.":"Halaman "+(pos+1)+" dari "+b.count+(b.folder.isEmpty()?"":"   /   "+b.folder);
  add(info,text(note,large?14:12,0xffbfd9d0,false),-1,24,0);gap(info,large?12:6);
  TextView action=primary(info,fresh?"Buat buku":"Buka halaman  →",()->{if(fresh)a.create();else read(b);});
  action.setTextSize(14);action.setGravity(17);
  if(available>=300){
   FrameLayout art=add(panel,new FrameLayout(a),large?320:available<360?90:118,-1,0);
   art.setClipChildren(false);art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   if(large&&!fresh){
    try(Cursor c=a.db.rawQuery("SELECT id FROM pages WHERE book=? ORDER BY ord,id LIMIT 1 OFFSET ?",new String[]{""+b.id,""+pos})){
     if(c.moveToFirst()){ImageView page=new ImageView(a);page.setScaleType(ImageView.ScaleType.CENTER_CROP);page.setBackgroundColor(0xfffffbf2);
      FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(d(205),d(286));p.leftMargin=d(74);p.topMargin=d(22);art.addView(page,p);page.setRotation(8);preview(page,new Book(c.getLong(0),b.updated));}
    }
   }
   if(large&&fresh)for(int i:new int[]{-1,1}){
    Folio extra=new Folio(a,i<0?1:3,i<0?"Ide":"Jurnal");FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(112),d(142),17);art.addView(extra,lp);extra.setTranslationX(d(64)*i);extra.setRotation(i*13);
   }
   int size=large?126:available<360?65:81;
   Folio cover=new Folio(a,fresh?0:b.cover,fresh?"Catatan":b.name);
   FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(d(size),d((int)(size*1.27)),large&&!fresh?Gravity.START|Gravity.CENTER_VERTICAL:17);
   if(large&&!fresh)lp.leftMargin=d(9);art.addView(cover,lp);cover.setRotation(large?-8:-6);
  }
  if(!fresh)panel.setOnClickListener(v->{if(a.open&&!a.busy)read(b);});
  if(fresh){
   gap(shelf,14);TextView t=add(shelf,text("Mulai dari kertas",21,ink,false),-1,43,0);t.setTypeface(Typeface.SERIF);
   int cols=available>=820?5:available>=510?3:2;int i=0;LinearLayout row=null;
   for(int paperId:new int[]{0,1,2,3,4,5,6,7,14,17}){
    if(i%cols==0)row=add(shelf,box(false),-1,132,0);else gap(row,10);
    LinearLayout item=add(row,box(true),0,120,1);pad(item,9,9);
    add(item,new Paper(a,paperId),-1,75,0);
    add(item,text(Paper.names[paperId],13,ink,true),-1,28,0).setGravity(17);
    click(item,Paper.names[paperId],card,11,()->gallery(null,paperId));i++;
   }
   while(i++%cols!=0){gap(row,10);add(row,new Space(a),0,1,1);}
   return;
  }
  int cap=large?3:2,n=0;LinearLayout pins=null;
  for(Book item:books)if((item.flags&2)!=0){
   if(n==0){gap(shelf,8);add(shelf,text("Disematkan",15,ink,true),-1,40,0);pins=add(shelf,box(false),-1,60,0);}else gap(pins,10);
   LinearLayout cell=add(pins,box(false),0,-1,1);pad(cell,10,6);click(cell,item.name,card,9,()->read(item));
   add(cell,new Folio(a,item.cover,item.name),34,44,0);gap(cell,10);add(cell,text(item.name,14,ink,true),0,-2,1);
   if(++n==cap)break;
  }
  if(pins!=null)while(n++<cap){gap(pins,10);add(pins,new Space(a),0,1,1);}
 }
 void render(){
  generation++;queue.getQueue().clear();shelf.removeAllViews();if(tab==1){folderList();return;}
  ArrayList<Book> books=new ArrayList<>();Book last=null;
  String filter=tab==5?"deleted>0 AND deleted<9223372036854775807":"deleted=0";
  if(tab==2)filter+=" AND (flags & 1)!=0";if(tab==3)filter+=" AND (flags & 2)!=0";
  if(tab==4)filter+=" AND EXISTS(SELECT 1 FROM pages WHERE book=books.id AND source LIKE '%.pdf')";
  String order=tab==5?"deleted DESC":tab==6?"updated DESC":new String[]{"(flags & 2) DESC,updated DESC","title COLLATE NOCASE","id DESC"}[sort];
  try(Cursor c=a.db.rawQuery("SELECT id,title,(SELECT count(*) FROM pages WHERE book=books.id),folder,updated,cover,flags,deleted,pending FROM books WHERE "+filter+" AND (?='1' OR folder=?) AND instr(lower(title||' '||folder),lower(?))>0 ORDER BY "+order+",id DESC",new String[]{a.folder==null?"1":"0",a.folder==null?"":a.folder,query.trim()})){
   while(c.moveToNext()){Book b=new Book(c);books.add(b);if(b.id==a.prefs.getLong("last",-1))last=b;}
  }
  if(tab==6){
   long fallback=a.prefs.getLong("last",-1);
   books.removeIf(b->b.id!=fallback&&!a.prefs.contains("visit59."+b.id));
   books.sort((x,y)->Long.compare(a.prefs.getLong("visit59."+y.id,y.id==fallback?1:0),a.prefs.getLong("visit59."+x.id,x.id==fallback?1:0)));
  }
  if(tab==0&&a.folder==null&&query.isEmpty()){
   if(last==null)for(Book candidate:books)if(last==null||candidate.updated>last.updated)last=candidate;
   welcome(last!=null?last:books.isEmpty()?null:books.get(0),books);
   if(!books.isEmpty())templates();
   if(books.isEmpty()){gap(shelf,16);primary(shelf,"Impor atau buat folder",this::newItem);return;}
  }
  LinearLayout h=add(shelf,box(false),-1,56,0);
  add(h,text(query.isEmpty()? "Koleksi buku  ·  "+books.size():"Hasil  ·  "+books.size(),18,ink,true),0,-2,1);

  if(tab!=5&&tab!=6)button(h,"sort","Urutkan",()->menu("Urutkan",new String[]{"Disematkan dan diubah","Judul A–Z","Dibuat terbaru"},i->{sort=i;render();}));
  if(wide){
   for(boolean gallery:new boolean[]{true,false}){
    ImageView control=button(h,gallery?"grid":"list",gallery?"Galeri":"Daftar",()->{grid=gallery;a.prefs.edit().putBoolean("grid",grid).apply();render();});
    if(grid==gallery){control.setColorFilter(blue);control.setBackground(shape(tint,9));control.setSelected(true);}
   }
  }else button(h,grid?"list":"grid",grid?"Tampilan daftar":"Tampilan kisi",()->{grid=!grid;a.prefs.edit().putBoolean("grid",grid).apply();render();});
  if(books.isEmpty()){
   gap(shelf,20);TextView v=add(shelf,text(!query.isEmpty()?"Tidak ada judul yang cocok":tab==5?"Sampah kosong":"Belum ada buku di sini",17,sub,false),-1,50,0);v.setGravity(17);
   if(tab!=5&&query.isEmpty()){LinearLayout center=add(shelf,box(false),-1,64,0);center.setGravity(17);primary(center,"＋ Buat atau impor",this::newItem);}
  }
  int cols=grid?Math.min(5,Math.max(1,(available+14)/(wide?190:available>=530?163:140))):1;
  LinearLayout row=null;int j=0;
  for(Book b:books){
   if(j==limit)break;
   if(j%cols==0){row=add(shelf,box(false),-1,-2,0);gap(shelf,18);}else gap(row,14);
   tile(row,b,cols>1,(available-14*(cols-1))/cols);j++;
  }
  while(j%cols!=0){gap(row,14);add(row,new Space(a),0,1,1);j++;}
  if(books.size()>limit)primary(shelf,"Muat lagi",()->{limit+=32;render();});
  gap(shelf,15);
 }
 void update(Book b,String fields,Object...args){
  Object[] v=Arrays.copyOf(args,args.length+2);v[args.length]=System.currentTimeMillis();v[args.length+1]=b.id;
  a.db.execSQL("UPDATE books SET "+fields+",pending=1,updated=? WHERE id=?",v);render();
 }
 void confirm(String question,String action,Runnable yes){
  a.panel().setTitle(question).setNegativeButton("Batal",null).setPositiveButton(action,(d,i)->{if(a.open&&!a.busy)yes.run();}).show();
 }
 void options(Book b){
  if(b.deleted>0){
   menu(b.name,new String[]{"Pulihkan buku","Hapus permanen"},i->{
    if(!a.open||a.busy||a.background){a.msg("Tunggu sinkronisasi selesai");return;}
    if(i==0){update(b,"deleted=0");return;}
    a.panel().setTitle("Hapus permanen?").setMessage("“"+b.name+"” dan riwayat lokalnya tidak bisa dipulihkan dari Sampah. Penghapusan ikut disinkronkan. Cadangan ekspor dan riwayat terenkripsi di server tetap ada.")
     .setNegativeButton("Batal",null).setPositiveButton("Hapus permanen",(d,n)->{
      if(!a.open||a.busy||a.background){a.msg("Tunggu hingga proses selesai");return;}
      if(a.prefs.contains("outbox-"+b.id)){a.msg("Selesaikan unggahan tertunda dahulu");return;}
      a.busy=true;
      new Thread(()->{
       boolean ok=false;
       try{new Sync(a,null).purge(b.id,b.deleted);ok=true;}catch(Exception ignored){}
       final boolean done=ok;
       a.runOnUiThread(()->{a.busy=false;if(a.isDestroyed()||!a.open)return;a.nextCheck=0;render();a.msg(done?"Buku dihapus permanen":"Belum terhapus. Periksa kembali Sampah.");});
      }).start();
     }).show();
   });return;
  }
  menu(b.name,new String[]{"Ganti judul","Pindahkan ke folder","Ganti sampul",(b.flags&1)==0?"Tambah ke Favorit":"Keluarkan dari Favorit",(b.flags&2)==0?"Sematkan":"Lepas sematan","Duplikasi","Pindahkan ke Sampah"},i->{
   if(i==0)a.ask("Judul buku",b.name,s->update(b,"title=?",s));
   if(i==1)a.folders(b.id);if(i==2)gallery(b);
   if(i==3||i==4)update(b,"flags=?",b.flags^(i==3?1:2));
   if(i==5){
    a.db.beginTransaction();try{
     a.db.execSQL("INSERT INTO books(title,updated,folder,cover,paper,format) SELECT 'Salinan '||substr(title,1,100),?,folder,cover,paper,format FROM books WHERE id=?",new Object[]{System.currentTimeMillis(),b.id});
     long k=android.database.DatabaseUtils.longForQuery(a.db,"SELECT last_insert_rowid()",null);
     a.db.execSQL("INSERT INTO pages(book,source,idx,ink,ord,paper,format,bookmark) SELECT ?,source,idx,ink,ord,paper,format,bookmark FROM pages WHERE book=?",new Object[]{k,b.id});a.db.setTransactionSuccessful();
    }finally{a.db.endTransaction();}section(0);
   }
   if(i==6)confirm("Pindahkan ke Sampah?","Pindahkan",()->update(b,"deleted=?",System.currentTimeMillis()));
  });
 }
 void tile(LinearLayout row,Book b,boolean tiled,int width){
  LinearLayout tile=add(row,box(tiled),0,-2,1);
  if(!tiled)pad(tile,12,9);
  click(tile,b.name+", "+b.count+" halaman",tiled?0:card,12,()->{if(b.deleted>0)options(b);else read(b);});tile.setOnLongClickListener(v->{if(a.open&&!a.busy)options(b);return true;});
  add(tile,new Folio(a,b.cover,b.name),tiled?-1:48,tiled?(int)(width*1.25f):62,0);
  gap(tile,tiled?5:12);
  LinearLayout details=add(tile,box(false),tiled?-1:0,-2,tiled?0:1);LinearLayout info=add(details,box(true),0,-2,1);
  String prefix=((b.flags&2)!=0?"◆ ":"")+((b.flags&1)!=0?"★ ":"");
  add(info,text(prefix+b.name,17,ink,true),-1,-2,0);
  String state=a.prefs.contains("account")?(b.pending==1?" · Lokal":" · Cloud"):"";
  String meta=b.count+" hal."+state;
  if(!tiled&&available>=520){
   add(details,text(meta+(state.isEmpty()?"   ·   Perangkat":""),13,sub,false),-2,-2,0);
   meta=(b.folder.isEmpty()?"Tanpa folder":b.folder)+"   ·   Halaman "+Math.min(b.count,1+a.prefs.getInt("page"+b.id,0))+" dari "+b.count;
  }
  add(info,text(meta,12,sub,false),-1,-2,0);
  button(details,"more","Pilihan "+b.name,()->options(b));
 }
 void gallery(Book b){gallery(b,0);}
 void gallery(Book b,int preset){
  boolean editing=b!=null;int[] choice={editing?b.cover:0,0,0};String[] dest={a.folder==null?"":a.folder};
  Dialog dlg=new Dialog(a,android.R.style.Theme_Material_NoActionBar);a.protect(dlg);
  LinearLayout col=box(true);col.setBackgroundColor(paper);pad(col,wide?24:14,14);
  LinearLayout h=add(col,box(false),-1,60,0);button(h,"close","Batal",dlg::dismiss);
  TextView heading=add(h,text(editing?"Sampul":"Buku baru",wide?28:21,ink,true),0,-2,1);heading.setTypeface(Typeface.SERIF,1);
  ScrollView sc=add(col,new ScrollView(a),-1,0,1);LinearLayout layout=box(!wide);sc.addView(layout,-1,-2);
  LinearLayout left=add(layout,box(true),wide?Math.min(308,available/2):-1,-2,0);gap(left,12);
  Folio sample=add(left,new Folio(a,choice[0],editing?b.name:"Catatan"),-1,wide?265:155,0);
  EditText title=new EditText(a);title.setTextColor(ink);title.setHintTextColor(sub);title.setHint("Judul buku");title.setSingleLine();title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});title.setBackground(shape(card,12));pad(title,12,0);
  if(!editing){
   gap(left,14);add(left,title,-1,52,0);
   title.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int i,int j,int k){}public void onTextChanged(CharSequence s,int i,int j,int k){sample.title=s.length()==0?"Catatan":s.toString();sample.invalidate();}public void afterTextChanged(Editable e){}});
   gap(left,8);TextView folder=add(left,text(dest[0].isEmpty()?"Tanpa folder":dest[0],16,ink,true),-1,50,0);pad(folder,12,0);
   folder.setCompoundDrawablesWithIntrinsicBounds(icon("folder",blue),null,icon("next",sub),null);folder.setCompoundDrawablePadding(d(12));
   click(folder,"Pilih folder",card,12,()->{ArrayList<String> f=new ArrayList<>();f.add("Tanpa folder");try(Cursor c=a.db.rawQuery("SELECT name FROM folders ORDER BY name",null)){while(c.moveToNext())f.add(c.getString(0));}menu("Folder",f.toArray(new String[0]),i->{dest[0]=i==0?"":f.get(i);folder.setText(f.get(i));});});
  }
  if(wide)gap(layout,20);
  LinearLayout right=add(layout,box(true),wide?0:-1,-2,wide?1:0);
  add(right,text("Sampul  ·  52",19,ink,true),-1,48,0);
  HorizontalScrollView strip=add(right,new HorizontalScrollView(a),-1,140,0);LinearLayout items=box(false);strip.addView(items);
  ArrayList<View> covers=new ArrayList<>();Runnable mark=()->{for(int i=0;i<covers.size();i++)covers.get(i).setBackground(shape(i==choice[0]?blue:0,9));};
  for(int k=0;k<52;k++){int id=k;FrameLayout item=add(items,new FrameLayout(a),106,133,0);gap(items,7);covers.add(item);
   item.addView(new Folio(a,id,""),new FrameLayout.LayoutParams(d(99),d(126),17));item.setContentDescription(Folio.name(id));item.setOnClickListener(v->{choice[0]=id;sample.design=id;sample.invalidate();mark.run();});}
  mark.run();strip.post(()->strip.scrollTo(d(choice[0]*113),0));
  if(!editing){
   add(right,text("Kertas",19,ink,true),-1,48,0);
   ArrayList<View> samples=new ArrayList<>();LinearLayout line=null;int cols=wide&&a.getResources().getConfiguration().screenWidthDp>=870?4:3;
   for(int k=0;k<20;k++){int id=k;if(k%cols==0)line=add(right,box(false),-1,104,0);
    LinearLayout item=add(line,box(true),0,98,1);pad(item,5,5);add(item,new Paper(a,k),-1,60,0);
    TextView label=add(item,text(Paper.names[k],13,ink,false),-1,28,0);label.setGravity(17);samples.add(item);
    item.setOnClickListener(v->{choice[1]=id;for(View x:samples)x.setBackground(null);GradientDrawable border=shape(tint,9);border.setStroke(d(2),blue);v.setBackground(border);});}
   samples.get(preset).performClick();
   LinearLayout options=add(right,box(false),-1,60,0);
   for(int k=0;k<2;k++){int mask=k==0?2:1;String[] labels=k==0?new String[]{"A4","A5"}:new String[]{"Potret","Lanskap"};
    TextView v=add(options,text(labels[0],16,blue,true),0,48,1);v.setGravity(17);
    click(v,"Pilih "+(k==0?"ukuran":"orientasi"),tint,12,()->menu("Pilih",labels,i->{choice[2]=(choice[2]&~mask)|(i*mask);v.setText(labels[i]);}));gap(options,8);
   }
  }
  primary(h,editing?"Simpan":"Buat buku",()->{
   if(!a.open||a.busy)return;dlg.dismiss();if(editing){update(b,"cover=?",choice[0]);return;}
   a.newCover=choice[0];a.newPaper=choice[1];a.newFormat=choice[2];a.folder=dest[0].isEmpty()?null:dest[0];String name=title.getText().toString().trim();a.addBook(name.isEmpty()?"Catatan":name,null,1);
  });
  dlg.setContentView(col);dlg.show();Window win=dlg.getWindow();win.setLayout(wide?(int)(a.getResources().getDisplayMetrics().widthPixels*.94):-1,(int)(a.getResources().getDisplayMetrics().heightPixels*.87));win.setGravity(wide?17:Gravity.BOTTOM);win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
 }
 void preview(ImageView image,Book book){
  String key=book.page+":"+book.updated;
  image.setTag(key);Bitmap cached=cache.get(key);if(cached!=null){image.setImageBitmap(cached);return;}
  int gen=generation;
  queue.execute(()->{
   if(gen!=generation)return;
   try(Cursor c=a.db.rawQuery("SELECT source,idx,ink,paper,format FROM pages WHERE id=?",new String[]{""+book.page})){
    if(!c.moveToFirst())return;byte[] raw=Device.read(c.getBlob(2));String source=c.getString(0);

    Bitmap bmp=Bitmap.createBitmap(208,294,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bmp);canvas.drawColor(Color.WHITE);
    float height=c.getInt(4)%2==0?1414:707;
    if(source==null){canvas.save();canvas.scale(.208f,294/height);Paper.draw(canvas,c.getInt(3),1000,height,false);canvas.restore();}
    if(source!=null){
     java.io.File tmp=Device.temp(a,new java.io.File(a.getFilesDir(),source));
     try{
      if(source.endsWith(".pdf")){
       try(android.graphics.pdf.PdfRenderer pdf=new android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(tmp,android.os.ParcelFileDescriptor.MODE_READ_ONLY));android.graphics.pdf.PdfRenderer.Page page=pdf.openPage(c.getInt(1))){
        height=1000f*page.getHeight()/page.getWidth();page.render(bmp,null,null,1);}
      }else{
       Bitmap pic=ImageDecoder.decodeBitmap(ImageDecoder.createSource(tmp),(dec,info,src)->{dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);dec.setTargetSize(208,294);});
       canvas.drawBitmap(pic,0,0,null);pic.recycle();
      }
     }finally{tmp.delete();}
    }
    if(raw!=null&&raw.length>4){
     canvas.saveLayer(0,0,208,294,null);canvas.scale(.208f,294/height);Paint paint=new Paint(3);paint.setStrokeCap(Paint.Cap.ROUND);
     try(java.io.DataInputStream in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(raw))){
      for(int n=in.readInt();n>0;n--){
       Sheet.Mark m=new Sheet.Mark();m.tool=in.readInt();m.color=in.readInt();m.size=Math.max(4,in.readFloat());m.asset=in.readUTF();
       for(int j=in.readInt();j>0;j--){m.add(in.readFloat(),in.readFloat());m.press.set(m.pts.size()-1,in.readFloat());}
       if(m.asset.isEmpty())m.draw(canvas,paint);else if(m.asset.matches("[a-f0-9-]{36}[.]png"))Sheet.drawPicture(a,canvas,m);
      }
     }
    }
    if(canvas.getSaveCount()>1)canvas.restore();
    a.runOnUiThread(()->{if(gen==generation&&a.open&&key.equals(image.getTag())){cache.put(key,bmp);image.setImageBitmap(bmp);}});
   }catch(Exception ignored){/* Cover remains visible if preview is unavailable. */}
  });
 }

 ListView pageList;
 void pageChanged(){
  if(a.sheet!=null)showZoom(a.sheet.zoom);
  if(pageList!=null){
   ((BaseAdapter)pageList.getAdapter()).notifyDataSetChanged();
   if(a.pos<pageList.getFirstVisiblePosition()||a.pos>pageList.getLastVisiblePosition())pageList.setSelection(a.pos);
  }
 }
 void organize(){
  menu("Halaman "+(a.pos+1),new String[]{"Pilih kertas","Sisipkan setelah halaman ini","Duplikasi halaman","Geser ke kiri","Geser ke kanan","Tandai / lepas penanda","Daftar penanda","Hapus halaman"},this::pageAction);
 }
 void pageAction(int i){
   if(i==0){
    if(a.sheet.base!=null){a.msg("Halaman impor memakai latar dokumen asli");return;}
    menu("Kertas halaman ini",Paper.names,k->{a.sheet.paper=k;a.sheet.adaptInk();tools();a.sheet.invalidate();a.db.execSQL("UPDATE pages SET paper=? WHERE id=?",new Object[]{k,a.id});a.touchBook();cache.evictAll();pageChanged();});
   }
   if(i==1||i==2)a.changePage(i);
   if(i==3||i==4)a.changePage(i+1);
   if(i==5){a.db.execSQL("UPDATE pages SET bookmark=1-bookmark WHERE id=?",new Object[]{a.id});a.touchBook();a.msg("Penanda diperbarui");pageChanged();}
   if(i==6){ArrayList<Integer> idx=new ArrayList<>();ArrayList<String> names=new ArrayList<>();try(Cursor c=a.db.rawQuery("SELECT id FROM pages WHERE book=? AND bookmark=1 ORDER BY ord,id",new String[]{""+a.book})){while(c.moveToNext()){int n=a.ids.indexOf(c.getLong(0));idx.add(n);names.add("Halaman "+(n+1));}}
    if(idx.isEmpty())a.msg("Belum ada penanda");else menu("Penanda",names.toArray(new String[0]),j->a.go(idx.get(j)));
   }
   if(i==7)confirm("Hapus halaman ini?","Hapus",()->a.changePage(3));
 }
 final LinkedHashMap<Long,String> tabs=new LinkedHashMap<>();
 final String[] modes={"OFF","Natural","Smart","Elegant"};
 void selectMode(Sheet s,TextView label){
  menu("Rapikan tulisan",new String[]{"Nonaktif","Natural · haluskan goresan","Smart · selaraskan satu baris","Elegant · perapian lebih kuat"},i->{
   if(a.sheet!=s)return;s.finish();s.forget();s.mode=i;a.prefs.edit().putInt("mode55",i).apply();
   if(label!=null)label.setText("Rapikan · "+modes[i]);tools();
   if(i>=2)a.msg("Jeda sejenak setelah menulis. Gunakan Undo untuk kembali.");
  });
 }
 void recent(long book,String title){
  tabs.remove(book);tabs.put(book,title);if(tabs.size()>8)tabs.remove(tabs.keySet().iterator().next());
 }
 void navigate(long target,boolean close){
  if(a.busy||!a.open||a.sheet==null)return;
  Sheet s=a.sheet;s.finish();s.flushLine();if(!a.save())return;
  if(close){tabs.remove(target);if(target!=a.book){editor();return;}}
  ArrayList<Long> candidates=new ArrayList<>(tabs.keySet());Collections.reverse(candidates);
  if(!close){candidates.clear();candidates.add(target);}
  for(long key:candidates){
   try(Cursor c=a.db.rawQuery("SELECT title FROM books WHERE id=? AND deleted=0 AND EXISTS(SELECT 1 FROM pages WHERE book=books.id)",new String[]{""+key})){
    if(c.moveToFirst()){a.edit(key,c.getString(0));return;}
   }tabs.remove(key);
  }
  a.home();
 }
 void documentTabs(){
  recent(a.book,a.title);
  HorizontalScrollView viewport=add(top,new HorizontalScrollView(a),0,52,1);viewport.setHorizontalScrollBarEnabled(false);
  LinearLayout items=box(false);viewport.addView(items);
  ArrayList<Long> keys=new ArrayList<>(tabs.keySet());Collections.reverse(keys);
  for(long id:keys){
   boolean current=id==a.book;LinearLayout tab=add(items,box(false),-2,48,0);
   tab.setBackground(shape(current?tint:card,10));
   LinearLayout name=add(tab,box(true),-2,-1,0);pad(name,9,2);
   TextView title=add(name,text(tabs.get(id),current?17:15,current?blue:ink,true),-2,current?27:44,0);
   title.setTypeface(Typeface.SERIF,Typeface.BOLD);title.setIncludeFontPadding(false);
   title.setMaxWidth(d(wide?155:Math.max(55,a.getResources().getConfiguration().screenWidthDp-313)));
   if(current){a.status=add(name,text(a.sheet.dirty?"Menyimpan…":"Tersimpan",11,sub,false),-2,17,0);a.status.setIncludeFontPadding(false);}
   click(name,tabs.get(id),0,9,()->{if(current)organize();else navigate(id,false);});
   button(tab,"close","Tutup "+tabs.get(id),()->navigate(id,true));gap(items,5);
  }
 }
 void templates(){
  gap(shelf,14);LinearLayout title=add(shelf,box(false),-1,54,0);
  add(title,text("Mulai catatan",available<350?16:19,ink,true),0,-2,1);
  TextView all=add(title,text("Semua kertas",13,ink,true),-2,48,0);pad(all,12,0);
  click(all,"Semua kertas",tint,10,()->menu("Jenis kertas",Paper.names,i->gallery(null,i)));
  HorizontalScrollView sc=add(shelf,new HorizontalScrollView(a),-1,115,0);sc.setHorizontalScrollBarEnabled(false);
  LinearLayout strip=box(false);sc.addView(strip);int size=Math.max(100,(available-50)/6);
  for(int k:new int[]{0,1,2,3,4,17}){
   LinearLayout cell=add(strip,box(true),size,110,0);pad(cell,8,8);add(cell,new Paper(a,k),-1,66,0);
   add(cell,text(Paper.names[k],12,ink,true),-1,28,0).setGravity(17);
   click(cell,Paper.names[k],card,10,()->gallery(null,k));gap(strip,10);
  }
 }
 void arrive(View v){
  if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
  v.setTranslationY(d(6));v.setAlpha(.74f);v.animate().translationY(0).alpha(1).setDuration(195).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 void layoutMenu(){
  menu("Tata letak",new String[]{a.prefs.getBoolean("rail55",true)?"Sembunyikan panel halaman":"Tampilkan panel halaman","Lebar panel halaman","Pindahkan alat ke atas / bawah"},i->{
   if(i==1){menu("Lebar panel",new String[]{"Ringkas","Sedang","Lebar"},k->{a.prefs.edit().putInt("railWidth55",new int[]{96,128,170}[k]).putBoolean("rail55",true).apply();editor();});return;}
   if(i==2){barY=-1;barX=.5f;}
   String key=i==0?"rail55":"bottom55";a.prefs.edit().putBoolean(key,!a.prefs.getBoolean(key,i==0||!wide)).apply();editor();
  });
 }
 TextView zoomLabel;
 void showZoom(float value){
  if(zoomLabel!=null)zoomLabel.setText(Math.round(value*100)+"%");
 }
 void magnify(float factor){
  Sheet s=a.sheet;
  s.finish();
  float next=Math.max(1,Math.min(5,s.zoom*factor));
  float ratio=next/s.zoom;
  float x=s.getWidth()/2f,y=s.getHeight()/2f;
  s.dx=x-(x-s.left)*ratio-Math.max(0,x-s.w*s.scale*ratio/2);
  s.dy=y-(y-s.top)*ratio-Math.max(0,y-s.h*s.scale*ratio/2);
  s.zoom=next;
  if(factor==0){s.dx=s.dy=0;}
  showZoom(next);s.invalidate();
 }
 boolean showPhoneTools,phonePages;
 boolean panelOpen(){return wide?a.prefs.getBoolean("rail55",true):phonePages;}
 void setPagePanel(boolean enabled){
  if(wide)a.prefs.edit().putBoolean("rail55",enabled).apply();else phonePages=enabled;
  editor();
 }
 final ArrayList<ImageView> widths=new ArrayList<>();
 void updateWidths(){
  for(ImageView sample:widths){
   boolean active=a.sheet.tool!=2&&a.sheet.tool!=3&&a.sheet.width==(Integer)sample.getTag();
   sample.setSelected(active);sample.setColorFilter(active?blue:ink);
   sample.setBackground(shape(active?tint:0,15));
  }
 }
 void widthButton(LinearLayout list,int width,String title){
  ImageView sample=add(list,new ImageView(a),46,46,0);
  sample.setImageResource(a.getResources().getIdentifier("width_"+width,"drawable",a.getPackageName()));
  sample.setTag(width);sample.setTooltipText(title);
  click(sample,title,0,15,()->{
   Sheet s=a.sheet;s.finish();
   if(s.tool==2||s.tool==3)a.pen(0);
   s.width=width;tools();
  });
  widths.add(sample);
 }
 void editorRail(LinearLayout workspace){
  ScrollView rail=add(workspace,new ScrollView(a),54,-1,0);rail.setVerticalScrollBarEnabled(false);rail.setFillViewport(true);
  LinearLayout list=box(true);rail.addView(list,-1,-2);list.setGravity(Gravity.CENTER_HORIZONTAL);
  button(list,"book","Kelola halaman",this::organize);
  button(list,"pen","Pengaturan alat",this::palette);
  button(list,"grid","Kertas",()->pageAction(0));
  button(list,"star","Tandai atau lepas penanda",()->pageAction(5));
  button(list,"settings","Pena dan sentuhan",this::palmMenu);
  boolean open=panelOpen();
  ImageView pages=button(list,"list",open?"Sembunyikan panel halaman":"Tampilkan panel halaman",()->setPagePanel(!open));
  if(open){pages.setBackground(shape(tint,12));pages.setColorFilter(blue);}
  gap(list,10);add(list,new View(a),28,1,0).setBackgroundColor(line);gap(list,10);
  widthButton(list,1,"Tipis");widthButton(list,3,"Sedang");widthButton(list,6,"Tebal");
  gap(list,10);add(list,new View(a),28,1,0).setBackgroundColor(line);gap(list,10);
  ImageView marks=add(list,new ImageView(a),48,48,0);
  marks.setImageResource(a.getResources().getIdentifier("marked_pages","drawable",a.getPackageName()));
  marks.setColorFilter(dark()?0xffe8c88e:0xff805526);marks.setTooltipText("Halaman bertanda");
  click(marks,"Halaman bertanda",0,16,()->pageAction(6));
  add(list,new Space(a),1,12,1);
  try(Cursor c=a.db.rawQuery("SELECT cover FROM books WHERE id=?",new String[]{Long.toString(a.book)})){
   if(c.moveToFirst()){
    LinearLayout active=add(list,box(true),50,68,0);active.setGravity(17);
    add(active,new Folio(a,c.getInt(0),a.title),36,46,0);
    active.setTooltipText("Buku terbuka");
    click(active,"Buku terbuka. Aktif: "+a.title,0,12,()->{
     ArrayList<Long> ids=new ArrayList<>(tabs.keySet());Collections.reverse(ids);
     String[] names=new String[ids.size()];
     for(int j=0;j<ids.size();j++)names[j]=tabs.get(ids.get(j))+(ids.get(j)==a.book?"  ·  Aktif":"");
     menu("Buku terbuka",names,j->{long key=ids.get(j);if(key!=a.book)navigate(key,false);});
    });
   }
  }
 }
 float barX=.5f,barY=-1;
 View toolHost;
 void floatingTools(FrameLayout canvas){
  LinearLayout strip=box(false);toolHost=strip;
  strip.setBackground(shape(card,18));strip.setElevation(d(4));strip.setClickable(true);
  canvas.addView(strip,-2,d(56));
  TextView handle=add(strip,text("⋮⋮",18,sub,true),44,52,0);handle.setGravity(17);
  handle.setContentDescription("Geser bilah alat atau ketuk untuk memindahkannya");
  Runnable position=()->{
   int w=Math.max(0,canvas.getWidth()-strip.getWidth()),h=Math.max(0,canvas.getHeight()-strip.getHeight());
   strip.setTranslationX(w*barX);strip.setTranslationY(h*(barY<0?(a.prefs.getBoolean("bottom55",false)?1:0):barY));
  };
  strip.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->position.run());
  canvas.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->position.run());
  handle.setOnClickListener(v->{barY=strip.getY()>canvas.getHeight()/2f?0:1;barX=.5f;position.run();});
  handle.setOnTouchListener(new View.OnTouchListener(){
   float x,y,left,top;boolean dragged;
   public boolean onTouch(View v,MotionEvent e){
    int action=e.getActionMasked();
    if(action==MotionEvent.ACTION_DOWN){
     x=e.getRawX();y=e.getRawY();left=strip.getX();top=strip.getY();dragged=false;return true;
    }
    float dx=e.getRawX()-x,dy=e.getRawY()-y;
    if(action==MotionEvent.ACTION_MOVE){
     if(!dragged&&Math.hypot(dx,dy)<ViewConfiguration.get(a).getScaledTouchSlop())return true;
     dragged=true;
     barX=Math.max(0,Math.min(1,(left+dx)/Math.max(1,canvas.getWidth()-strip.getWidth())));
     barY=Math.max(0,Math.min(1,(top+dy)/Math.max(1,canvas.getHeight()-strip.getHeight())));
     position.run();
    }else if(action==MotionEvent.ACTION_UP&&!dragged)v.performClick();
    return true;
   }
  });
  HorizontalScrollView track=add(strip,new HorizontalScrollView(a),-2,54,0);
  track.setHorizontalScrollBarEnabled(false);toolbar=box(false);track.addView(toolbar,-2,d(52));pad(toolbar,4,0);
 }
 void editor(){
  style();drawerOpen=false;drawer=null;shade=null;syncLabel=null;generation++;queue.getQueue().clear();body=null;shelf=null;search=null;a.root.removeAllViews();
  Sheet sheet=a.sheet;if(sheet.getParent()!=null)((ViewGroup)sheet.getParent()).removeView(sheet);
  top=add(a.root,box(false),-1,52,0);
  button(top,"back","Kembali ke koleksi",a::home);
  documentTabs();if(!wide)button(top,"bars","Panel alat",()->{showPhoneTools=!showPhoneTools;if(!showPhoneTools)phonePages=false;editor();});if(wide)button(top,"plus","Buka tab lain",a::home);
  button(top,"undo","Urungkan",()->sheet.history(true));if(a.getResources().getConfiguration().screenWidthDp>=389)button(top,"redo","Ulangi",()->sheet.history(false));
  button(top,"more","Opsi buku",()->menu("Opsi buku",new String[]{"Sisipkan gambar atau tempel","Ekspor PDF","Pena & sentuhan","Atur ulang zoom","Pena sensitif tekanan","Kelola halaman & kertas","Rapikan tulisan",wide?"Tata letak":"Posisi toolbar","Ulangi perubahan"},i->{
   if(i==0)a.paste();if(i==1)a.export();if(i==2)palmMenu();
   if(i==3)magnify(0);if(i==4){a.pen(4);tools();}if(i==5)organize();if(i==6)selectMode(sheet,null);if(i==8)sheet.history(false);if(i==7){if(wide)layoutMenu();else if(shortScreen)a.msg("Toolbar di samping saat layar pendek");else{a.prefs.edit().putBoolean("bottom55",!a.prefs.getBoolean("bottom55",false)).apply();editor();}}
  }));
  widths.clear();zoomLabel=null;pageList=null;
  LinearLayout workspace=add(a.root,box(false),-1,0,1);
  if((wide||showPhoneTools)&&!focus)editorRail(workspace);
  if(!focus&&panelOpen()){
   pageList=add(workspace,new ListView(a),116,-1,0);pageList.setDivider(null);pageList.setBackgroundColor(paper);
   pageList.setAdapter(new BaseAdapter(){
    public int getCount(){return a.ids.size();}
    public Object getItem(int i){return a.ids.get(i);}
    public long getItemId(int i){return a.ids.get(i);}
    public View getView(int i,View old,ViewGroup parent){
     LinearLayout item=box(true);pad(item,14,8);item.setBackground(shape(i==a.pos?tint:paper,14));
     ImageView pic=add(item,new ImageView(a),-1,116,0);pic.setBackground(shape(Color.WHITE,5));
     pic.setScaleType(ImageView.ScaleType.FIT_CENTER);preview(pic,new Book(a.ids.get(i),-generation));
     TextView number=add(item,text(""+(i+1),13,i==a.pos?blue:sub,true),-1,24,0);number.setGravity(17);
     item.setContentDescription("Halaman "+(i+1));return item;
    }
   });pageList.setOnItemClickListener((v,child,i,id)->a.go(i));
  }
  LinearLayout stage=add(workspace,box(!shortScreen),0,-1,1);stage.setBackgroundColor(dark()?0xff07100d:0xffdfe5ee);
  if(wide){FrameLayout canvas=add(stage,new FrameLayout(a),-1,0,1);canvas.addView(sheet,-1,-1);floatingTools(canvas);}
  else if(shortScreen){ScrollView rail=add(stage,new ScrollView(a),54,-1,0);toolHost=rail;rail.setFillViewport(true);toolbar=box(true);rail.addView(toolbar,-1,-2);}
  else {
   LinearLayout dock=add(stage,box(false),-1,60,0);toolHost=dock;dock.setGravity(17);
   HorizontalScrollView track=add(dock,new HorizontalScrollView(a),-2,54,0);track.setHorizontalScrollBarEnabled(false);toolbar=box(false);track.addView(toolbar,-2,d(52));pad(toolbar,6,0);
  }
  if(pageList!=null){
   workspace.removeView(pageList);
   int panelWidth=wide?a.prefs.getInt("railWidth55",128):96;
   LinearLayout panel=add(workspace,box(true),panelWidth,-1,0);
   LinearLayout ph=add(panel,box(false),-1,48,0);
   if(panelWidth>100)add(ph,text("Halaman",13,ink,true),0,-2,1);
   button(ph,"close","Tutup panel halaman",()->setPagePanel(false));
   add(panel,pageList,-1,0,1);
   TextView append=add(panel,text("+ Halaman",14,blue,true),-1,48,0);append.setGravity(17);
   click(append,"Tambah halaman",tint,10,a::newPage);
  }
  toolbar.setBackground(shape(card,shortScreen?0:18));toolbar.setElevation(d(3));tools();
  sheet.setBackgroundColor(dark()?0xff07100d:0xffdfe5ee);if(!wide)add(stage,sheet,shortScreen?0:-1,shortScreen?-1:0,1);
  if(!wide&&!shortScreen&&a.prefs.getBoolean("bottom55",false)){View dock=toolHost;stage.removeView(dock);add(stage,dock,-1,58,0);}
  footer=add(a.root,box(false),-1,52,0);footer.setGravity(17);footer.setBackgroundColor(card);
  button(footer,"back","Halaman sebelumnya",()->a.go(a.pos-1));
  a.counter=add(footer,text((a.pos+1)+" / "+a.ids.size(),14,ink,true),wide?132:64,48,0);a.counter.setGravity(17);
  click(a.counter,"Pilih halaman",0,12,()->{
   String[] arr=new String[a.ids.size()];for(int i=0;i<arr.length;i++)arr[i]="Halaman "+(i+1);
   menu("Pilih halaman",arr,a::go);
  });
  a.counter.setOnLongClickListener(v->{organize();return true;});
  button(footer,"next","Halaman berikutnya",()->{if(a.pos+1<a.ids.size())a.go(a.pos+1);else a.newPage();});
  gap(footer,8);TextView more=add(footer,text(wide?"Tambah halaman":a.getResources().getConfiguration().screenWidthDp<340?"":"Halaman",14,blue,true),-2,48,0);pad(more,6,0);more.setMinWidth(d(48));more.setMaxWidth(d(wide?220:106));more.setCompoundDrawablesRelativeWithIntrinsicBounds(icon("plus",blue),null,null,null);click(more,"Tambah halaman",tint,16,a::newPage);
  if(wide){
   add(footer,new Space(a),0,1,1);
   TextView minus=add(footer,text("−",24,ink,false),48,48,0);minus.setGravity(17);click(minus,"Perkecil",0,16,()->magnify(1/1.15f));
   zoomLabel=add(footer,text("",14,ink,true),62,48,0);zoomLabel.setGravity(17);showZoom(sheet.zoom);
   click(zoomLabel,"Atur ulang zoom",0,12,()->magnify(0));
   button(footer,"plus","Perbesar",()->magnify(1.15f));
  }
  ImageView expand=button(footer,focus?"shrink":"expand","Mode fokus",()->{focus=!focus;editor();});
  pageChanged();
  if(focus){top.setVisibility(View.GONE);toolHost.setVisibility(View.GONE);}
 }
 void tools(){
  Sheet sheet=a.sheet;updateWidths();toolbar.removeAllViews();toolbar.setGravity(17);
  String[] keys={"pen","marker","erase","lasso"},labels={"Pena","Stabilo","Penghapus","Lasso"};

  for(int i=0;i<4;i++){
   int n=i;boolean active=sheet.tool==i||i==0&&sheet.tool==4;
   ImageView item=button(toolbar,keys[i],labels[i],()->{
    if(n==3&&sheet.tool==3&&!sheet.selected.isEmpty()){sheet.choose();return;}
    if(active&&n!=3){palette();return;}a.pen(n);tools();
   });item.setSelected(active);if(active){item.setColorFilter(blue);item.setBackground(shape(tint,16));}
  }
  {
   FrameLayout color=add(toolbar,new FrameLayout(a),48,48,0);click(color,"Palet dan Rapikan tulisan",0,20,()->{if(sheet.tool==2){a.pen(0);tools();}palette();});
   View dot=new View(a);GradientDrawable circle=shape(sheet.tool==1?sheet.highlight:sheet.color,20);circle.setStroke(d(2),sub);dot.setBackground(circle);color.addView(dot,new FrameLayout.LayoutParams(d(25),d(25),17));
  }
  if(!shortScreen){button(toolbar,"image","Sisipkan",a::paste);}
  if(!shortScreen){
   TextView toggle=add(toolbar,text("Rapikan · "+modes[sheet.mode],14,sheet.mode>0?blue:ink,true),-2,44,0);pad(toggle,10,0);click(toggle,"Rapikan tulisan",sheet.mode>0?tint:0,10,()->selectMode(sheet,null));
  }
  if(!shortScreen){gap(toolbar,8);for(int col:paletteColors()){
    FrameLayout cell=add(toolbar,new FrameLayout(a),48,48,0);click(cell,"Pilih tinta "+Integer.toHexString(col),0,20,()->setColor(col));
    View dot=new View(a);GradientDrawable quick=shape(col,20);quick.setStroke(d(1),sub);dot.setBackground(quick);cell.addView(dot,new FrameLayout.LayoutParams(d(23),d(23),17));
   }}
 }
 static final String[] INKS="000000 202124 41434B 61636C 81838C A1A4AD BDC1C8 D8DBE0 F4F1DE FFFFFF FAD6DA FAE3D6 FAF0D6 EFFAD6 D6FAE5 D6FAF8 D6EFFA D6E2FA E5D6FA FAD6EF F4A9B0 F4C4A9 F4DFA9 DEF4A9 A9F4C8 A9F4F1 A9DCF4 A9C2F4 C8A9F4 F4A9DE EE7783 EEA377 EECC77 CAEE77 77EEA9 77EEE8 77C8EE 779FEE A977EE EE77CA E94959 E98449 E9BB49 B9E949 49E98C 49E9E1 49B6E9 497EE9 8C49E9 E949B9 DE1B2F DE631B DEA71B A4DE1B 1BDE6D 1BDED5 1BA1DE 1B5CDE 6D1BDE DE1BA4 B51626 B55016 B58816 85B516 16B558 16B5AD 1683B5 164BB5 5816B5 B51685 8D111E 8D3F11 8D6A11 688D11 118D45 118D87 11668D 113A8D 45118D 8D1168 640C15 642C0C 644B0C 4A640C 0C6431 0C645F 0C4864 0C2A64 310C64 640C4A".split(" ");
 int[] paletteColors(){return new int[]{0xff000000,0xff19294f,0xff187e52,0xffbd3846,0xffeab92d,0xffffffff};}
 void setColor(int col){
  if(a.sheet==null)return;Sheet s=a.sheet;
  if(s.tool==1){s.highlight=col;a.prefs.edit().putInt("marker54",col).apply();}
  else{s.color=col;a.prefs.edit().putInt("ink54",col).apply();if(s.tool!=4)a.pen(0);}
  tools();
 }
 void smoothSwitch(LinearLayout host,Sheet s){
  TextView toggle=add(host,text("Rapikan · "+modes[s.mode],15,blue,true),-1,48,0);pad(toggle,12,0);click(toggle,"Mode perapian",tint,10,()->selectMode(s,toggle));
 }
 void palette(){
  Sheet sheet=a.sheet;LinearLayout form=box(true);pad(form,16,10);form.setBackgroundColor(card);
  ScrollView scroll=new ScrollView(a);scroll.addView(form,-1,-2);
  int initial=sheet.tool==1?sheet.highlight:sheet.color;
  int[] choice={initial};boolean[] syncing={false};
  boolean erasing=sheet.tool==2;
  EditText hex=new EditText(a);SeekBar[] rgb=new SeekBar[3];
  if(!erasing){
   LinearLayout top=add(form,box(false),-1,55,0);
   View sample=add(top,new View(a),62,38,0);gap(top,12);
   add(top,text("HEX",13,sub,true),44,-1,0);add(top,hex,0,50,1);
   hex.setTextColor(ink);hex.setSingleLine();hex.setTextSize(16);hex.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);hex.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
   smoothSwitch(form,sheet);
   View[] dots=new View[INKS.length];LinearLayout row=null;
   int cols=a.getResources().getConfiguration().screenWidthDp>=570?10:6;
   for(int i=0;i<INKS.length;i++){
    if(i%cols==0)row=add(form,box(false),-1,42,0);
    String c="#"+INKS[i];FrameLayout cell=add(row,new FrameLayout(a),0,42,1);
    dots[i]=new View(a);cell.addView(dots[i],new FrameLayout.LayoutParams(d(30),d(30),17));
    click(cell,"Pilih warna "+c,0,10,()->hex.setText(c));
   }
   TextView[] values=new TextView[3];
   for(int i=0;i<3;i++){
    LinearLayout line=add(form,box(false),-1,46,0);add(line,text(new String[]{"Merah","Hijau","Biru"}[i],13,sub,false),56,-1,0);
    SeekBar bar=rgb[i]=add(line,new SeekBar(a),0,46,1);bar.setMax(255);
    values[i]=add(line,text("",14,ink,false),36,-1,0);
    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
     public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}
     public void onProgressChanged(SeekBar b,int n,boolean user){if(user&&!syncing[0])hex.setText(String.format(Locale.ROOT,"#%02X%02X%02X",rgb[0].getProgress(),rgb[1].getProgress(),rgb[2].getProgress()));}
    });
   }
   hex.addTextChangedListener(new TextWatcher(){
    public void beforeTextChanged(CharSequence s,int i,int j,int k){}public void onTextChanged(CharSequence s,int i,int j,int k){}
    public void afterTextChanged(Editable e){
     String v=e.toString();if(!v.matches("#?[a-fA-F0-9]{6}")){hex.setTextColor(0xffed775c);return;}
     syncing[0]=true;hex.setTextColor(ink);int col=choice[0]=Color.parseColor(v.startsWith("#")?v:"#"+v);
     GradientDrawable sw=shape(col,8);sw.setStroke(d(1),sub);sample.setBackground(sw);
     for(int j=0;j<dots.length;j++){
      int val=Color.parseColor("#"+INKS[j]);GradientDrawable dot=shape(val,8);dot.setStroke(d(val==col?3:1),val==col?blue:sub);dots[j].setBackground(dot);
     }
     for(int j=0;j<3;j++){int n=(col>>(16-j*8))&255;values[j].setText(""+n);rgb[j].setProgress(n);}
     syncing[0]=false;
    }
   });
   hex.setText(String.format(Locale.ROOT,"#%06X",initial&0xffffff));
  }
  TextView title=add(form,text("Ketebalan · "+(int)sheet.width,16,ink,true),-1,42,0);
  SeekBar seek=add(form,new SeekBar(a),-1,48,0);seek.setMax(15);seek.setProgress((int)sheet.width-1);
  seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int i,boolean user){sheet.width=i+1;updateWidths();title.setText("Ketebalan · "+(i+1));}});
  if(sheet.tool==2){CheckBox whole=add(form,new CheckBox(a),-1,48,0);whole.setText("Hapus seluruh goresan");whole.setChecked(sheet.fullErase);whole.setOnCheckedChangeListener((v,on)->sheet.fullErase=on);}
  if(sheet.tool==0||sheet.tool==4){CheckBox pressure=add(form,new CheckBox(a),-1,48,0);pressure.setText("Ikuti tekanan stylus");pressure.setChecked(sheet.tool==4);pressure.setOnCheckedChangeListener((v,on)->{sheet.tool=on?4:0;tools();});}
  AlertDialog dlg=a.panel().setTitle(erasing?"Penghapus":sheet.tool==1?"Stabilo":"Palet tinta").setView(scroll).setPositiveButton("Selesai",null).create();
  dlg.show();dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   if(!erasing&&!hex.getText().toString().matches("#?[a-fA-F0-9]{6}")){hex.setError("Contoh #000000");scroll.smoothScrollTo(0,0);return;}
   if(!erasing&&a.open&&a.sheet==sheet)setColor(choice[0]);dlg.dismiss();
  });
 }
 void clear(){widths.clear();if(sideAnimation!=null)sideAnimation.cancel();sideAnimation=null;toolHost=null;drawerOpen=false;drawer=null;shade=null;syncLabel=null;zoomLabel=null;generation++;queue.getQueue().clear();cache.evictAll();a.timer.removeCallbacks(refresh);}
}
