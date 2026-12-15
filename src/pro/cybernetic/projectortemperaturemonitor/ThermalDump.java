package pro.cybernetic.projectortemperaturemonitor;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.SystemClock;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
final class ThermalDump {
 static final String PERMISSION="android.permission.DUMP";
 private long retryAt=0;
 private SensorSnapshot last;
 SensorSnapshot sample(Context c){
  if(c.checkSelfPermission(PERMISSION)!=PackageManager.PERMISSION_GRANTED){last=null;retryAt=0;return null;}
  long now=SystemClock.elapsedRealtime();
  if(now<retryAt)return last==null?null:last.asCached();
  last=null;retryAt=now+60000;
  Process p=null;FutureTask<String> read=null;
  try{
   p=new ProcessBuilder("/system/bin/dumpsys","-t","2","thermalservice").redirectErrorStream(true).start();
   final InputStream in=p.getInputStream();
   read=new FutureTask<>(()->{
    try(InputStream input=in;ByteArrayOutputStream output=new ByteArrayOutputStream()){
     byte[] b=new byte[2048];int n;
     while((n=input.read(b))!=-1){if(output.size()+n>65536)throw new IOException("Oversized dump");output.write(b,0,n);}
     return output.toString("UTF-8");
    }
   });
   Thread reader=new Thread(read,"ptm-thermal-read");reader.setDaemon(true);reader.start();
   String data=read.get(3,TimeUnit.SECONDS);
   long deadline=SystemClock.elapsedRealtime()+500;
   int exit;
   while(true){try{exit=p.exitValue();break;}catch(IllegalThreadStateException e){if(SystemClock.elapsedRealtime()>=deadline)throw e;Thread.sleep(20);}}
   if(exit!=0){android.util.Log.i("PTM-HAL","dumpsys exit="+exit);return null;}
   Map<String,Double> values=ThermalDumpParser.parse(data);
   if(values.isEmpty()){android.util.Log.i("PTM-HAL","No HAL values; header="+data.contains("Current temperatures from HAL:")+" permissionDenial="+data.contains("Permission Denial")+" missingService="+data.contains("Can\'t find service")+" timeout="+data.contains("TIMEOUT"));return null;}
   StringBuilder text=new StringBuilder();int count=0;
   for(Map.Entry<String,Double> e:values.entrySet()){
    if(count==3)break;if(count++>0)text.append("  ");
    text.append(e.getKey()).append(" ").append(JmgoX3.fmt(e.getValue()," °C"));
   }
   android.util.Log.i("PTM-HAL","Read valid HAL sensors="+values.size());long measuredAt=SystemClock.elapsedRealtime();last=new SensorSnapshot(text.toString(),values,SensorSnapshot.Source.HAL).measuredAt(measuredAt);retryAt=measuredAt+15000;
   return last;
  }catch(InterruptedException e){Thread.currentThread().interrupt();return null;}
  catch(Exception e){android.util.Log.i("PTM-HAL","Read failed: "+e.getClass().getSimpleName());return null;}
  finally{if(read!=null&&!read.isDone())read.cancel(true);if(p!=null)p.destroy();}
 }
}
