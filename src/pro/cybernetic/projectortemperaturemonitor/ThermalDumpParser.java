package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
import java.util.regex.*;
final class ThermalDumpParser {
 private static final Pattern ROW=Pattern.compile("^Temperature\\{mValue=(-?[0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?), mType=(-?[0-9]+), mName=([A-Za-z0-9_.-]{1,64}), mStatus=([0-6])\\}$");
 static Map<String,Double> parse(String dump){
  Map<String,Double> result=new LinkedHashMap<>();
  boolean section=false;
  for(String raw:dump.split("\\r?\\n")){
   String line=raw.trim();
   if(line.equals("Current temperatures from HAL:")){section=true;continue;}
   if(!section)continue;
   if(!line.startsWith("Temperature{"))break;
   Matcher m=ROW.matcher(line);if(!m.matches())continue;
   try{
    double v=Double.parseDouble(m.group(1));int type=Integer.parseInt(m.group(2));String name=m.group(3);
    if(Double.isNaN(v)||Double.isInfinite(v)||v< -40||v>150||type<0||type>10)continue;
    String label=name.equalsIgnoreCase("soc_thermal")?"SoC":type==0?"CPU":type==1?"GPU":type==2?"Battery":type==3?"Skin":"Thermal";
    result.put(label+" ["+name+"]",v);
    if(result.size()>=64)break;
   }catch(NumberFormatException ignored){}
  }
  return result;
 }
}
