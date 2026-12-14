package pro.cybernetic.projectortemperaturemonitor;
public class ParserTest{
 static void eq(Double v,double expected){if(v==null||Math.abs(v-expected)>0.00001)throw new AssertionError("Expected "+expected+" got "+v);}
 static void missing(Double v){if(v!=null)throw new AssertionError("Unexpected value "+v);}
 public static void main(String[] args){
 eq(JmgoX3.cpu("CPU_0_temp:64:\nCPU_1_temp:64:"),64);
 eq(JmgoX3.temp("748 * 0.0625 ~= 47"),46.75);
 eq(JmgoX3.temp("651 * 0.0625 ~= 41"),40.6875);
 eq(JmgoX3.pwm("196","500"),39.2);
 missing(JmgoX3.cpu("Permission denied"));missing(JmgoX3.temp(null));missing(JmgoX3.temp("748 * 0.125 ~= 47"));missing(JmgoX3.pwm("196","0"));missing(JmgoX3.pwm("501","500"));
 String report=new JmgoX3().describe(new String[]{null,null,null,"100","196","500","100","196","500"}); if(!report.contains("FAN 1  100 \u00b7 PWM 39.2%") || !report.contains("FAN 2  100 \u00b7 PWM 39.2%") || report.contains("Speed 100")) throw new AssertionError(report); eq(GenericThermal.temperature("42000"),42);eq(GenericThermal.temperature("-5000"),-5);missing(GenericThermal.temperature("42"));missing(GenericThermal.temperature("999999"));missing(GenericThermal.temperature("Permission denied"));if(!new GenericThermal().describe(new String[]{"cpu-thermal","42000","gpu","51000"}).equals("CPU 42.0 \u00b0C  GPU 51.0 \u00b0C"))throw new AssertionError("Generic thermal format");if(!new GenericThermal().describe(new String[0]).equals("Thermal sensors --"))throw new AssertionError("Generic missing values");System.out.println("17 parser assertions passed");
 }
}
