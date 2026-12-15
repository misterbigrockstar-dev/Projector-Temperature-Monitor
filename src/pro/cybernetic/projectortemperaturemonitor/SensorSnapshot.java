package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
final class SensorSnapshot {
 final Map<String,Double> temperatures;
 final String text;
 enum Source { NONE, VENDOR, SYSFS, HWMON, HAL }
 final Source source;
 final long measuredAtMs;
 final boolean cached;
 final Map<String,SensorAvailability.Status> vendorAvailability;
 SensorSnapshot(String text,Map<String,Double> values){
  this(text,values,Source.NONE);
 }
 SensorSnapshot(String text,Map<String,Double> values,Source source){
  this(text,values,source,-1,false,Collections.emptyMap());
 }
 private SensorSnapshot(String text,Map<String,Double> values,Source source,long measuredAtMs,boolean cached,Map<String,SensorAvailability.Status> availability){
  this.text=text;this.temperatures=Collections.unmodifiableMap(new LinkedHashMap<>(values));
  this.source=values.isEmpty()?Source.NONE:source;
  this.measuredAtMs=values.isEmpty()?-1:measuredAtMs;
  this.cached=!values.isEmpty()&&cached;
  this.vendorAvailability=Collections.unmodifiableMap(new LinkedHashMap<>(availability));
 }
 SensorSnapshot measuredAt(long now){return new SensorSnapshot(text,temperatures,source,now,false,vendorAvailability);}
 SensorSnapshot asCached(){return new SensorSnapshot(text,temperatures,source,measuredAtMs,true,vendorAvailability);}
 SensorSnapshot withText(String value){return new SensorSnapshot(value,temperatures,source,measuredAtMs,cached,vendorAvailability);}
 SensorSnapshot withVendorAvailability(Map<String,SensorAvailability.Status> availability){return new SensorSnapshot(text,temperatures,source,measuredAtMs,cached,availability);}
 long ageMs(long now){return measuredAtMs<0||now<measuredAtMs?-1:now-measuredAtMs;}
 boolean freshForHistory(long now){long age=ageMs(now);return !cached&&!temperatures.isEmpty()&&age>=0&&age<=10000;}
 private static void put(Map<String,Double> m,String key,Double v){if(v!=null)m.put(key,v);}
 static SensorSnapshot from(ProjectorProfile profile,String[] values){
  Map<String,Double> m=new LinkedHashMap<>();
  if(profile instanceof JmgoX3){
   put(m,"CPU",JmgoX3.cpu(values[0]));
   put(m,"T1",JmgoX3.temp(values[1]));
   put(m,"T2",JmgoX3.temp(values[2]));
  }else if(profile instanceof GenericThermal){
   for(int i=0;i+1<values.length;i+=2){
    int zone=((GenericThermal)profile).zoneAt(i/2);
    put(m,GenericThermal.label(values[i],zone)+" [TZ"+zone+"]",GenericThermal.temperature(values[i+1]));
   }
  }
  return new SensorSnapshot(profile.describe(values),m,profile instanceof JmgoX3?Source.VENDOR:Source.SYSFS);
 }
 String inventory(){
  StringBuilder out=new StringBuilder();
  for(Map.Entry<String,Double> e:temperatures.entrySet())out.append(e.getKey()).append(": ").append(JmgoX3.fmt(e.getValue()," °C")).append('\n');
  return out.toString();
 }
}
