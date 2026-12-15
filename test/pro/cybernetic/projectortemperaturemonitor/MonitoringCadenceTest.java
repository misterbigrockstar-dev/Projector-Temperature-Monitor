package pro.cybernetic.projectortemperaturemonitor;
public final class MonitoringCadenceTest {
 private static int checks;
 private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("cadence assertion "+checks);}
 public static void main(String[] args){
  check(MonitoringCadence.sampleDue(-1,0,true,false));
  check(MonitoringCadence.sampleDue(100,0,true,false));
  check(!MonitoringCadence.sampleDue(0,9999,true,false));
  check(MonitoringCadence.sampleDue(0,10000,true,false));
  check(!MonitoringCadence.sampleDue(0,29999,false,false));
  check(MonitoringCadence.sampleDue(0,30000,false,false));
  for(boolean awake:new boolean[]{false,true}){
   check(!MonitoringCadence.sampleDue(0,4999,awake,true));
   check(MonitoringCadence.sampleDue(0,5000,awake,true));
   check(MonitoringCadence.panelInterval(awake,false,true)==1000);
  }
  check(MonitoringCadence.panelInterval(true,false,false)==2000);
  check(MonitoringCadence.panelInterval(false,false,false)==5000);
  check(MonitoringCadence.panelInterval(true,true,false)==1000);
  check(MonitoringCadence.panelInterval(false,true,false)==5000);
  System.out.println("Monitoring cadence: "+checks+" assertions passed");
 }
}
