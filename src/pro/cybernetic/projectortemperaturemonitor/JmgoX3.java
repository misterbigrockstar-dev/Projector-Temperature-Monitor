package pro.cybernetic.projectortemperaturemonitor;
import java.util.Locale;
import java.util.regex.*;
final class JmgoX3 implements ProjectorProfile {
 private static final String[] PATHS={"/proc/mstar_dvfs/temperature","/sys/class/jmgo_temperature/jmgo_temperature/temp","/sys/class/jmgo_temperature_2/jmgo_temperature_2/temp","/sys/class/fan1/speed","/sys/class/fan1/duty","/sys/class/fan1/period","/sys/class/fan2/speed","/sys/class/fan2/duty","/sys/class/fan2/period"};
 public String name(){return "JMGO X3 / Screeneo S6";}
 public String[] paths(){return PATHS.clone();}
 static Double cpu(String s){if(s==null)return null;Matcher m=Pattern.compile("CPU_([0-9]+)_temp:\\s*(-?[0-9]+):").matcher(s);Double max=null;while(m.find()){try{double n=Double.parseDouble(m.group(2));if(n>=-40&&n<=150)max=max==null?n:Math.max(n,max);}catch(NumberFormatException ignored){}}return max;}
 static Double temp(String s){if(s==null)return null;Matcher m=Pattern.compile("^\\s*(-?[0-9]+)\\s*\\*\\s*0\\.0625\\s*~=\\s*-?[0-9]+\\s*$").matcher(s);if(!m.matches())return null;try{double v=Double.parseDouble(m.group(1))*0.0625;return v>=-40&&v<=150?v:null;}catch(NumberFormatException e){return null;}}
 static Double number(String s){try{if(s==null||!s.trim().matches("[0-9]+"))return null;double v=Double.parseDouble(s.trim());return Double.isNaN(v)||Double.isInfinite(v)?null:v;}catch(NumberFormatException e){return null;}}
 static Double pwm(String duty,String period){Double d=number(duty),p=number(period);return d!=null&&p!=null&&p>0&&d<=p?d/p*100:null;}
 static String fmt(Double v,String unit){return v==null?"--":String.format(Locale.US,"%.1f%s",v,unit);}
 static String raw(String v){return number(v)==null?"--":v.trim();}
 public String describe(String[] a){return "CPU "+fmt(cpu(a[0])," \u00b0C")+"  T1 "+fmt(temp(a[1])," \u00b0C")+"  T2 "+fmt(temp(a[2])," \u00b0C")+"\nFAN 1  "+raw(a[3])+" \u00b7 PWM "+fmt(pwm(a[4],a[5]),"%")+"\nFAN 2  "+raw(a[6])+" \u00b7 PWM "+fmt(pwm(a[7],a[8]),"%");}
}
