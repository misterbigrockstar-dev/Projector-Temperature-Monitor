package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
final class SensorSnapshot {
 final Map<String,Double> temperatures;
 final String text;
 SensorSnapshot(String text,Map<String,Double> values){
  this.text=text;this.temperatures=Collections.unmodifiableMap(new LinkedHashMap<>(values));
 }
 private static void put(Map<String,Double> m,String key,Double v){if(v!=null)m.put(key,v);}
 static SensorSnapshot from(ProjectorProfile profile,String[] values){
  Map<String,Double> m=new LinkedHashMap<>();
  if(profile instanceof JmgoX3){
   put(m,"CPU",JmgoX3.cpu(values[0]));
   put(m,"T1",JmgoX3.temp(values[1]));
   put(m,"T2",JmgoX3.temp(values[2]));
  }else if(profile instanceof GenericThermal){
   for(int i=0;i+1<values.length;i+=2){
    int zone=i/2;
    put(m,GenericThermal.label(values[i],zone)+" [TZ"+zone+"]",GenericThermal.temperature(values[i+1]));
   }
  }
  return new SensorSnapshot(profile.describe(values),m);
 }
 String inventory(){
  StringBuilder out=new StringBuilder();
  for(Map.Entry<String,Double> e:temperatures.entrySet())out.append(e.getKey()).append(": ").append(JmgoX3.fmt(e.getValue()," °C")).append('\n');
  return out.toString();
 }
}
