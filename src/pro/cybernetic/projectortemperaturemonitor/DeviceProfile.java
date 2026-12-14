package pro.cybernetic.projectortemperaturemonitor;
import java.util.Locale;
final class DeviceProfile {
 static ProjectorProfile select(String model,String product){
  String m=normalize(model),p=normalize(product);
  if(m.equals("screeneo s6")||m.equals("jmgo x3")||p.equals("jmgo x3"))return new JmgoX3();
  return new GenericThermal();
 }
 private static String normalize(String s){return s==null?"":s.toLowerCase(Locale.ROOT).replace('_',' ').replace('-',' ').trim();}
 static ProjectorProfile current(){return select(android.os.Build.MODEL,android.os.Build.PRODUCT);}
}
