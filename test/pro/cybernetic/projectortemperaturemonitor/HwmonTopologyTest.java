package pro.cybernetic.projectortemperaturemonitor;
import java.nio.file.*;
import java.util.*;

public final class HwmonTopologyTest {
 static int passed=0;
 static Path root;
 static void write(String file,String value)throws Exception{
  Path p=root.resolve(file);Files.createDirectories(p.getParent());
  Files.write(p,value.getBytes("UTF-8"));
 }
 static void check(boolean value){if(!value)throw new AssertionError("Topology assertion "+(passed+1));passed++;}
 static String key(String driver,int h,int t){return driver+" [hwmon"+h+"/temp"+t+"]";}
 static void eq(Map<String,Double> values,String key,double expected){check(values.get(key)!=null&&Math.abs(values.get(key)-expected)<0.00001);}
 public static void main(String[] args)throws Exception{
  root=Files.createTempDirectory("ptm-hwmon-test-");
  try{
   write("hwmon0/name","tmp464");write("hwmon0/temp1_input","42000");
   Hwmon.Topology topology=new Hwmon.Topology(root.toFile());
   eq(topology.values(0),key("tmp464",0,1),42);
   write("hwmon0/temp1_input","43000");
   eq(topology.values(5000),key("tmp464",0,1),43);
   check(topology.scans()==1);
   write("hwmon0/temp2_input","0");
   check(!topology.values(10000).containsKey(key("tmp464",0,2)));
   eq(topology.values(60000),key("tmp464",0,2),0);
   check(topology.scans()==2);
   write("hwmon0/temp1_enable","0");
   check(!topology.values(65000).containsKey(key("tmp464",0,1)));
   write("hwmon0/temp1_enable","1");
   write("hwmon0/temp1_input","-125");
   eq(topology.values(70000),key("tmp464",0,1),-0.125);
   write("hwmon0/temp1_fault","1");
   check(!topology.values(75000).containsKey(key("tmp464",0,1)));
   write("hwmon0/temp1_fault","0");
   eq(topology.values(80000),key("tmp464",0,1),-0.125);
   write("hwmon0/temp1_input","invalid");
   check(!topology.values(85000).containsKey(key("tmp464",0,1)));
   write("hwmon0/temp1_input","123000");
   eq(topology.values(90000),key("tmp464",0,1),123);
   Files.delete(root.resolve("hwmon0/temp2_input"));
   check(!topology.values(95000).containsKey(key("tmp464",0,2)));
   int count=topology.scans();
   topology.values(100000);check(topology.scans()==count+1);
   write("hwmon0/name","tmp513");write("hwmon0/temp1_input","51000");
   check(topology.values(105000).isEmpty());
   eq(topology.values(110000),key("tmp513",0,1),51);
   write("hwmon0/name","unknown");
   check(topology.values(115000).isEmpty());
   check(topology.values(120000).isEmpty());
   write("hwmon1/name","tmp468");write("hwmon1/temp1_input","52000");
   eq(topology.values(125000),key("tmp468",1,1),52);
   topology.reset();count=topology.scans();
   eq(topology.values(126000),key("tmp468",1,1),52);
   check(topology.scans()==count+1);
   write("hwmon1/temp1_enable","garbage");
   check(topology.values(130000).isEmpty());
   write("hwmon1/temp1_enable","1");
   write("hwmon1/temp1_fault","garbage");
   check(topology.values(135000).isEmpty());
   write("hwmon1/temp1_fault","0");
   eq(topology.values(140000),key("tmp468",1,1),52);
   count=topology.scans();topology.values(1);check(topology.scans()==count+1);
   System.out.println(passed+" hwmon topology assertions passed");
  }finally{try(java.util.stream.Stream<Path> paths=Files.walk(root)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.delete(p);}}
 }
}
