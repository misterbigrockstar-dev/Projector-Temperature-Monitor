package pro.cybernetic.projectortemperaturemonitor;
final class HistorySchedule {
 private long last=-1, retryAt=-1, lastMeasured=-1;
 boolean due(boolean enabled,SensorSnapshot snapshot,long now){
  if(!enabled){reset();return false;}
  if(last>=0&&now<last)reset();
  return snapshot.freshForHistory(now)&&snapshot.measuredAtMs!=lastMeasured
   &&(last<0||now-last>=60000)&&(retryAt<0||now>=retryAt);
 }
 void saved(SensorSnapshot snapshot,long now){last=now;lastMeasured=snapshot.measuredAtMs;retryAt=-1;}
 void failed(long now){retryAt=now+5000;}
 void reset(){last=-1;retryAt=-1;lastMeasured=-1;}
}
