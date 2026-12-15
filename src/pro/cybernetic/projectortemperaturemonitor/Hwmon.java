package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
import java.util.*;
final class Hwmon {
 private static final Set<String> CELSIUS=new HashSet<>(Arrays.asList("coretemp","k10temp","zenpower","lm75","tmp102","tmp103","tmp112","tmp117","tmp401","tmp421","tmp422","tmp423","tmp441","tmp442","tmp464","tmp468","tmp512","tmp513","lm90","lm92","lm95241","lm95245","jc42","scpi_sensors","arm_scmi","acpitz","soc_thermal","cpu_thermal","gpu_thermal"));
 private static String read(File f){
  try(InputStream in=new FileInputStream(f)){
   ByteArrayOutputStream data=new ByteArrayOutputStream();byte[] b=new byte[64];int n;
   while((n=in.read(b))!=-1){if(data.size()+n>128)return null;data.write(b,0,n);}
   return data.size()==0?null:data.toString("UTF-8").trim();
  }catch(IOException|SecurityException e){return null;}
 }
 private static String label(String s,String fallback){
  return s!=null&&s.matches("[A-Za-z0-9 _.-]{1,48}")?s:fallback;
 }
 // The driver allowlist establishes the documented millidegree Celsius unit.
 // Disabled and faulted channels must not contribute temperatures.
 static Double milliCelsius(String s){
  try{
   if(s==null||!s.matches("-?[0-9]{1,6}"))return null;
   long n=Long.parseLong(s);
   return n< -40000||n>150000?null:n/1000.0;
  }catch(NumberFormatException e){return null;}
 }
 private static Set<String> entries(File dir){
  try{String[] names=dir.list();return names==null?null:new HashSet<>(Arrays.asList(names));}
  catch(SecurityException e){return null;}
 }
 private static String identity(File dir){
  try{return dir.getCanonicalPath();}catch(IOException|SecurityException e){return null;}
 }
 private static boolean flag(File dir,Set<String> names,String file,String good){
  if(names.contains(file))return good.equals(read(new File(dir,file)));
  // A readable directory listing establishes absence; a failed flag read does not.
  return read(new File(dir,file))==null;
 }
 static final class Topology {
  private final File root;
  private final List<Controller> controllers=new ArrayList<>();
  private long scanned=-1;
  private int scans;
  Topology(File root){this.root=root;}
  void reset(){controllers.clear();scanned=-1;}
  int scans(){return scans;}
  private void discover(long now){
   controllers.clear();scanned=now;scans++;
   for(int h=0;h<32;h++){
    File dir=new File(root,"hwmon"+h);
    String driver=read(new File(dir,"name")),id=identity(dir);
    if(!CELSIUS.contains(driver)||id==null)continue;
    Set<String> names=entries(dir);if(names==null)continue;
    Controller c=new Controller(dir,driver,id);
    for(int t=1;t<=32;t++)if(names.contains("temp"+t+"_input"))c.channels.add("temp"+t);
    if(!c.channels.isEmpty())controllers.add(c);
   }
  }
  synchronized Map<String,Double> values(long now){
   if(scanned<0||now<scanned||now-scanned>=60000||controllers.isEmpty())discover(now);
   Map<String,Double> values=new LinkedHashMap<>();
   boolean changed=false;
   for(Controller c:controllers){
    if(!c.id.equals(identity(c.dir))||!c.driver.equals(read(new File(c.dir,"name")))){
     changed=true;continue;
    }
    Set<String> names=entries(c.dir);
    if(names==null){changed=true;continue;}
    for(String prefix:c.channels){
     if(!names.contains(prefix+"_input")){changed=true;continue;}
     if(!flag(c.dir,names,prefix+"_enable","1")||!flag(c.dir,names,prefix+"_fault","0"))continue;
     Double value=milliCelsius(read(new File(c.dir,prefix+"_input")));
     if(value==null)continue;
     String name=label(read(new File(c.dir,prefix+"_label")),c.driver);
     if(values.size()<64)values.put(name+" ["+c.dir.getName()+"/"+prefix+"]",value);
    }
    // Discard the controller's readings if its identity changed during sampling.
    if(!c.id.equals(identity(c.dir))||!c.driver.equals(read(new File(c.dir,"name")))){
     Iterator<String> keys=values.keySet().iterator();
     while(keys.hasNext())if(keys.next().contains(" ["+c.dir.getName()+"/"))keys.remove();
     changed=true;
    }
   }
   if(changed)scanned=-1;
   return values;
  }
 }
 private static final class Controller {
  final File dir;final String driver,id;
  final List<String> channels=new ArrayList<>();
  Controller(File dir,String driver,String id){this.dir=dir;this.driver=driver;this.id=id;}
 }
 static Map<String,Double> scan(File root){return new Topology(root).values(0);}
 private final Topology topology=new Topology(new File("/sys/class/hwmon"));
 void reset(){topology.reset();}
 SensorSnapshot sample(long now){
  Map<String,Double> v=topology.values(now);
  if(v.isEmpty())return null;
  StringBuilder out=new StringBuilder();int n=0;
  for(Map.Entry<String,Double> e:v.entrySet()){
   if(n==3)break;if(n++>0)out.append("  ");
   out.append(e.getKey()).append(" ").append(JmgoX3.fmt(e.getValue()," °C"));
  }
  return new SensorSnapshot(out.toString(),v,SensorSnapshot.Source.HWMON);
 }
}
