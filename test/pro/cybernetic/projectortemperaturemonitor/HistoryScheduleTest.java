package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
public final class HistoryScheduleTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 static SensorSnapshot at(long t){return new SensorSnapshot("temp",Collections.singletonMap("CPU",50.0),SensorSnapshot.Source.VENDOR).measuredAt(t);}
 public static void main(String[] args){
  HistorySchedule h=new HistorySchedule();
  check(h.due(true,at(1000),1000));
  h.failed(1000);check(!h.due(true,at(4000),4000));check(h.due(true,at(6000),6000));
  h.saved(at(6000),6000);check(!h.due(true,at(65000),65000));check(h.due(true,at(66000),66000));
  check(!h.due(true,at(66000).asCached(),66000));check(!h.due(true,at(50000),66000));
  h.saved(at(66000),66000);check(!h.due(true,at(66000),126000));
  check(h.due(true,at(126000),126000));
  check(!h.due(false,at(126000),126000));check(h.due(true,at(127000),127000));
  h.saved(at(127000),127000);check(h.due(true,at(100),100));
  check(!h.due(true,new SensorSnapshot("none",Collections.emptyMap()),200));
  System.out.println(n+" history schedule assertions passed");
 }
}
