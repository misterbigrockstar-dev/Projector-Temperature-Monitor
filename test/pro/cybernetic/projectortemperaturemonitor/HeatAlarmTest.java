package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
public final class HeatAlarmTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 static SensorSnapshot sample(SensorSnapshot.Source src,double value,long t){
  return new SensorSnapshot("temp",Collections.singletonMap("CPU",value),src).measuredAt(t);
 }
 static int level(List<HeatAlarm.Reading> list){return list.isEmpty()?HeatAlarm.NONE:list.get(0).level;}
 public static void main(String[] args){
  HeatAlarm a=new HeatAlarm();
  Map<String,HeatAlarm.Limit> limits=new TreeMap<>();
  String k=HeatAlarm.key(SensorSnapshot.Source.VENDOR,"CPU");
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,100,1000),limits,1000))==0);
  check(HeatAlarm.Limit.parse("60;80")!=null);
  for(String invalid:new String[]{"","60","NaN;80","60;Infinity","80;60","60;60","-41;80","60;151"})check(HeatAlarm.Limit.parse(invalid)==null);
  limits.put(k,new HeatAlarm.Limit(60,80)); // Synthetic fixture, not recommended thresholds.
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,59,2000),limits,2000))==0);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,60,3000),limits,3000))==1);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,59,4000),limits,4000))==1);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,57,5000),limits,5000))==0);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,80,6000),limits,6000))==2);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,79,7000),limits,7000))==2);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,77,8000),limits,8000))==1);
  check(level(a.evaluate(sample(SensorSnapshot.Source.HAL,99,9000),limits,9000))==3);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,30,10000).asCached(),limits,10000))==1);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,30,11000),limits,11000))==0);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,100,12000).asCached(),limits,12000))==0);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,100,13000),limits,24000))==0);
  SensorSnapshot hot=sample(SensorSnapshot.Source.VENDOR,90,25000);
  check(level(a.evaluate(hot,limits,25000))==2);
  check(level(a.evaluate(hot,limits,46000))==3);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,Double.NaN,47000),limits,47000))==3);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,40,48000),limits,48000))==0);
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,90,49000),limits,49000))==2);
  limits.clear();
  check(level(a.evaluate(sample(SensorSnapshot.Source.VENDOR,90,50000),limits,50000))==0);
  limits.put(k,new HeatAlarm.Limit(60,80));
  check(level(a.evaluate(sample(SensorSnapshot.Source.HAL,99,51000),limits,51000))==0);
  System.out.println(n+" heat alarm assertions passed");
 }
}
