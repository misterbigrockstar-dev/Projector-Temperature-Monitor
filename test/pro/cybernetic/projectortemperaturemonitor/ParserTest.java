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
  String[][] extra={{"hwmon2/name","tmp464"},{"hwmon2/temp1_input","625"},{"hwmon2/temp2_input","0"},{"hwmon2/temp3_input","-125"},{"hwmon2/temp4_input","48000"},{"hwmon2/temp4_enable","0"},{"hwmon2/temp5_input","49000"},{"hwmon2/temp5_fault","1"},{"hwmon2/temp6_input","50000"},{"hwmon2/temp6_enable","bad"},{"hwmon3/name","tmp513"},{"hwmon3/temp1_input","51000"},{"hwmon3/temp1_enable","1"},{"hwmon3/temp1_fault","0"},{"hwmon4/name","tmp468"},{"hwmon4/temp1_input","52000"}};
  for(String[] pair:extra){java.nio.file.Path f=root.resolve(pair[0]);java.nio.file.Files.createDirectories(f.getParent());java.nio.file.Files.write(f,pair[1].getBytes("UTF-8"));}
  hw=Hwmon.scan(root.toFile());
  eq(hw.get("tmp464 [hwmon2/temp1]"),0.625);
  eq(hw.get("tmp464 [hwmon2/temp2]"),0);
  eq(hw.get("tmp464 [hwmon2/temp3]"),-0.125);
  eq(hw.get("tmp513 [hwmon3/temp1]"),51);
  eq(hw.get("tmp468 [hwmon4/temp1]"),52);
  if(hw.containsKey("tmp464 [hwmon2/temp4]")||hw.containsKey("tmp464 [hwmon2/temp5]")||hw.containsKey("tmp464 [hwmon2/temp6]"))throw new AssertionError("disabled or faulted channel");
  if(hw.size()!=7)throw new AssertionError("Unexpected hwmon channels "+hw);
  missing(Hwmon.milliCelsius("150001"));missing(Hwmon.milliCelsius("-40001"));missing(Hwmon.milliCelsius("0.625"));
  System.out.println("10 extended hwmon assertions passed");

 }finally{try(java.util.stream.Stream<java.nio.file.Path> paths=java.nio.file.Files.walk(root)){for(java.nio.file.Path f:(Iterable<java.nio.file.Path>)paths.sorted(java.util.Comparator.reverseOrder())::iterator)java.nio.file.Files.delete(f);}}

 SensorSnapshot none=new SensorSnapshot("--",java.util.Collections.emptyMap());
 SensorSnapshot fromHal=new SensorSnapshot("SoC 49",hal,SensorSnapshot.Source.HAL);
 SensorSnapshot fromHw=new SensorSnapshot("Board 42",java.util.Collections.singletonMap("Board",42.0),SensorSnapshot.Source.HWMON);
 int[] calls={0};
 if(SensorSources.first(a,()->{throw new AssertionError("unnecessary fallback");})!=a)throw new AssertionError("direct preference");
 if(SensorSources.first(none,()->{calls[0]++;return null;},()->{calls[0]++;return fromHw;},()->{throw new AssertionError("unnecessary HAL");})!=fromHw||calls[0]!=2)throw new AssertionError("hwmon preference");
 if(SensorSources.first(none,()->none,()->null,()->fromHal)!=fromHal)throw new AssertionError("HAL fallback");
 if(SensorSources.first(none,()->null,()->none)!=none)throw new AssertionError("absence is normal");
 if(a.source!=SensorSnapshot.Source.SYSFS||b.source!=SensorSnapshot.Source.VENDOR||none.source!=SensorSnapshot.Source.NONE||fromHal.source!=SensorSnapshot.Source.HAL)throw new AssertionError("source attribution");
 System.out.println("5 fallback/source assertions passed");
 FaultFingerprint f=new FaultFingerprint();f.add("service_start",12,"");f.add("missing_sensor",5,"");f.add("unknown",1,"java.lang.Exception");f.add("sampling",3,"");f.add("panel",0,"java.lang.Exception");
 if(!f.canonical().isEmpty())throw new AssertionError("normal reports");
 f.add("sampling",1,"java.lang.IllegalStateException");f.add("widget",2,"java.lang.RuntimeException");
 FaultFingerprint reversed=new FaultFingerprint();reversed.add("widget",2,"java.lang.RuntimeException");reversed.add("sampling",1,"java.lang.IllegalStateException");
 if(!f.canonical().equals(reversed.canonical())||f.canonical().isEmpty())throw new AssertionError("stable fault fingerprint");
 reversed.add("service_start",999,"");reversed.add("missing_sensor",99,"java.lang.SecurityException");
 if(!f.canonical().equals(reversed.canonical()))throw new AssertionError("normal change");
 reversed.add("sampling",2,"java.lang.IllegalStateException");
 if(f.canonical().equals(reversed.canonical()))throw new AssertionError("new fault");
 reversed.add("sampling",1,"java.lang.SecurityException");
 if(f.canonical().equals(reversed.canonical()))throw new AssertionError("changed exception");
 System.out.println("5 diagnostic fingerprint assertions passed");

 }
}
