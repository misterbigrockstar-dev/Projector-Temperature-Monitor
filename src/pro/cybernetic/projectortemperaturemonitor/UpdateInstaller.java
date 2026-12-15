package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import java.io.*;
final class UpdateInstaller {
 static final String MIME="application/vnd.android.package-archive";
 static Intent content(Context c){
  return new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://"+c.getPackageName()+".update/apk"),MIME).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
 }
 static Intent prepare(Context c,Updater.Info info)throws Exception{
  Intent standard=content(c);
  if(Build.VERSION.SDK_INT!=23)return standard;
  PackageManager pm=c.getPackageManager();
  String pkg=UpdateWorkflow.JMGO_INSTALLER;
  ApplicationInfo app;
  try{app=pm.getApplicationInfo(pkg,0);}catch(PackageManager.NameNotFoundException e){return standard;}
  if((app.flags&ApplicationInfo.FLAG_SYSTEM)==0)return standard;
  Intent vendorContent=content(c).setPackage(pkg);
  if(vendorContent.resolveActivity(pm)!=null)return vendorContent;
  File dir=c.getExternalFilesDir("updates");
  if(dir==null)return standard;
  File dst=new File(dir,"ptm-update.apk");
  Intent legacy=new Intent(Intent.ACTION_VIEW).setPackage(pkg).setDataAndType(Uri.fromFile(dst),MIME);
  if(!UpdateWorkflow.legacy(Build.VERSION.SDK_INT,pkg,(app.flags&ApplicationInfo.FLAG_SYSTEM)!=0,false,legacy.resolveActivity(pm)!=null))return standard;
  File tmp=File.createTempFile("ptm-", ".apk",dir);
  try{
   try(InputStream in=new FileInputStream(Updater.apkFile(c));FileOutputStream out=new FileOutputStream(tmp)){
    byte[] b=new byte[8192];int n;long size=0;
    while((n=in.read(b))!=-1){size+=n;if(size>32L*1024*1024)throw new IOException("APK too large");out.write(b,0,n);}
    out.getFD().sync();
   }
   Updater.verifyApk(c,info,tmp);
   if(dst.exists()&&!dst.delete())throw new IOException("Cannot replace staged APK");
   if(!tmp.renameTo(dst))throw new IOException("Cannot stage APK");
   Updater.verifyApk(c,info,dst);
   return legacy;
  }finally{if(tmp.exists())tmp.delete();}
 }
 static void clearInstalled(Context c,String version){
  if(version==null||!version.matches("[0-9]+[.][0-9]+[.][0-9]+(?:-[A-Za-z0-9.-]+)?"))return;
  File dir=c.getExternalFilesDir("updates");
  if(dir!=null)new File(dir,"ptm-update.apk").delete();
 }
}
