package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
import java.io.File;
final class GenericThermal implements ProjectorProfile {
 private static final int ZONES=64;
 private final int[] zones;
 GenericThermal(){zones=new int[ZONES];for(int i=0;i<zones.length;i++)zones[i]=i;}
 private GenericThermal(int[] ids){zones=ids;}
 int zoneAt(int index){return index<zones.length?zones[index]:index;}
 static GenericThermal discover(File root){
  String[] names;try{names=root.list();}catch(SecurityException e){names=null;}
  if(names==null)return new GenericThermal();
  TreeSet<Integer> ids=new TreeSet<>();
  for(String name:names)if(name.matches("thermal_zone[0-9]{1,4}")){
   int id=Integer.parseInt(name.substring(12));
   if(id<=4095&&name.equals("thermal_zone"+id))ids.add(id);
  }
  int[] selected=new int[Math.min(ZONES,ids.size())];int i=0;
  for(int id:ids){if(i==selected.length)break;selected[i++]=id;}
  return new GenericThermal(selected);
 }
 public String name(){return "Generic Linux thermal";}
 public String[] paths(){
  String[] p=new String[zones.length*2];
  for(int i=0;i<zones.length;i++){p[2*i]="/sys/class/thermal/thermal_zone"+zones[i]+"/type";p[2*i+1]="/sys/class/thermal/thermal_zone"+zones[i]+"/temp";}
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
  if(v.matches(".*(ddr|dram|memory).*"))return "DDR";
  if(v.matches(".*(pmic|pmu).*"))return "PMIC";
  if(v.contains("skin"))return "TZ"+zone;
  return "TZ"+zone;
 }
 public String describe(String[] a){
  StringBuilder out=new StringBuilder();int count=0;
  for(int i=0;i<zones.length&&2*i+1<a.length;i++){
   Double value=temperature(a[2*i+1]);if(value==null)continue;
   if(count==3)break;
   if(count>0)out.append("  ");
   out.append(label(a[2*i],zoneAt(i))).append(" ").append(JmgoX3.fmt(value," \u00b0C"));count++;
  }
  return count==0?"Thermal sensors --":out.toString();
 }
}
