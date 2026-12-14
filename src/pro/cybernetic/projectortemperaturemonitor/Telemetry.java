package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
final class Telemetry {
 private final ProjectorProfile profile=DeviceProfile.current();
 private final ThermalDump thermalDump=new ThermalDump();
 private long retryRootAfter=0, retryGenericAfter=0,retryHwmonAfter=0;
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
   String[] names=Prefs.ru()?new String[]{"нет ограничений","лёгкая","умеренная","сильная","критическая","аварийная","выключение"}:new String[]{"none","light","moderate","severe","critical","emergency","shutdown"};
   String status=thermalStatus>=0&&thermalStatus<names.length?names[thermalStatus]:"--";
   return Prefs.tr("Thermal status: ","Тепловой статус: ")+status+(Float.isNaN(thermalHeadroom)||Float.isInfinite(thermalHeadroom)||thermalHeadroom<0?"":Prefs.tr(" | Load index: "," | Индекс нагрева: ")+String.format(Prefs.locale(),"%.2f",thermalHeadroom));
  }catch(RuntimeException e){return Prefs.tr("Thermal status unavailable","Тепловой статус недоступен");}
 }
 private static String read(InputStream in)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[512];int n;
  while((n=in.read(b))!=-1){if(out.size()+n>4096)throw new IOException("Oversized data");out.write(b,0,n);}
  return out.toString("UTF-8").trim();
 }
 SensorSnapshot sample(android.content.Context c,boolean allowRoot){

  String[] paths=profile.paths(),values=new String[paths.length];
  long sampleTime=android.os.SystemClock.elapsedRealtime();
  if(profile instanceof GenericThermal&&sampleTime<retryGenericAfter)return alternatives(c,SensorSnapshot.from(profile,values));
  for(int i=0;i<paths.length;i++){try(InputStream in=new FileInputStream(paths[i])){values[i]=read(in);}catch(IOException|SecurityException ignored){}}
  long now=android.os.SystemClock.elapsedRealtime();
  if(allowRoot&&profile instanceof JmgoX3&&now>=retryRootAfter){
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
      if(!got)retryRootAfter=now+60000;
     }else retryRootAfter=now+60000;
    }catch(Exception ignored){retryRootAfter=now+60000;}finally{if(p!=null)p.destroy();}
   }
  }
  SensorSnapshot snapshot=SensorSnapshot.from(profile,values);
  if(profile instanceof GenericThermal&&snapshot.temperatures.isEmpty())retryGenericAfter=sampleTime+600000;
  if(!snapshot.temperatures.isEmpty())return snapshot;
  return alternatives(c,snapshot);
 }
 private SensorSnapshot alternatives(android.content.Context c,SensorSnapshot original){
  long now=android.os.SystemClock.elapsedRealtime();
  if(!(profile instanceof GenericThermal)&&now>=retryGenericAfter){
   GenericThermal generic=new GenericThermal();String[] paths=generic.paths(),v=new String[paths.length];
   for(int i=0;i<paths.length;i++){try(InputStream in=new FileInputStream(paths[i])){v[i]=read(in);}catch(IOException|SecurityException ignored){}}
   SensorSnapshot direct=SensorSnapshot.from(generic,v);
   if(!direct.temperatures.isEmpty())return preserveFans(original,direct);
   retryGenericAfter=now+600000;
  }
  if(now>=retryHwmonAfter){
   SensorSnapshot hw=Hwmon.sample();
   if(hw!=null)return preserveFans(original,hw);
   retryHwmonAfter=now+600000;
  }
  SensorSnapshot hal=thermalDump.sample(c);
  return hal==null?original:preserveFans(original,hal);
 }
 private SensorSnapshot preserveFans(SensorSnapshot original,SensorSnapshot alternative){
  if(!(profile instanceof JmgoX3))return alternative;
  int newline=original.text.indexOf('\n');
  return new SensorSnapshot(alternative.text+(newline<0?"":original.text.substring(newline)),alternative.temperatures);
 }
}
