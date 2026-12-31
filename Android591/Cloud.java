package id.victordays.paper;
import java.io.*;
import java.net.*;
import javax.net.ssl.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import android.util.Base64;
import org.json.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
class Cloud {
 static final String BUCKET="/storage/v1/object/victor/";
 String url,api,uid,token,refresh;
 SecretKey key; Main app;long expires;
 static final String PROJECT="CONFIGURE_ME",PUBLIC="CONFIGURE_ME";
 Cloud(Main a){app=a;url="https://"+PROJECT+".supabase.co";api=PUBLIC;}
 static class Failure extends IOException {Failure(String s){super(s);}}
 static String explain(Exception e){
  if(e instanceof Failure)return e.getMessage();
  if(e instanceof UnknownHostException)return "Alamat server tidak ditemukan. Periksa internet dan DNS.";
  if(e instanceof SocketTimeoutException)return "Server terlalu lama merespons. Periksa koneksi.";
  if(e instanceof SSLException)return "Koneksi aman gagal. Periksa tanggal dan waktu perangkat.";
  if(e instanceof SocketException)return "Koneksi ke server terputus. Periksa jaringan.";
  return "Proses belum selesai. Periksa jaringan dan ruang perangkat. Buku lokal tetap ada.";
 }
 static byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
 static class Unauthorized extends Failure {Unauthorized(){super("Sesi penyimpanan ditolak. Hubungkan kembali akun.");}}
 boolean savedSession;
 void renew()throws Exception{
  session("refresh_token",new JSONObject().put("refresh_token",refresh));persist();
 }
 String request(String method,String path,String body,File upload,File download)throws Exception{
  try{return once(method,path,body,upload,download);}
  catch(Unauthorized ex){
   if(!savedSession||!path.startsWith("/storage/"))throw ex;
   renew();
   return once(method,path,body,upload,download);
  }
 }
 String once(String method,String path,String body,File upload,File download)throws Exception{
  if("CONFIGURE_ME".equals(api)||"CONFIGURE_ME".equals(PROJECT))throw new IOException("Supabase belum dikonfigurasi.");
  HttpsURLConnection c=(HttpsURLConnection)new URL(url+path).openConnection();
  try{
   c.setConnectTimeout(12000);c.setReadTimeout(30000);c.setInstanceFollowRedirects(false);c.setRequestMethod(method);
   c.setRequestProperty("apikey",api);
   if(path.startsWith("/storage/")||path.equals("/auth/v1/user"))c.setRequestProperty("Authorization","Bearer "+token);
   if(upload!=null||body!=null){
    c.setDoOutput(true);c.setRequestProperty("Content-Type",upload!=null?"application/octet-stream":"application/json");
    c.setFixedLengthStreamingMode(upload!=null?upload.length():bytes(body).length);
    try(OutputStream out=c.getOutputStream()){if(upload!=null){try(InputStream in=new FileInputStream(upload)){Sync.copy(in,out,130000000);}}else out.write(bytes(body));}
   }
   int code=c.getResponseCode();if(code<200||code>=300){
    if(code==401&&path.startsWith("/storage/"))throw new Unauthorized();
    String reason="";
    try(InputStream err=c.getErrorStream()){ByteArrayOutputStream buf=new ByteArrayOutputStream();Sync.copy(err,buf,16384);reason=new JSONObject(buf.toString("UTF-8")).optString("error_code");}catch(Exception ignored){}
    throw new Failure(AuthPolicy.error(path,code,reason));
   }
   if(code==204)return "";
   try(InputStream in=c.getInputStream()){
    if(download!=null){try(OutputStream out=new FileOutputStream(download)){Sync.copy(in,out,130000000);}return "";}
    ByteArrayOutputStream buf=new ByteArrayOutputStream();Sync.copy(in,buf,2000000);return buf.toString("UTF-8");
   }
  }finally{c.disconnect();}
 }
 void session(String type,JSONObject body)throws Exception{
  JSONObject r=new JSONObject(request("POST","/auth/v1/token?grant_type="+type,body.toString(),null,null));
  String user=r.getJSONObject("user").getString("id");
  if(!Sync.valid(user)||!app.prefs.getString("owner",url+user).equals(url+user))throw new Failure("Perangkat ini terhubung ke pemilik buku yang berbeda.");
  uid=user;token=r.getString("access_token");refresh=r.getString("refresh_token");expires=System.currentTimeMillis()+r.getLong("expires_in")*1000-60000;
 }
 void login(String project,String pub,String email,String password,String phrase)throws Exception{
  if(!project.matches("[a-z0-9]{20}")||!pub.startsWith("sb_publishable_")||phrase.length()<16)throw new IOException("Konfigurasi");
  url="https://"+project+".supabase.co";api=pub;
  session("password",new JSONObject().put("email",email).put("password",password));
  PBEKeySpec spec=new PBEKeySpec(phrase.toCharArray(),bytes("victor3/"+url+uid),600000,256);
  key=new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),"AES");spec.clearPassword();
  List<String> names=list();File f=tmp();
  try{
   if(names.contains("vault.check")){
    request("GET",BUCKET+uid+"/vault.check",null,null,f);
    if(f.length()!=32)throw new IOException();byte[] check=new byte[32];try(DataInputStream in=new DataInputStream(new FileInputStream(f))){in.readFully(check);}
    try{Sync.check(Arrays.equals(Vault.open(key,uid,check),bytes("VD03")));}
    catch(Exception mismatch){throw new Failure("Login berhasil, tetapi frasa enkripsi tidak cocok atau data verifikasi rusak. Gunakan frasa asli.");}
   }else{
    Sync.check(names.isEmpty());try(OutputStream out=new FileOutputStream(f)){out.write(Vault.seal(key,uid,bytes("VD03")));}
    request("POST",BUCKET+uid+"/vault.check",null,f,null);
   }
   persist();savedSession=true;
  }finally{f.delete();}
 }
 String b64(byte[] b){return Base64.encodeToString(b,Base64.NO_WRAP);}
 void persist()throws Exception{
  JSONObject o=new JSONObject().put("url",url).put("api",api).put("uid",uid).put("key",b64(key.getEncoded())).put("refresh",refresh).put("token",token).put("expires",expires);
  if(!app.prefs.edit().putString("owner",url+uid).putString("account",b64(Vault.seal(Device.key(),"session",bytes(o.toString())))).commit())throw new IOException();
 }
 void restore()throws Exception{
  JSONObject o=new JSONObject(new String(Vault.open(Device.key(),"session",Base64.decode(app.prefs.getString("account",""),0)),StandardCharsets.UTF_8));
  url=o.getString("url");api=o.getString("api");uid=o.getString("uid");refresh=o.getString("refresh");token=o.getString("token");expires=o.getLong("expires");key=new SecretKeySpec(Base64.decode(o.getString("key"),0),"AES");
  if(!url.equals("https://"+PROJECT+".supabase.co")||!Sync.valid(uid)||!(url+uid).equals(app.prefs.getString("owner","")))throw new Failure("Identitas sesi tidak cocok. Masuk kembali.");
  api=PUBLIC;savedSession=true;
  if(System.currentTimeMillis()>=expires)renew();
 }
 List<String> list()throws Exception{
  List<String> names=new ArrayList<>();
  for(int offset=0;offset<20000;offset+=100){
   JSONObject q=new JSONObject().put("prefix",uid+"/").put("offset",offset).put("limit",100).put("sortBy",new JSONObject().put("column","name").put("order","asc"));
   JSONArray arr=new JSONArray(request("POST","/storage/v1/object/list/victor",q.toString(),null,null));
   for(int j=0;j<arr.length();j++)names.add(arr.getJSONObject(j).getString("name"));
   if(arr.length()<100)return names;
  }throw new IOException();
 }
 File tmp()throws IOException{return File.createTempFile("vd3",".cache",app.getCacheDir());}
 void upload(String name,File data)throws Exception{
  File f=tmp();try{
   try(InputStream in=new BufferedInputStream(new FileInputStream(data));OutputStream out=new FileOutputStream(f)){Vault.transfer(key,uid+name,in,out,true);}
   request("POST",BUCKET+uid+"/"+name,null,f,null);
  }finally{f.delete();}
 }
 File download(String name)throws Exception{
  File f=tmp(),data=tmp();try{
   request("GET",BUCKET+uid+"/"+name,null,null,f);
   try(InputStream in=new BufferedInputStream(new FileInputStream(f));OutputStream out=new FileOutputStream(data)){Vault.transfer(key,uid+name,in,out,false);}
   return data;
  }catch(Exception e){data.delete();throw e;}finally{f.delete();}
 }
}
