package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
final class Telemetry {
 private final ProjectorProfile profile=DeviceProfile.current();
 private final ThermalDump thermalDump=new ThermalDump();
 private final Hwmon hwmon=new Hwmon();
 private final RetryBackoff rootRetry=new RetryBackoff(), genericRetry=new RetryBackoff(), hwmonRetry=new RetryBackoff();
 private Boolean previousRootPermission;
 private GenericThermal genericTopology;
 private long genericScanned=-1;
 private GenericThermal generic(long now){
  if(genericTopology==null||genericScanned<0||now<genericScanned||now-genericScanned>=60000){
   genericTopology=GenericThermal.discover(new File("/sys/class/thermal"));genericScanned=now;
  }
  return genericTopology;
 }
 private int thermalStatus=-1;
 private float thermalHeadroom=Float.NaN;
 private long lastHeadroom=-30000;
 String thermal(android.content.Context c){
  if(android.os.Build.VERSION.SDK_INT<29)return "";
  try{
   android.os.PowerManager pm=(android.os.PowerManager)c.getSystemService(android.content.Context.POWER_SERVICE);
   thermalStatus=pm.getCurrentThermalStatus();
   long now=android.os.SystemClock.elapsedRealtime();
   if(android.os.Build.VERSION.SDK_INT>=30&&now-lastHeadroom>=30000){lastHeadroom=now;thermalHeadroom=pm.getThermalHeadroom(0);}
   String[] names=Prefs.ru()?new String[]{"нет ограничений","лёгкая","умеренная","сильная","критическая","аварийная","выключение"}:Prefs.translateArray(new String[]{"none","light","moderate","severe","critical","emergency","shutdown"});
   String status=thermalStatus>=0&&thermalStatus<names.length?names[thermalStatus]:"--";
   return Prefs.tr("Thermal status: ","Тепловой статус: ")+status+(Float.isNaN(thermalHeadroom)||Float.isInfinite(thermalHeadroom)||thermalHeadroom<0?"":Prefs.tr(" | Load index: "," | Индекс нагрева: ")+String.format(Prefs.locale(),"%.2f",thermalHeadroom));
  }catch(RuntimeException e){return Prefs.tr("Thermal status unavailable","Тепловой статус недоступен");}
 }
 private static String read(InputStream in)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[512];int n;
  while((n=in.read(b))!=-1){if(out.size()+n>4096)throw new IOException("Oversized data");out.write(b,0,n);}
  return out.toString("UTF-8").trim();
 }
 private static SensorAvailability.Status directFailure(String path,Throwable failure){
  for(Throwable cause=failure;cause!=null;cause=cause.getCause()){
   if(cause instanceof android.system.ErrnoException){
    int errno=((android.system.ErrnoException)cause).errno;
    if(errno==android.system.OsConstants.EACCES||errno==android.system.OsConstants.EPERM)
     return SensorAvailability.Status.ACCESS_DENIED;
    if(errno==android.system.OsConstants.ENOENT||errno==android.system.OsConstants.ENOTDIR)
     return SensorAvailability.Status.NOT_EXPOSED;
   }
   if(cause.getCause()==cause)break;
  }
  return SensorAvailability.failure(new File(path),failure);
 }
 SensorSnapshot sample(android.content.Context c,boolean allowRoot){

  long sampleTime=android.os.SystemClock.elapsedRealtime();
  if(previousRootPermission==null||previousRootPermission!=allowRoot){
   rootRetry.reset();genericRetry.reset();hwmonRetry.reset();hwmon.reset();genericScanned=-1;previousRootPermission=allowRoot;
  }
  ProjectorProfile selected=profile instanceof GenericThermal?generic(sampleTime):profile;
  String[] paths=selected.paths(),values=new String[paths.length];
  SensorAvailability.Status[] readState=new SensorAvailability.Status[paths.length];
  if(profile instanceof GenericThermal&&!genericRetry.ready(sampleTime))return alternatives(c,SensorSnapshot.from(selected,values));
  for(int i=0;i<paths.length;i++){
   try(InputStream in=new FileInputStream(paths[i])){values[i]=read(in);}
   catch(IOException|SecurityException failure){readState[i]=directFailure(paths[i],failure);}
  }
  long now=android.os.SystemClock.elapsedRealtime();
  if(allowRoot&&profile instanceof JmgoX3&&rootRetry.ready(now)){
   StringBuilder command=new StringBuilder();
   for(int i=0;i<paths.length;i++)if(values[i]==null){command.append("echo PTM_BEGIN_").append(i).append("; cat ").append(paths[i]).append(" 2>/dev/null; echo PTM_END_").append(i).append("; ");}
   if(command.length()>0){
    Process p=null;
    try{
     p=new ProcessBuilder("su","-c",command.toString()).redirectErrorStream(true).start();
     long deadline=now+1800;boolean finished=false;
     while(android.os.SystemClock.elapsedRealtime()<deadline){try{p.exitValue();finished=true;break;}catch(IllegalThreadStateException e){Thread.sleep(40);}}
     if(finished){String data=read(p.getInputStream());boolean got=false;
      for(int i=0;i<paths.length;i++)if(values[i]==null){
       String begin="PTM_BEGIN_"+i+"\n",end="\nPTM_END_"+i;
       int start=data.indexOf(begin);if(start<0)continue;start+=begin.length();
       int stop=data.indexOf(end,start);if(stop>=start){String v=data.substring(start,stop).trim();if(!v.isEmpty()){values[i]=v;got=true;}}
      }
      boolean missing=false;for(String value:values)if(value==null){missing=true;break;}
      if(!got||missing)rootRetry.failed(android.os.SystemClock.elapsedRealtime());else rootRetry.reset();
     }else rootRetry.failed(android.os.SystemClock.elapsedRealtime());
    }catch(InterruptedException e){Thread.currentThread().interrupt();rootRetry.failed(android.os.SystemClock.elapsedRealtime());}catch(Exception ignored){rootRetry.failed(android.os.SystemClock.elapsedRealtime());}finally{if(p!=null)p.destroy();}
   }
  }
  SensorSnapshot snapshot=SensorSnapshot.from(selected,values).measuredAt(android.os.SystemClock.elapsedRealtime());
  if(profile instanceof JmgoX3)snapshot=snapshot.withVendorAvailability(SensorAvailability.jmgo(values,readState));
  if(profile instanceof GenericThermal){
   if(snapshot.temperatures.isEmpty())genericRetry.failed(android.os.SystemClock.elapsedRealtime());else genericRetry.reset();
  }
  return alternatives(c,snapshot);
 }
 private SensorSnapshot alternatives(android.content.Context c,SensorSnapshot original){
  SensorSnapshot selected=SensorSources.first(original,()->genericFallback(),()->hwmonFallback(),()->thermalDump.sample(c));
  return selected==original?original:preserveFans(original,selected);
 }
 private SensorSnapshot genericFallback(){
  long now=android.os.SystemClock.elapsedRealtime();
  if(profile instanceof GenericThermal||!genericRetry.ready(now))return null;
  GenericThermal generic=generic(now);String[] paths=generic.paths(),v=new String[paths.length];
  for(int i=0;i<paths.length;i++){try(InputStream in=new FileInputStream(paths[i])){v[i]=read(in);}catch(IOException|SecurityException ignored){}}
  SensorSnapshot direct=SensorSnapshot.from(generic,v).measuredAt(android.os.SystemClock.elapsedRealtime());
  if(!direct.temperatures.isEmpty()){genericRetry.reset();return direct;}
  genericRetry.failed(android.os.SystemClock.elapsedRealtime());return null;
 }
 private SensorSnapshot hwmonFallback(){
  long now=android.os.SystemClock.elapsedRealtime();
  if(!hwmonRetry.ready(now))return null;
  SensorSnapshot hw=hwmon.sample(now);
  if(hw==null||hw.temperatures.isEmpty())hwmonRetry.failed(android.os.SystemClock.elapsedRealtime());else hwmonRetry.reset();
  return hw==null?null:hw.measuredAt(android.os.SystemClock.elapsedRealtime());
 }
 private SensorSnapshot preserveFans(SensorSnapshot original,SensorSnapshot alternative){
  if(!(profile instanceof JmgoX3))return alternative;
  int newline=original.text.indexOf('\n');
  return alternative.withText(alternative.text+(newline<0?"":original.text.substring(newline))).withVendorAvailability(original.vendorAvailability);
 }
}
