package pro.cybernetic.projectortemperaturemonitor;
import java.nio.file.*;
import java.util.*;
public class ThermalTopologyTest {
 static int n;
 static void ok(boolean b){n++;if(!b)throw new AssertionError("Thermal topology "+n);}
 public static void main(String[] args)throws Exception{
  Path root=Files.createTempDirectory("ptm-zones");
  try{
   for(String name:new String[]{"thermal_zone0","thermal_zone7","thermal_zone92","thermal_zone4096","thermal_zone01","thermal_zone-1","cooling_device1"})Files.createDirectory(root.resolve(name));
   GenericThermal g=GenericThermal.discover(root.toFile());
   ok(g.paths().length==6);ok(g.zoneAt(0)==0);ok(g.zoneAt(1)==7);ok(g.zoneAt(2)==92);ok(g.paths()[4].endsWith("thermal_zone92/type"));
   SensorSnapshot v=SensorSnapshot.from(g,new String[]{"cpu","42000","ddr","51000","pmic","55000"});
   ok(v.temperatures.get("CPU [TZ0]")==42);ok(v.temperatures.get("DDR [TZ7]")==51);ok(v.temperatures.get("PMIC [TZ92]")==55);
   ok(GenericThermal.discover(root.resolve("missing").toFile()).paths().length==128);
   Path empty=Files.createDirectory(root.resolve("empty"));
   ok(GenericThermal.discover(empty.toFile()).paths().length==0);
   for(int i=100;i<200;i++)Files.createDirectory(root.resolve("thermal_zone"+i));
   ok(GenericThermal.discover(root.toFile()).paths().length==128);
   ok(MonitoringCadence.wakeDue(-1,0));ok(!MonitoringCadence.wakeDue(0,4999));ok(MonitoringCadence.wakeDue(0,5000));ok(MonitoringCadence.wakeDue(5000,1));
  }finally{try(java.util.stream.Stream<Path> paths=Files.walk(root)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.delete(p);}}
  System.out.println("Thermal topology/wake: "+n+" assertions passed");
 }
}
