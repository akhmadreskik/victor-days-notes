package id.victordays.paper;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.text.*;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
class Account {
 final Main a;
 Uri callback;
 Account(Main host){a=host;}
 static final String PENDING="recovery401";
 static final int GREEN=0xff69dfaf, LIGHT=0xffd2e4db;
 class Form {
  LinearLayout box=new LinearLayout(a);
  ScrollView scroll=new ScrollView(a);
  TextView status;
  AlertDialog dialog;
  Form(String info){
   box.setOrientation(LinearLayout.VERTICAL);box.setPadding(a.dp(14),0,a.dp(14),a.dp(8));scroll.addView(box);
   a.label(box,info,14,LIGHT);
  }
  EditText field(String text,boolean secret){
   EditText t=a.field(box,text,secret);t.setSaveEnabled(false);t.setMinHeight(a.dp(50));t.setTextColor(0xfff7f5eb);t.setHintTextColor(0xffaec5bc);
   if(!secret)t.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
   return t;
  }
  void reveal(EditText... fields){
   CheckBox check=new CheckBox(a);check.setText("Tampilkan kata sandi");check.setTextColor(LIGHT);check.setMinHeight(a.dp(48));box.addView(check);
   check.setOnCheckedChangeListener((b,on)->{for(EditText t:fields){int p=t.getSelectionStart();t.setTransformationMethod(on?null:PasswordTransformationMethod.getInstance());t.setSelection(Math.max(0,p));}});
  }
  void show(String title,String submit,Runnable run){
   status=a.label(box,"",14,0xffffc890);status.setVisibility(View.GONE);
   dialog=a.panel().setTitle(title).setView(scroll).setNegativeButton("Batal",null).setPositiveButton(submit,null).create();
   dialog.show();dialog.getButton(-1).setOnClickListener(v->run.run());
  }
  void info(String s){status.setText(s);status.setVisibility(View.VISIBLE);scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));}
  void task(Job job,Runnable done){
   dialog.getButton(-1).setEnabled(false);dialog.getButton(-2).setEnabled(false);dialog.setCancelable(false);info("Menghubungi Victor Note…");
   new Thread(()->{
    String error=null;try{job.run();}catch(Exception e){error=Cloud.explain(e);}
    String msg=error;a.runOnUiThread(()->{
     if(!a.open||a.isDestroyed()||!dialog.isShowing())return;
     if(msg==null){dialog.dismiss();done.run();return;}
     dialog.getButton(-1).setEnabled(true);dialog.getButton(-2).setEnabled(true);dialog.setCancelable(true);info(msg);
    });
   }).start();
  }
 }
 interface Job{void run() throws Exception;}
 boolean mail(EditText t){
  if(Patterns.EMAIL_ADDRESS.matcher(t.getText().toString().trim()).matches())return true;
  t.setError("Masukkan alamat email lengkap");t.requestFocus();return false;
 }
 void login(String address){
  Form f=new Form("Semua buku akan disinkronkan. Untuk pertama kali, buat frasa terpisah. Di perangkat lain gunakan frasa yang sama.");
  EditText email=f.field("Email akun Victor Note",false),pass=f.field("Kata sandi akun",true);email.setText(address);f.reveal(pass);
  TextView link=a.action(f.box,"Lupa kata sandi?",()->{f.dialog.dismiss();recover(email.getText().toString().trim());});link.setTextColor(GREEN);
  EditText phrase=f.field("Frasa enkripsi",true);TextView meter=a.label(f.box,"Minimal 16 karakter",13,GREEN);
  phrase.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence s,int i,int n,int m){}
   public void onTextChanged(CharSequence s,int i,int n,int m){meter.setText(AuthPolicy.strength(s.toString()));}
   public void afterTextChanged(Editable e){}
  });
  a.label(f.box,"Simpan frasa secara aman. Reset sandi tidak dapat memulihkan frasa yang hilang.",13,LIGHT);
  f.show("Akun Victor Note","Hubungkan",()->{
   String e=email.getText().toString().trim(),p=pass.getText().toString(),k=phrase.getText().toString();
   if(!mail(email))return;
   if(p.isEmpty()){pass.setError("Isi kata sandi akun");pass.requestFocus();return;}
   if(k.length()<16||k.trim().isEmpty()){phrase.setError("Gunakan minimal 16 karakter");phrase.requestFocus();return;}
   if(k.equals(p)){phrase.setError("Gunakan frasa berbeda dari sandi");phrase.requestFocus();return;}
   if(!a.open||a.busy||!a.library){f.info("Buka galeri dan tunggu sinkronisasi selesai.");return;}
   f.dialog.dismiss();a.runCloud(c->c.login(Cloud.PROJECT,Cloud.PUBLIC,e,p,k));
  });
 }
 void recover(String address){
  Form f=new Form("Buka tautan terbaru di perangkat ini dan pilih Victor Days. PIN aplikasi dan frasa enkripsi tetap sama.");
  EditText email=f.field("Email akun Victor Note",false);email.setText(address);
  f.show("Pulihkan kata sandi","Kirim tautan",()->{
   if(!mail(email))return;String e=email.getText().toString().trim();
   f.task(()->{
    String verifier=AuthPolicy.verifier();
    String payload=new JSONObject().put("email",e).put("code_challenge",AuthPolicy.challenge(verifier)).put("code_challenge_method","s256").toString();
    String saved=Base64.getEncoder().encodeToString(Vault.seal(Device.key(),PENDING,Cloud.bytes(new JSONObject().put("time",System.currentTimeMillis()).put("email",e).put("v",verifier).toString())));
    new Cloud(a).request("POST","/auth/v1/recover?redirect_to="+Uri.encode(AuthPolicy.CALLBACK),payload,null,null);
    if(!a.prefs.edit().putString(PENDING,saved).commit())throw new Cloud.Failure("Penyimpanan penuh. Kosongkan ruang dan ulangi pemulihan.");
   },()->a.panel().setTitle("Periksa email").setMessage("Jika akun terdaftar, buka tautan terbaru di perangkat ini. Periksa juga folder spam. Jangan bagikan tautannya.").setPositiveButton("Mengerti",null).show());
  });
 }
 void receive(Intent i){
  if(i==null||!Intent.ACTION_VIEW.equals(i.getAction()))return;
  Uri data=i.getData();i.setData(null);
  if(data==null||!data.isHierarchical()||!AuthPolicy.CALLBACK.equals(data.buildUpon().clearQuery().fragment(null).build().toString()))return;
  callback=data;if(a.open)resume();
 }
 boolean resume(){
  if(callback==null)return false;Uri data=callback;callback=null;
  String code=data.getQueryParameter("code");
  if(!AuthPolicy.validCode(code)||!a.prefs.contains(PENDING)){
   retry("Tautan tidak berlaku. Mulai dari Lupa kata sandi di aplikasi ini dan buka email terbaru di perangkat yang sama.");return true;
  }
  change(code);return true;
 }
 void retry(String text){a.panel().setTitle("Pemulihan akun").setMessage(text).setPositiveButton("Minta tautan",(d,i)->recover("")).setNegativeButton("Tutup",null).show();}
 void change(String code){
  Form f=new Form("Pilih sandi baru untuk akun Victor Note. Frasa enkripsi dan PIN tidak berubah.");
  EditText first=f.field("Sandi baru · minimal 12 karakter",true),second=f.field("Ulangi sandi baru",true);f.reveal(first,second);
  Cloud client=new Cloud(a);String[] address={""};
  f.show("Ganti kata sandi","Simpan",()->{
   String password=first.getText().toString();
   if(password.trim().length()<12){first.setError("Gunakan minimal 12 karakter");first.requestFocus();return;}
   if(!password.equals(second.getText().toString())){second.setError("Kedua sandi harus sama");second.requestFocus();return;}
   f.task(()->{
    if(client.token==null){
     byte[] raw=Base64.getDecoder().decode(a.prefs.getString(PENDING,""));
     JSONObject pending=new JSONObject(new String(Vault.open(Device.key(),PENDING,raw),StandardCharsets.UTF_8));
     long age=System.currentTimeMillis()-pending.getLong("time");
     if(age<0||age>3600000)throw new Cloud.Failure("Permintaan kedaluwarsa. Minta tautan baru.");
     address[0]=pending.getString("email");
     client.session("pkce",new JSONObject().put("auth_code",code).put("code_verifier",pending.getString("v")));
    }
    client.request("PUT","/auth/v1/user",new JSONObject().put("password",password).toString(),null,null);
    a.prefs.edit().remove(PENDING).apply();
    try{client.request("POST","/auth/v1/logout?scope=local","{}",null,null);}catch(Exception ignored){}
    client.token=null;client.refresh=null;
   },()->a.panel().setTitle("Kata sandi diperbarui").setMessage("Masuk kembali dengan sandi baru. Gunakan frasa asli jika pernah menyinkronkan buku.").setPositiveButton("Masuk",(d,i)->login(address[0])).show());
  });
 }
}
