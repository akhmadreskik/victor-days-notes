package id.victordays.paper;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.hardware.biometrics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.security.*;
import java.util.Arrays;
import javax.crypto.*;
import javax.crypto.spec.*;

final class Gate {
 final Main a;final Studio u;String first="",digits="";TextView hint,dots;int seq;boolean working;CancellationSignal signal;
 Gate(Main a){this.a=a;u=a.ui;}
 boolean changing,approved;
 boolean setup(){return changing||!a.prefs.contains("pin4");}
 boolean supported(){return a.getSystemService(BiometricManager.class).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)==0;}
 void reset(){seq++;working=false;digits=first="";if(signal!=null)signal.cancel();}
 void show(){
  reset();u.style();a.root.removeAllViews();ScrollView sc=u.add(a.root,new ScrollView(a),-1,0,1);sc.setFillViewport(true);
  LinearLayout shell=u.box(!u.shortScreen);shell.setGravity(17);sc.addView(shell,-1,-2);
  LinearLayout logo=u.box(true);logo.setGravity(17);
  u.add(shell,logo,u.shortScreen?0:-1,-2,u.shortScreen?1:0);
  int dim=u.shortScreen?104:u.wide?208:154;
  ImageView icon=u.add(logo,new ImageView(a),dim,dim,0);icon.setImageResource(a.getResources().getIdentifier("logo","drawable",a.getPackageName()));icon.setScaleX(1.38f);icon.setScaleY(1.38f);
  TextView word=u.add(logo,u.text("Victor Days",u.shortScreen?24:35,a.fg,true),-2,-2,0);word.setTypeface(Typeface.SERIF,1);
  hint=u.add(logo,u.text(setup()?"Buat PIN 6 angka":"Masukkan PIN",16,u.sub,false),-2,40,0);
  dots=u.add(logo,u.text("",22,a.fg,false),-2,50,0);redraw();
  int dw=a.getResources().getConfiguration().screenWidthDp;
  int size=Math.max(48,Math.min(u.shortScreen?62:74,(a.getResources().getConfiguration().screenHeightDp-320)/4));
  LinearLayout keyboard=u.add(shell,u.box(true),Math.min(358,u.shortScreen?dw/2:dw-14),-2,0);keyboard.setGravity(17);
  for(int r=0;r<4;r++){
   LinearLayout line=u.add(keyboard,u.box(false),-1,size+8,0);
   for(int j=0;j<3;j++){
    int n=r*3+j+1;FrameLayout holder=u.add(line,new FrameLayout(a),0,-1,1);
    if(n==10&&(setup()||!supported()||!a.prefs.getBoolean("bio4",false)))continue;
    View v;
    if(n==10||n==12)v=u.img(n==10?"finger":"del",a.fg);
    else{TextView t=u.text(String.valueOf(n==11?0:n),28,a.fg,false);t.setGravity(17);v=t;}
    holder.addView(v,new FrameLayout.LayoutParams(a.dp(size),a.dp(size),17));
    v.setBackgroundResource(android.R.drawable.list_selector_background);v.setContentDescription(n==10?"Biometrik":n==12?"Hapus angka":String.valueOf(n==11?0:n));v.setOnClickListener(x->press(n));
    android.graphics.drawable.GradientDrawable g=u.shape(u.card,60);g.setStroke(a.dp(1),u.line);
    v.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x554cd59a),g,null));
   }
  }
 }
 void redraw(){StringBuilder b=new StringBuilder();for(int i=0;i<6;i++)b.append(i<digits.length()?"●  ":"○  ");dots.setText(b);}
 void press(int n){
  if(working||a.open||a.isStoppedNow||a.prompting)return;
  if(n==10){bio(false);return;}
  if(setup()&&!approved&&a.prefs.getBoolean("lock",false)&&!a.prefs.contains("pin4")){
   if(a.getSystemService(android.app.KeyguardManager.class).isDeviceSecure()){
    a.prompting=true;int attempt=seq;signal=new CancellationSignal();
    new BiometricPrompt.Builder(a).setTitle("Verifikasi sebelum membuat PIN").setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL).build().authenticate(signal,a.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
     public void onAuthenticationError(int c,CharSequence msg){a.prompting=false;}
     public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){a.prompting=false;if(seq==attempt&&!a.isStoppedNow){approved=true;hint.setText("Buat PIN 6 angka");}}
    });return;
   }else{a.msg("Aktifkan kembali kunci layar perangkat");return;}
  }
  long wait=a.prefs.getLong("wait4",0)-System.currentTimeMillis();if(wait>0){hint.setText("Coba lagi dalam "+(wait/1000+1)+" detik");return;}
  if(n==12){if(!digits.isEmpty())digits=digits.substring(0,digits.length()-1);redraw();return;}
  digits+=n==11?0:n;redraw();if(digits.length()!=6)return;
  String pin=digits;digits="";
  if(setup()){
   if(first.isEmpty()){first=pin;hint.setText("Ulangi PIN");redraw();return;}
   if(!first.equals(pin)){first="";hint.setText("PIN berbeda. Buat ulang");redraw();return;}
  }
  int token=seq;working=true;hint.setText("Memeriksa…");boolean create=setup();
  String saved=a.prefs.getString("pin4","");
  new Thread(()->{
   try{
    byte[] salt=new byte[16];byte[] record=null;
    if(create)new SecureRandom().nextBytes(salt);
    else{record=Vault.open(Device.key(),"pin4",android.util.Base64.decode(saved,0));System.arraycopy(record,0,salt,0,16);}
    PBEKeySpec spec=new PBEKeySpec(pin.toCharArray(),salt,310000,256);
    byte[] hash=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();
    boolean ok=create||MessageDigest.isEqual(hash,Arrays.copyOfRange(record,16,48));
    byte[] data=Arrays.copyOf(salt,48);System.arraycopy(hash,0,data,16,32);
    String encrypted=create?android.util.Base64.encodeToString(Vault.seal(Device.key(),"pin4",data),2):saved;
    a.runOnUiThread(()->{
     if(token!=seq||a.isStoppedNow||a.isDestroyed())return;working=false;
     if(ok){
      SharedPreferences.Editor e=a.prefs.edit().putString("pin4",encrypted).remove("wait4").remove("fails4");
      if(create&&!changing)e.putBoolean("bio4",supported());
      if(e.commit()){changing=false;approved=false;enter();}else hint.setText("PIN gagal disimpan");
     }else{
      int failures=a.prefs.getInt("fails4",0)+1;
      a.prefs.edit().putInt("fails4",failures).putLong("wait4",System.currentTimeMillis()+(failures<5?0:Math.min(300,30*(failures-4))*1000L)).commit();
      hint.setText(failures<5?"PIN salah":"Terlalu banyak percobaan");redraw();
     }
    });
   }catch(Exception ex){a.runOnUiThread(()->{if(token==seq){working=false;hint.setText("Kunci tidak tersedia");redraw();}});}
  }).start();
 }
 void enter(){
  if(a.isStoppedNow||a.isDestroyed())return;
  a.prefs.edit().remove("wait4").remove("fails4").apply();
  reset();a.open=true;
  if(a.sheet!=null)a.ui.editor();else if(a.busy){a.root.removeAllViews();u.home();u.syncing();}else a.home();
  if(a.account.resume())return;
  if(a.pending!=null){android.net.Uri uri=a.pending;a.pending=null;a.process(a.request,uri);}
  else if(a.library&&a.prefs.contains("account")&&!a.busy)a.timer.postDelayed(()->{if(a.open&&a.library&&!a.busy&&a.hasWindowFocus())a.sync();},1200);
 }
 void bio(boolean enable){
  if(!supported()){a.msg("Biometrik kuat belum tersedia. Gunakan PIN.");return;}
  if(a.prompting||setup())return;
  int attempt=seq;signal=new CancellationSignal();a.prompting=true;
  new BiometricPrompt.Builder(a).setTitle("Victor Days").setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
   .setNegativeButton("Batal",a.getMainExecutor(),(d,i)->a.prompting=false).build().authenticate(signal,a.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
    public void onAuthenticationError(int code,CharSequence message){a.prompting=false;if(attempt==seq)a.msg(message.toString());}
    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r){a.prompting=false;if(attempt!=seq||a.isStoppedNow)return;
     if(enable&&a.open){a.prefs.edit().putBoolean("bio4",true).apply();a.msg("Biometrik aktif");}
     else if(!a.open&&a.prefs.getBoolean("bio4",false))enter();}
   });
 }
}
