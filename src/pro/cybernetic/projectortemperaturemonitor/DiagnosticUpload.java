package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import java.net.*;
import java.io.*;
import java.security.MessageDigest;
import javax.net.ssl.HttpsURLConnection;
final class DiagnosticUpload {
 static final String DEFAULT_ENDPOINT="https://cybernetic.pro/ptm-diagnostics/v1/report";
 static String endpoint(Context c){return DEFAULT_ENDPOINT;}
 static SharedPreferences settings(Context c){return c.getSharedPreferences("ptm_upload",Context.MODE_PRIVATE);}
 static boolean valid(String endpoint){
  try{URI u=new URI(endpoint);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null&&u.getRawQuery()==null&&u.getRawFragment()==null&&endpoint.length()<=300;}catch(Exception e){return false;}
 }
 static boolean needsConsent(Context c){
  SharedPreferences p=settings(c);
  return !p.getBoolean("consent_decided_v2",false)||(p.getBoolean("consent",false)&&!Prefs.missingLanguage().isEmpty()&&!p.getBoolean("language_consent_decided_v1",false));
 }
 static void requestLocaleReport(Context c){
  SharedPreferences p=settings(c);String lang=Prefs.missingLanguage();
  if(!p.getBoolean("consent",false)||!p.getBoolean("language_consent_decided_v1",false)||lang.isEmpty()||p.getBoolean("language_sent_"+lang,false))return;
  new Thread(()->sendIfChanged(c.getApplicationContext()),"ptm-locale-report").start();
 }
 static void configure(Context c,boolean consent,String endpoint){
  if(consent&&!valid(endpoint))throw new IllegalArgumentException("HTTPS endpoint required");
  settings(c).edit().putBoolean("consent",consent).putBoolean("consent_decided_v2",true).putBoolean("language_consent_decided_v1",true).remove("endpoint").apply();
 }
 static synchronized void sendIfChanged(Context c){
  SharedPreferences p=settings(c);
  if(!p.getBoolean("consent_decided_v2",false)||!p.getBoolean("consent",false))return;
  String endpoint=endpoint(c);
  if(!valid(endpoint))return;
  HttpsURLConnection conn=null;
  try{
   String report=Diagnostics.report(c);
   org.json.JSONObject payload=new org.json.JSONObject(report);
   String lang=Prefs.missingLanguage();
   boolean missing=!lang.isEmpty()&&p.getBoolean("language_consent_decided_v1",false)&&!p.getBoolean("language_sent_"+lang,false);
   org.json.JSONObject errors=payload.getJSONObject("errors");
   FaultFingerprint fingerprint=new FaultFingerprint();
   java.util.Iterator<String> it=errors.keys();
   while(it.hasNext()){String k=it.next();org.json.JSONObject e=errors.getJSONObject(k);fingerprint.add(k,e.getInt("count"),e.getString("type"));}
   String faultKey=fingerprint.canonical();
   if(faultKey.isEmpty()&&!missing)return;
   if(missing)payload.put("missing_language",lang);
   byte[] body=payload.toString().getBytes("UTF-8");
   if(body.length>8192||body.length<=2)return;
   byte[] digest=MessageDigest.getInstance("SHA-256").digest(faultKey.getBytes("UTF-8"));
   StringBuilder h=new StringBuilder();for(byte b:digest)h.append(String.format(java.util.Locale.US,"%02x",b&255));
   String hash=h.toString();
   boolean faultChanged=!faultKey.isEmpty()&&!hash.equals(p.getString("last_fault_hash_v2",""));
   if(!faultChanged&&!missing)return;
   long now=System.currentTimeMillis(),last=p.getLong("last_language_attempt",0);
   if(missing&&!faultChanged&&last>0&&now>=last&&now-last<900000)return;
   if(missing)p.edit().putLong("last_language_attempt",now).apply();
   p.edit().putLong("last_attempt",System.currentTimeMillis()).apply();
   if(!p.getBoolean("consent",false)||!endpoint.equals(endpoint(c)))return;
   conn=(HttpsURLConnection)new URL(endpoint).openConnection();
   conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(5000);conn.setReadTimeout(5000);
   conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json; charset=utf-8");conn.setRequestProperty("User-Agent","PTM-Diagnostics/1");conn.setFixedLengthStreamingMode(body.length);
   try(OutputStream out=conn.getOutputStream()){out.write(body);}
   int status=conn.getResponseCode();
   p.edit().putString("last_status","HTTP "+status).apply();
   if(status>=200&&status<300&&p.getBoolean("consent",false)&&endpoint.equals(endpoint(c))){
    SharedPreferences.Editor saved=p.edit().putLong("last_success",System.currentTimeMillis());
    if(faultChanged)saved.putString("last_fault_hash_v2",hash);
    if(missing)saved.putBoolean("language_sent_"+lang,true);
    saved.apply();
   }
  }catch(Exception e){p.edit().putString("last_status",e.getClass().getSimpleName()).apply();}finally{if(conn!=null)conn.disconnect();}
 }
}
