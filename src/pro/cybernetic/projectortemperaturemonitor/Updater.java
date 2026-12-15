package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
final class Updater {
 static final String BASE="https://raw.githubusercontent.com/misterbigrockstar-dev/Projector-Temperature-Monitor/main/";
 private static volatile int localCode;
 static boolean updateAvailable(Context c){
  int code=localCode;
  if(code<=0)try{localCode=code=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionCode;}catch(PackageManager.NameNotFoundException e){return false;}
  SharedPreferences p=prefs(c);return UpdateWorkflow.remind(code,p.getInt("available_code",0),p.getInt("ignored_code",0));
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("ptm_update",Context.MODE_PRIVATE);}
 static PackageInfo installed(Context c)throws Exception{return c.getPackageManager().getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNATURES);}
 static class Info{
  final int code;final String version,sha,notes,manifest;
  Info(JSONObject j)throws Exception{
   if(j.getInt("schema")!=1)throw new IOException("Unknown schema");
   code=j.getInt("versionCode");version=j.getString("version");sha=j.getString("sha256");
   notes=j.optString("notes_"+Prefs.languageCode(),j.optString("notes_en",""));manifest=j.toString();
   if(code<=0||!version.matches("[0-9]+\\.[0-9]+\\.[0-9]+(?:-[A-Za-z0-9.-]+)?")||version.length()>40||!sha.matches("[a-f0-9]{64}")||notes.length()>4000)throw new IOException("Invalid metadata");
  }
 }
 static HttpsURLConnection connect(String path)throws Exception{
  HttpsURLConnection c=(HttpsURLConnection)new URL(BASE+path).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setUseCaches(false);
  c.setRequestProperty("User-Agent","PTM-Updater/1");
  int status=c.getResponseCode();
  if(status!=200){c.disconnect();throw new IOException("HTTP "+status);}return c;
 }
 static Info fetch(boolean manual)throws Exception{
  HttpsURLConnection c=connect("update.json"+(manual?"?check="+System.currentTimeMillis():""));
  try(InputStream in=c.getInputStream()){
   ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;long started=SystemClock.elapsedRealtime();
   while((n=in.read(b))!=-1){if(out.size()+n>16384||SystemClock.elapsedRealtime()-started>30000L)throw new IOException("Metadata limit");out.write(b,0,n);}
   return new Info(new JSONObject(out.toString("UTF-8")));
  }finally{c.disconnect();}
 }
 static synchronized Info startupCandidate(Context c)throws Exception{
  SharedPreferences p=prefs(c);
  if(!p.getBoolean("auto",true))return null;
  long now=System.currentTimeMillis();Info i;
  if(UpdateWorkflow.launchDue(p.getLong("last_attempt",0),now)){
   i=check(c,true);
  }else{
   if(!UpdateWorkflow.cachedFresh(p.getLong("last_check",0),now))return null;
   String cached=p.getString("available_manifest","");
   if(cached.isEmpty()||cached.length()>16384)return null;
   i=new Info(new JSONObject(cached));
   if(i.code!=p.getInt("available_code",0))return null;
  }
  return i!=null&&mayRemind(c,i.code)?i:null;
 }
 static boolean mayRemind(Context c,int candidate){
  SharedPreferences p=prefs(c);
  return p.getBoolean("auto",true)&&p.getInt("available_code",0)==candidate&&UpdateWorkflow.remind(localCode,candidate,p.getInt("ignored_code",0));
 }
 static void ignoreVersion(Context c,int candidate){
  if(candidate<=0)return;
  prefs(c).edit().putInt("ignored_code",candidate).apply();
  ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(24);
  refreshWidget(c);
 }
 private static void refreshWidget(Context c){
  Context app=c.getApplicationContext();
  new Handler(Looper.getMainLooper()).post(()->{
   try{TemperatureWidget.refresh(app,Prefs.get(app).getBoolean("enabled",false)?MonitorService.reading:"Monitoring stopped. Open PTM.");}
   catch(RuntimeException ignored){}
  });
 }
 static synchronized Info check(Context c,boolean manual)throws Exception{
  SharedPreferences p=prefs(c);long now=System.currentTimeMillis(),last=p.getLong("last_check",0);
  if(!manual&&!UpdateWorkflow.autoDue(p.getBoolean("auto",true),p.contains("available_code"),last,p.getLong("last_attempt",0),now))return null;
  p.edit().putLong("last_attempt",now).apply();
  try{
   int previousAvailable=p.getInt("available_code",0);
   Info i=fetch(manual);localCode=installed(c).versionCode;boolean newer=UpdateIndicator.available(localCode,i.code);
   p.edit().putLong("last_check",now).putString("status",newer?i.version:"OK").putString("available",newer?i.version:"").putInt("available_code",newer?i.code:0).putString("available_manifest",newer?i.manifest:"").apply();
   if(previousAvailable!=(newer?i.code:0))refreshWidget(c);
   if(newer){
    if(UpdateWorkflow.remind(localCode,i.code,p.getInt("ignored_code",0))){
     if(p.getInt("notified",0)!=i.code){notifyUpdate(c,Prefs.tr("PTM: new version ","PTM: новая версия ")+i.version,i.notes,24);p.edit().putInt("notified",i.code).apply();}
    }else ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(24);
    return i;
   }
   ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(24);return null;
  }catch(Exception e){p.edit().putString("status",e.getClass().getSimpleName()).apply();throw e;}
 }
 static void notifyUpdate(Context c,String title,String body,int id){
  try{
   NotificationManager n=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
   if(Build.VERSION.SDK_INT>=26)n.createNotificationChannel(new NotificationChannel("ptm_updates",Prefs.tr("PTM updates","Обновления PTM"),NotificationManager.IMPORTANCE_DEFAULT));
   Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"ptm_updates"):new Notification.Builder(c);
   PendingIntent pi=PendingIntent.getActivity(c,id,new Intent(c,MainActivity.class).putExtra("show_updates",true),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   n.notify(id,b.setSmallIcon(R.drawable.ptm_notification).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(pi).setAutoCancel(true).build());
  }catch(RuntimeException ignored){}
 }
 static File apkFile(Context c){return new File(c.getCacheDir(),"ptm-update.apk");}
 interface Progress{void update(int percent);}
 static void verifyApk(Context c,Info i,File file)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");long size=0;
  try(InputStream in=new FileInputStream(file)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){size+=n;if(size>32L*1024*1024)throw new IOException("APK too large");md.update(b,0,n);}}
  StringBuilder h=new StringBuilder();for(byte b:md.digest())h.append(String.format(Locale.US,"%02x",b&255));
  if(!h.toString().equals(i.sha))throw new SecurityException("SHA-256 mismatch");
  PackageInfo old=installed(c),next=c.getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNATURES);
  if(i.code<=old.versionCode||next==null||!c.getPackageName().equals(next.packageName)||next.versionCode!=i.code||!i.version.equals(next.versionName)||old.signatures==null||next.signatures==null||old.signatures.length==0||!new HashSet<Signature>(Arrays.asList(old.signatures)).equals(new HashSet<Signature>(Arrays.asList(next.signatures))))throw new SecurityException("Package or signing certificate mismatch");
 }
 static synchronized void download(Context c,Info i,Progress progress)throws Exception{
  PackageInfo old=installed(c);if(i.code<=old.versionCode)throw new IOException("Not newer");
  File dst=apkFile(c),tmp=new File(c.getCacheDir(),"ptm-download.apk");
  if(tmp.exists()&&!tmp.delete())throw new IOException("Temporary file unavailable");
  HttpsURLConnection conn=connect("downloads/PTM-"+i.version+".apk");
  try{
   long size=0,total=conn.getContentLength(),deadline=SystemClock.elapsedRealtime()+120000;int last=-2;
   try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
    byte[] b=new byte[8192];int n;
    while((n=in.read(b))!=-1){size+=n;if(size>32L*1024*1024||SystemClock.elapsedRealtime()>deadline)throw new IOException("APK download limit");out.write(b,0,n);int pct=UpdateWorkflow.percent(size,total);if(pct!=last){last=pct;if(progress!=null)progress.update(pct);}}
    out.getFD().sync();
   }
   verifyApk(c,i,tmp);
   if(dst.exists()&&!dst.delete())throw new IOException("Cache unavailable");
   if(!tmp.renameTo(dst))throw new IOException("Cannot save APK");
   prefs(c).edit().putInt("pending_code",i.code).putString("pending_version",i.version).putString("pending_notes",i.notes).putString("status",Prefs.tr("APK verified","APK проверен")).commit();
  }finally{conn.disconnect();if(tmp.exists())tmp.delete();}
 }
 static void observeInstalled(Context c){
  try{
   SharedPreferences p=prefs(c);PackageInfo info=installed(c);
   localCode=info.versionCode;
   int previous=p.getInt("installed_code",0);
   if(previous>0&&info.versionCode>previous){
    String notes=p.getInt("pending_code",0)==info.versionCode?p.getString("pending_notes",""):"";
    String log=p.getString("installed_version","")+" -> "+info.versionName+"\n"+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(new Date())+"\n"+notes;
    p.edit().putString("last_update",log).putString("status","OK").putLong("last_check",0).putLong("last_attempt",0).remove("pending_code").remove("pending_version").remove("pending_notes").commit();
    apkFile(c).delete();UpdateInstaller.clearInstalled(c,info.versionName);notifyUpdate(c,Prefs.tr("PTM: update installed","PTM: обновление установлено"),log,25);
   }
   if(p.contains("available_code")&&!UpdateIndicator.available(info.versionCode,p.getInt("available_code",0))){
    p.edit().putInt("available_code",0).remove("available").remove("available_manifest").apply();
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(24);
   }
   if(p.getInt("ignored_code",0)<=info.versionCode)p.edit().remove("ignored_code").apply();
   p.edit().putInt("installed_code",info.versionCode).putString("installed_version",info.versionName).apply();
  }catch(Exception ignored){}
 }
}
