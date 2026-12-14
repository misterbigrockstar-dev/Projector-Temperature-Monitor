package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
import java.util.*;
final class Hwmon {
 private static final Set<String> CELSIUS=new HashSet<>(Arrays.asList("coretemp","k10temp","zenpower","lm75","tmp102","tmp103","tmp112","tmp117","tmp401","tmp421","lm90","lm92","lm95241","lm95245","jc42","scpi_sensors","arm_scmi","acpitz","soc_thermal","cpu_thermal","gpu_thermal"));
 private static String read(File f){
  try(InputStream in=new FileInputStream(f)){
   byte[] b=new byte[129];int n=in.read(b);if(n<=0||n>128||in.read()!=-1)return null;
   return new String(b,0,n,"UTF-8").trim();
  }catch(IOException|SecurityException e){return null;}
 }
 private static String label(String s,String fallback){
  return s!=null&&s.matches("[A-Za-z0-9 _.-]{1,48}")?s:fallback;
 }
 static Map<String,Double> scan(File root){
  Map<String,Double> values=new LinkedHashMap<>();
  for(int h=0;h<32&&values.size()<64;h++){
   File dir=new File(root,"hwmon"+h);String driver=read(new File(dir,"name"));
   if(!CELSIUS.contains(driver))continue;
   for(int t=1;t<=32&&values.size()<64;t++){
    String prefix="temp"+t;
    String fault=read(new File(dir,prefix+"_fault"));
    if(fault!=null&&!fault.equals("0"))continue;
    Double value=GenericThermal.temperature(read(new File(dir,prefix+"_input")));
    if(value==null)continue;
    String name=label(read(new File(dir,prefix+"_label")),driver);
    values.put(name+" [hwmon"+h+"/"+prefix+"]",value);
   }
  }
  return values;
 }
 static SensorSnapshot sample(){
  Map<String,Double> v=scan(new File("/sys/class/hwmon"));
  if(v.isEmpty())return null;
  StringBuilder out=new StringBuilder();int n=0;
  for(Map.Entry<String,Double> e:v.entrySet()){
   if(n==3)break;if(n++>0)out.append("  ");
   out.append(e.getKey()).append(" ").append(JmgoX3.fmt(e.getValue()," °C"));
  }
  return new SensorSnapshot(out.toString(),v);
 }
}
