package pro.cybernetic.projectortemperaturemonitor;
final class SensorSources {
 interface Reader { SensorSnapshot read(); }
 static SensorSnapshot first(SensorSnapshot initial,Reader... alternatives){
  if(!initial.temperatures.isEmpty())return initial;
  for(Reader reader:alternatives){
   SensorSnapshot next=reader.read();
   if(next!=null&&!next.temperatures.isEmpty())return next;
  }
  return initial;
 }
}
