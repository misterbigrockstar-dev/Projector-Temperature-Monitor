package pro.cybernetic.projectortemperaturemonitor;
import java.util.concurrent.atomic.AtomicBoolean;
final class UpdateWorkflow {
 static final String JMGO_INSTALLER="com.jmgo.PackageInstaller";
 private final AtomicBoolean busy=new AtomicBoolean();
 boolean begin(){return busy.compareAndSet(false,true);}
 void end(){busy.set(false);}
 boolean busy(){return busy.get();}
 static boolean legacy(int api,String pkg,boolean system,boolean contentSupported,boolean fileSupported){
  return api==23&&JMGO_INSTALLER.equals(pkg)&&system&&!contentSupported&&fileSupported;
 }
 static int percent(long bytes,long total){
  return total<=0||bytes<0?-1:(int)Math.min(100,Math.floor(100.0*bytes/total));
 }
 static boolean autoDue(boolean enabled,boolean checked,long last,long attempt,long now){
  if(!enabled)return false;
  if(checked&&last>0&&now>=last&&now-last<86400000L)return false;
  return attempt<=0||now<attempt||now-attempt>=900000L;
 }
 static boolean remind(int installed,int candidate,int ignored){
  return installed>0&&candidate>installed&&candidate!=ignored;
 }
 static boolean launchDue(long lastAttempt,long now){
  return lastAttempt<=0||now<lastAttempt||now-lastAttempt>=900000L;
 }
 static boolean cachedFresh(long lastCheck,long now){
  return lastCheck>0&&now>=lastCheck&&now-lastCheck<86400000L;
 }
 static int adbState(int value){return value==0?0:value==1?1:-1;}
}
