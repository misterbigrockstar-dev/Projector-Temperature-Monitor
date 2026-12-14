package pro.cybernetic.projectortemperaturemonitor;
public class ParserTest{
 static void eq(Double v,double expected){if(v==null||Math.abs(v-expected)>0.00001)throw new AssertionError("Expected "+expected+" got "+v);}
 static void missing(Double v){if(v!=null)throw new AssertionError("Unexpected value "+v);}
 public static void main(String[] args)throws Exception{
 eq(JmgoX3.cpu("CPU_0_temp:64:\nCPU_1_temp:64:"),64);
 eq(JmgoX3.temp("748 * 0.0625 ~= 47"),46.75);
 eq(JmgoX3.temp("651 * 0.0625 ~= 41"),40.6875);
 eq(JmgoX3.pwm("196","500"),39.2);
 missing(JmgoX3.cpu("Permission denied"));missing(JmgoX3.temp(null));missing(JmgoX3.temp("748 * 0.125 ~= 47"));missing(JmgoX3.pwm("196","0"));missing(JmgoX3.pwm("501","500"));
 String report=new JmgoX3().describe(new String[]{null,null,null,"100","196","500","100","196","500"}); if(!report.contains("FAN 1  100 \u00b7 PWM 39.2%") || !report.contains("FAN 2  100 \u00b7 PWM 39.2%") || report.contains("Speed 100")) throw new AssertionError(report); eq(GenericThermal.temperature("42000"),42);eq(GenericThermal.temperature("-5000"),-5);missing(GenericThermal.temperature("42"));missing(GenericThermal.temperature("999999"));missing(GenericThermal.temperature("Permission denied"));if(!new GenericThermal().describe(new String[]{"cpu-thermal","42000","gpu","51000"}).equals("CPU 42.0 \u00b0C  GPU 51.0 \u00b0C"))throw new AssertionError("Generic thermal format");if(!new GenericThermal().describe(new String[0]).equals("Thermal sensors --"))throw new AssertionError("Generic missing values");System.out.println("17 parser assertions passed");
 String[] zones=new String[128];zones[0]="cpu0";zones[1]="42000";zones[2]="cpu1";zones[3]="43000";zones[126]="gpu";zones[127]="51000";
 SensorSnapshot a=SensorSnapshot.from(new GenericThermal(),zones);
 if(a.temperatures.size()!=3)throw new AssertionError("all sensors");eq(a.temperatures.get("CPU [TZ0]"),42);eq(a.temperatures.get("CPU [TZ1]"),43);eq(a.temperatures.get("GPU [TZ63]"),51);
 if(new GenericThermal().paths().length!=128)throw new AssertionError("64 zones");
 SensorSnapshot b=SensorSnapshot.from(new JmgoX3(),new String[]{"CPU_0_temp:64:",null,"651 * 0.0625 ~= 41",null,null,null,null,null,null});eq(b.temperatures.get("CPU"),64);eq(b.temperatures.get("T2"),40.6875);if(b.temperatures.containsKey("T1"))throw new AssertionError("fabricated temperature");
 try{a.temperatures.clear();throw new AssertionError("mutable snapshot");}catch(UnsupportedOperationException expected){}
 System.out.println("9 structured sensor assertions passed");
 String dump="Cached temperatures:\nTemperature{mValue=29.3, mType=0, mName=soc_thermal, mStatus=0}\nCurrent temperatures from HAL:\nTemperature{mValue=49.0, mType=0, mName=soc_thermal, mStatus=0}\nTemperature{mValue=52.0, mType=1, mName=gpu_thermal, mStatus=0}\nTemperature{mValue=999, mType=0, mName=bad, mStatus=0}\nCurrent cooling devices from HAL:\nTemperature{mValue=30.0, mType=0, mName=wrong, mStatus=0}";
 java.util.Map<String,Double> hal=ThermalDumpParser.parse(dump);
 eq(hal.get("SoC [soc_thermal]"),49);eq(hal.get("GPU [gpu_thermal]"),52);
 if(hal.size()!=2)throw new AssertionError("Invalid or out-of-section temperature accepted");
 if(!ThermalDumpParser.parse("Cached temperatures:\nTemperature{mValue=29.3, mType=0, mName=soc_thermal, mStatus=0}").isEmpty())throw new AssertionError("Cached data accepted");
 if(!ThermalDumpParser.parse("Permission Denial: requires android.permission.DUMP").isEmpty())throw new AssertionError("Permission failure accepted");
 System.out.println("5 HAL parser assertions passed");
 java.nio.file.Path root=java.nio.file.Files.createTempDirectory("ptm-hwmon-test");
 try{
  String[][] files={{"hwmon0/name","tmp102"},{"hwmon0/temp1_input","42000"},{"hwmon0/temp1_label","Board"},{"hwmon0/temp2_input","53000"},{"hwmon0/temp2_fault","1"},{"hwmon0/temp3_input","-5000"},{"hwmon0/temp4_input","999999"},{"hwmon1/name","unknown-analog"},{"hwmon1/temp1_input","45000"}};
  for(String[] pair:files){java.nio.file.Path f=root.resolve(pair[0]);java.nio.file.Files.createDirectories(f.getParent());java.nio.file.Files.write(f,pair[1].getBytes("UTF-8"));}
  java.util.Map<String,Double> hw=Hwmon.scan(root.toFile());
  eq(hw.get("Board [hwmon0/temp1]"),42);eq(hw.get("tmp102 [hwmon0/temp3]"),-5);
  if(hw.size()!=2)throw new AssertionError("Invalid/faulted/unknown hwmon channel: "+hw);
  if(!Hwmon.scan(root.resolve("missing").toFile()).isEmpty())throw new AssertionError("Absent hwmon");
  System.out.println("4 hwmon assertions passed");
 }finally{try(java.util.stream.Stream<java.nio.file.Path> paths=java.nio.file.Files.walk(root)){for(java.nio.file.Path f:(Iterable<java.nio.file.Path>)paths.sorted(java.util.Comparator.reverseOrder())::iterator)java.nio.file.Files.delete(f);}}

 }
}
