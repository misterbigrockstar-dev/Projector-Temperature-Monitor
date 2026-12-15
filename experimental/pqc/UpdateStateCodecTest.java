package pro.cybernetic.projectortemperaturemonitor;
import android.content.SharedPreferences;
import java.io.IOException;
import java.lang.reflect.Proxy;

public final class UpdateStateCodecTest {
 private static int passed=0;
 private static final String HASH="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
 private static final String MANIFEST="bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
 private static final VerifiedUpdateGate.State STATE=new VerifiedUpdateGate.State(23,12345,"0.3.9-alpha",HASH,MANIFEST,1800000000L,1800000001L);
 private interface Case{void run()throws Exception;}
 private static void check(boolean b){if(!b)throw new AssertionError("Unexpected result");passed++;}
 private static void denied(Case c)throws Exception{
  try{c.run();}catch(IOException e){passed++;return;}
  throw new AssertionError("Expected IOException");
 }
 // Host-only simulation of the SharedPreferences interface, not Android runtime.
 private static class Fake {
  String record,pending;
  boolean fail,wrongType;
  final SharedPreferences preferences=(SharedPreferences)Proxy.newProxyInstance(SharedPreferences.class.getClassLoader(),new Class<?>[]{SharedPreferences.class},(p,m,a)->{
   switch(m.getName()){
    case "contains":return record!=null||wrongType;
    case "getString":if(wrongType)throw new ClassCastException();return record;
    case "edit":return Proxy.newProxyInstance(SharedPreferences.Editor.class.getClassLoader(),new Class<?>[]{SharedPreferences.Editor.class},(e,em,ea)->{
     switch(em.getName()){
      case "putString":pending=(String)ea[1];return e;
      case "commit":record=pending;return !fail;
      default:throw new UnsupportedOperationException(em.getName());
     }
    });
    default:throw new UnsupportedOperationException(m.getName());
   }
  });
 }
 public static void main(String[] args)throws Exception{
  String record=UpdateStateCodec.encode(STATE);
  VerifiedUpdateGate.State decoded=UpdateStateCodec.decode(record);
  check(decoded.code==23&&decoded.size==12345&&decoded.version.equals("0.3.9-alpha"));
  check(decoded.sha.equals(HASH)&&decoded.manifestSha.equals(MANIFEST)&&decoded.lastSeen==1800000001L);
  check(UpdateStateCodec.encode(decoded).equals(record));
  denied(()->UpdateStateCodec.decode(null));
  denied(()->UpdateStateCodec.decode(""));
  denied(()->UpdateStateCodec.decode(record.replace("PTM-STATE-1","PTM-STATE-2")));
  denied(()->UpdateStateCodec.decode(record.replace("\n23\n","\n023\n")));
  denied(()->UpdateStateCodec.decode(record.replace(HASH,HASH.toUpperCase(java.util.Locale.US))));
  denied(()->UpdateStateCodec.decode(record.replace("1800000001","1799999999")));
  denied(()->UpdateStateCodec.decode(record+"extra\n"));
  denied(()->UpdateStateCodec.decode(record.substring(0,record.length()-1)));
  denied(()->UpdateStateCodec.decode(record.replace("\n","\r\n")));
  Fake f=new Fake();
  PreferenceUpdateStateStore store=new PreferenceUpdateStateStore(f.preferences);
  check(store.read()==null);
  store.commit(STATE);
  check(record.equals(f.record)&&store.read().code==23);
  PreferenceUpdateStateStore restarted=new PreferenceUpdateStateStore(f.preferences);
  check(UpdateStateCodec.encode(restarted.read()).equals(record));
  f.fail=true;
  denied(()->restarted.commit(STATE));
  f.fail=false;
  denied(()->restarted.read());
  denied(()->restarted.commit(STATE));
  Fake malformed=new Fake();malformed.record="broken";
  PreferenceUpdateStateStore bad=new PreferenceUpdateStateStore(malformed.preferences);
  denied(()->bad.read());denied(()->bad.commit(STATE));
  Fake typed=new Fake();typed.wrongType=true;
  denied(()->new PreferenceUpdateStateStore(typed.preferences).read());
  System.out.println(passed+" state codec and simulated SharedPreferences assertions passed");
 }
}
