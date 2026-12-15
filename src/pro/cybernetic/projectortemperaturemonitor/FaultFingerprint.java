package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
final class FaultFingerprint {
 private static final Set<String> FAULTS=new HashSet<>(Arrays.asList("uncaught","panel","sampling","widget","boot","icon"));
 private final SortedMap<String,String> values=new TreeMap<>();
 static boolean isFault(String event){return FAULTS.contains(event);}
 void add(String event,int count,String type){
  if(isFault(event)&&count>0&&type!=null&&type.matches("[A-Za-z0-9_.$]{1,160}"))values.put(event,count+":"+type);
 }
 String canonical(){
  StringBuilder out=new StringBuilder();
  for(Map.Entry<String,String> e:values.entrySet())out.append(e.getKey()).append(":").append(e.getValue()).append(";");
  return out.toString();
 }
}
