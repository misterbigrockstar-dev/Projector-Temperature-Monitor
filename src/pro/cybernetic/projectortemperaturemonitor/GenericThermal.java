package pro.cybernetic.projectortemperaturemonitor;
import java.util.Locale;
final class GenericThermal implements ProjectorProfile {
 private static final int ZONES=16;
 public String name(){return "Generic Linux thermal";}
 public String[] paths(){
  String[] p=new String[ZONES*2];
  for(int i=0;i<ZONES;i++){p[2*i]="/sys/class/thermal/thermal_zone"+i+"/type";p[2*i+1]="/sys/class/thermal/thermal_zone"+i+"/temp";}
  return p;
 }
 static Double temperature(String s){
  try{
   if(s==null||!s.trim().matches("-?[0-9]{1,6}"))return null;
   long n=Long.parseLong(s.trim());
   if(n< -40000||n>150000||Math.abs(n)<1000)return null;
   return n/1000.0;
  }catch(NumberFormatException e){return null;}
 }
 static String label(String s,int zone){
  if(s==null)return "TZ"+zone;
  String v=s.trim().toLowerCase(Locale.ROOT);
  if(v.matches(".*(cpu|cluster|bigcore|littlecore).*"))return "CPU";
  if(v.contains("gpu"))return "GPU";
  if(v.contains("soc"))return "SoC";
  if(v.contains("board"))return "Board";
  return "TZ"+zone;
 }
 public String describe(String[] a){
  StringBuilder out=new StringBuilder();int count=0;
  for(int i=0;i<ZONES&&2*i+1<a.length;i++){
   Double value=temperature(a[2*i+1]);if(value==null)continue;
   if(count==3)break;
   if(count>0)out.append("  ");
   out.append(label(a[2*i],i)).append(" ").append(JmgoX3.fmt(value," \u00b0C"));count++;
  }
  return count==0?"Thermal sensors --":out.toString();
 }
}
