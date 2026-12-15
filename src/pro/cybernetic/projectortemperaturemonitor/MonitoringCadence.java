package pro.cybernetic.projectortemperaturemonitor;
final class MonitoringCadence {
 static long sampleInterval(boolean interactive,boolean warnings){
  return warnings?5000L:interactive?10000L:30000L;
 }
 static boolean sampleDue(long last,long now,boolean interactive,boolean warnings){
  return last<0||now<last||now-last>=sampleInterval(interactive,warnings);
 }
 static boolean wakeDue(long last,long now){return last<0||now<last||now-last>=5000L;}
 static long panelInterval(boolean interactive,boolean update,boolean warnings){
  return warnings||(interactive&&update)?1000L:interactive?2000L:5000L;
 }
}
