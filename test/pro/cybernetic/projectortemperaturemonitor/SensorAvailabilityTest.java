package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static pro.cybernetic.projectortemperaturemonitor.SensorAvailability.Status.*;
public final class SensorAvailabilityTest {
 static int passed;
 static void check(boolean b){if(!b)throw new AssertionError("case "+(passed+1));passed++;}
 public static void main(String[] args)throws Exception{
  String[] raw=new String[9];
  SensorAvailability.Status[] read=new SensorAvailability.Status[9];
  raw[0]="CPU_0_temp:53:";
  raw[1]="malformed";
  read[2]=ACCESS_DENIED;
  Map<String,SensorAvailability.Status> states=SensorAvailability.jmgo(raw,read);
  check(states.size()==3);
  check(states.get("CPU")==AVAILABLE);
  check(states.get("T1")==INVALID);
  check(states.get("T2")==ACCESS_DENIED);
  SensorSnapshot partial=SensorSnapshot.from(new JmgoX3(),raw).withVendorAvailability(states).measuredAt(1000);
  check(partial.temperatures.size()==1&&partial.temperatures.get("CPU")==53.0);
  check(partial.source==SensorSnapshot.Source.VENDOR&&partial.vendorAvailability.equals(states));
  raw[2]="646 * 0.0625 ~= 40";
  check(SensorAvailability.jmgo(raw,read).get("T2")==AVAILABLE);
  raw[2]=null;read[2]=NOT_EXPOSED;
  check(SensorAvailability.jmgo(raw,read).get("T2")==NOT_EXPOSED);
  raw[0]=null;raw[1]=null;read[0]=UNAVAILABLE;read[1]=null;
  states=SensorAvailability.jmgo(raw,read);
  check(states.get("CPU")==UNAVAILABLE&&states.get("T1")==NOT_SAMPLED);
  SensorSnapshot hal=new SensorSnapshot("HAL",Collections.singletonMap("SOC",42.0),SensorSnapshot.Source.HAL).measuredAt(800).asCached().withVendorAvailability(states);
  check(hal.source==SensorSnapshot.Source.HAL&&hal.cached&&hal.ageMs(1000)==200);
  check(hal.temperatures.size()==1&&!hal.temperatures.containsKey("CPU"));
  check(hal.withText("HAL + fans").vendorAvailability.equals(states));
  states.clear();check(hal.vendorAvailability.size()==3);
  try{hal.vendorAvailability.clear();throw new AssertionError("mutable");}catch(UnsupportedOperationException expected){passed++;}
  Path root=Files.createTempDirectory("ptm-availability-");
  try{
   File missing=root.resolve("missing").toFile();
   check(SensorAvailability.failure(missing,new FileNotFoundException())==NOT_EXPOSED);
   File present=Files.createFile(root.resolve("present")).toFile();
   check(SensorAvailability.failure(present,new FileNotFoundException())==UNAVAILABLE);
   check(SensorAvailability.failure(present,new SecurityException())==ACCESS_DENIED);
   check(SensorAvailability.failure(present,new IOException())==UNAVAILABLE);
   Files.delete(present.toPath());
  }finally{Files.delete(root);}
  check(SensorAvailability.parsed("",null,null)==INVALID);
  System.out.println(passed+" per-sensor availability assertions passed");
 }
}
