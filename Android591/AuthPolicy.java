package id.victordays.paper;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
class AuthPolicy {
 static final String CALLBACK="id.victordays.securebeta://auth/recovery";
 static String url64(byte[] b){return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 static String verifier(){byte[] b=new byte[48];new SecureRandom().nextBytes(b);return url64(b);}
 static String challenge(String v)throws Exception{return url64(MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.US_ASCII)));}
 static boolean validCode(String s){return s!=null&&s.matches("[A-Za-z0-9_-]{20,256}");}
 static String strength(String f){
  if(f.trim().length()<16)return "Terlalu pendek · "+f.trim().length()+" / 16";
  if(f.chars().distinct().count()<6)return "Mudah ditebak · variasikan kata";
  return f.length()<24?"Cukup panjang · coba 4 kata acak":"Panjang baik · gunakan kata acak";
 }
 static String error(String path,int status,String code){
  if(status==429)return "Batas permintaan tercapai. Tunggu sebelum mencoba lagi. Periksa kotak masuk dan spam.";
  if(status>=500)return "Layanan Victor Note sedang bermasalah. Coba lagi nanti.";
  if(path.startsWith("/storage/"))return "Akses penyimpanan cloud gagal (HTTP "+status+"). Buku lokal tetap ada.";
  if("email_not_confirmed".equals(code))return "Konfirmasikan email terlebih dahulu.";
  if("invalid_credentials".equals(code))return "Email atau kata sandi tidak cocok. Gunakan Lupa kata sandi jika perlu.";
  if("same_password".equals(code))return "Pilih kata sandi yang berbeda dari sebelumnya.";
  if("weak_password".equals(code))return "Pilih kata sandi yang lebih kuat.";
  if(path.contains("grant_type=pkce")||"otp_expired".equals(code))return "Tautan tidak cocok, kedaluwarsa, atau sudah digunakan. Minta tautan baru di perangkat ini.";
  if(path.contains("refresh_token"))return "Sesi berakhir. Putuskan sesi dari menu Akun lalu masuk kembali.";
  if(path.contains("/recover"))return "Email pemulihan belum terkirim (HTTP "+status+"). Periksa alamat email dan layanan pengiriman.";
  if(path.contains("/user"))return "Sandi belum diperbarui (HTTP "+status+"). Periksa sandi atau ulangi pemulihan.";
  return "Akses akun gagal (HTTP "+status+"). Periksa email dan konfigurasi aplikasi.";
 }
}
