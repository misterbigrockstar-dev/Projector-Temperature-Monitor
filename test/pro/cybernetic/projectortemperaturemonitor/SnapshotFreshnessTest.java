package pro.cybernetic.projectortemperaturemonitor;
import java.util.Collections;
public class SnapshotFreshnessTest{
 private static int n;
 private static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  SensorSnapshot s=new SensorSnapshot("temp",Collections.singletonMap("T1",42.0),SensorSnapshot.Source.HAL);
  check(s.ageMs(1000)==-1&&!s.freshForHistory(1000));
  s=s.measuredAt(1000);
  check(s.ageMs(1000)==0&&s.freshForHistory(1000));
  check(s.ageMs(999)==-1&&!s.freshForHistory(999));
  check(s.freshForHistory(11000)&&!s.freshForHistory(11001));
  SensorSnapshot c=s.asCached();
  check(c.cached&&c.ageMs(4000)==3000&&!c.freshForHistory(4000));
  check(!s.cached&&s.freshForHistory(4000));
  SensorSnapshot merged=c.withText("temp + fans");
  check(merged.cached&&merged.ageMs(8000)==7000&&merged.source==SensorSnapshot.Source.HAL);
  check(merged.temperatures.equals(c.temperatures)&&!merged.freshForHistory(8000));
  SensorSnapshot newSample=c.measuredAt(16000);
  check(!newSample.cached&&newSample.ageMs(16000)==0&&newSample.freshForHistory(16000));
  SensorSnapshot empty=new SensorSnapshot("--",Collections.emptyMap()).measuredAt(1000).asCached();
  check(!empty.cached&&empty.ageMs(1000)==-1&&!empty.freshForHistory(1000));
  System.out.println(n+" snapshot freshness assertions passed");
 }
}
