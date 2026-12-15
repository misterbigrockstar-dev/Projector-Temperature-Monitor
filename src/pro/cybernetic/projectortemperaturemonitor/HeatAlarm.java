package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;

/** User-set limits only. No claims about safe hardware temperatures. */
final class HeatAlarm {
 static final int NONE=0,WARN=1,CRITICAL=2,UNKNOWN=3;
 static final class Limit {
  final double warn,critical;
  Limit(double warn,double critical){
   if(Double.isNaN(warn)||Double.isInfinite(warn)||Double.isNaN(critical)||Double.isInfinite(critical)||warn< -40||critical>150||critical<=warn)throw new IllegalArgumentException("Invalid limits");
   this.warn=warn;this.critical=critical;
  }
  static Limit parse(String raw){
   if(raw==null)return null;
   try{String[] a=raw.split(";",-1);if(a.length!=2)return null;return new Limit(Double.parseDouble(a[0]),Double.parseDouble(a[1]));}catch(IllegalArgumentException e){return null;}
  }
  String encode(){return warn+";"+critical;}
 }
 static String key(SensorSnapshot.Source source,String sensor){return "heat:"+source.name()+":"+sensor;}
 static String name(String key){int i=key.indexOf(':',5);return i<0?key:key.substring(i+1);}
 static final class Reading {
  final int level;final String sensor;final double value;
  Reading(int level,String sensor,double value){this.level=level;this.sensor=sensor;this.value=value;}
 }
 private static final class State {
  int level; long measured=-1; double value; String limit;
 }
 private final Map<String,State> active=new LinkedHashMap<>();
 List<Reading> evaluate(SensorSnapshot snapshot,Map<String,Limit> limits,long now){
  active.keySet().retainAll(limits.keySet());
  List<Reading> out=new ArrayList<>();
  long age=snapshot.ageMs(now);
  boolean recent=age>=0&&age<=20000;
  for(Map.Entry<String,Limit> e:limits.entrySet()){
   String k=e.getKey();Limit limit=e.getValue();
   State st=active.get(k);
   if(st!=null&&!limit.encode().equals(st.limit)){active.remove(k);st=null;}
   Double v=snapshot.source==SensorSnapshot.Source.NONE?null:snapshot.temperatures.get(name(k));
   if(!k.equals(key(snapshot.source,name(k))))v=null;
   boolean valid=recent&&v!=null&&!Double.isNaN(v)&&!Double.isInfinite(v)&&v>=-40&&v<=150;
   if(!valid){
    if(st!=null&&st.level!=NONE)out.add(new Reading(UNKNOWN,name(k),Double.NaN));
    continue;
   }
   if(!snapshot.cached&&age<=10000&&(st==null||st.measured!=snapshot.measuredAtMs)){
    if(st==null){st=new State();active.put(k,st);}
    int previous=st.level;
    st.level=v>=limit.critical?CRITICAL:
      previous==CRITICAL&&v>=limit.critical-2?CRITICAL:
      v>=limit.warn?WARN:previous>=WARN&&v>=limit.warn-2?WARN:NONE;
    st.measured=snapshot.measuredAtMs;st.value=v;st.limit=limit.encode();
   }
   if(st!=null&&st.level!=NONE){
    if(st.measured<0||now<st.measured||now-st.measured>20000)out.add(new Reading(UNKNOWN,name(k),Double.NaN));
    else out.add(new Reading(st.level,name(k),st.value));
   }
  }
  return out;
 }
}
