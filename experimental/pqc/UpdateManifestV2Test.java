package pro.cybernetic.projectortemperaturemonitor;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class UpdateManifestV2Test {
 static final long NOW=1800000000L;
 static final String HASH="aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
 static final byte[] RSA=new byte[384], PQ=new byte[4627];
 static byte[] payload(String domain,String pkg,String channel,String code,String version,String size,String hash,long issued,long expires){
  return (domain+"\n"+pkg+"\n"+channel+"\n"+code+"\n"+version+"\n"+size+"\n"+hash+"\n"+issued+"\n"+expires+"\n").getBytes(StandardCharsets.US_ASCII);
 }
 static byte[] valid(){return payload(UpdateManifestV2.DOMAIN,UpdateManifestV2.PACKAGE,"alpha","23","0.3.9-alpha","12345",HASH,NOW-10,NOW+3600);}
 static final UpdateManifestV2.Verifier ACCEPT=(p,s)->true, REJECT=(p,s)->false;
 static UpdateManifestV2 verify(byte[] p,byte[] r,byte[] q,UpdateManifestV2.Verifier a,UpdateManifestV2.Verifier b,int installed,int high) throws Exception{
  return UpdateManifestV2.verify(p,r,q,a,b,NOW,installed,high);
 }
 interface Case { void run() throws Exception; }
 static int passed=0;
 static void denied(Case c) throws Exception {try{c.run();}catch(SecurityException expected){passed++;return;}throw new AssertionError("Should reject");}
 static void check(boolean ok){if(!ok)throw new AssertionError("Unexpected result");passed++;}
 static void invalid(byte[] p) throws Exception {denied(()->verify(p,RSA,PQ,ACCEPT,ACCEPT,22,22));}
 public static void main(String[] args) throws Exception{
  byte[] v=valid();
  UpdateManifestV2 m=verify(v,RSA,PQ,ACCEPT,ACCEPT,22,23);
  check(m.code==23&&m.size==12345&&m.version.equals("0.3.9-alpha"));
  byte[] h=new byte[32];Arrays.fill(h,(byte)0xaa);
  check(m.matchesApk(12345,h));check(!m.matchesApk(12344,h));h[0]=0;check(!m.matchesApk(12345,h));
  denied(()->verify(v,null,PQ,ACCEPT,ACCEPT,22,22));
  denied(()->verify(v,RSA,new byte[0],ACCEPT,ACCEPT,22,22));
  denied(()->verify(v,RSA,PQ,REJECT,ACCEPT,22,22));
  denied(()->verify(v,RSA,PQ,ACCEPT,REJECT,22,22));
  denied(()->verify(v,RSA,PQ,null,ACCEPT,22,22));
  denied(()->verify(v,RSA,PQ,ACCEPT,null,22,22));
  denied(()->verify(v,RSA,PQ,ACCEPT,ACCEPT,23,23));
  denied(()->verify(v,RSA,PQ,ACCEPT,ACCEPT,22,24));
  invalid(new byte[16385]);invalid(new byte[0]);
  String text=new String(v,StandardCharsets.US_ASCII);
  invalid(text.replace("PTM-UPDATE-V2","PTM-UPDATE-V1").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace(UpdateManifestV2.PACKAGE,"other.app").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace("\nalpha\n","\nstable\n").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace("\n23\n","\n023\n").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace("0.3.9-alpha","../other").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace("12345","33554433").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace(HASH,HASH.toUpperCase(java.util.Locale.US)).getBytes(StandardCharsets.US_ASCII));
  invalid((text+"extra\n").getBytes(StandardCharsets.US_ASCII));
  invalid(text.replace("\n","\r\n").getBytes(StandardCharsets.US_ASCII));
  invalid(payload(UpdateManifestV2.DOMAIN,UpdateManifestV2.PACKAGE,"alpha","23","0.3.9-alpha","12345",HASH,NOW+1,NOW+100));
  invalid(payload(UpdateManifestV2.DOMAIN,UpdateManifestV2.PACKAGE,"alpha","23","0.3.9-alpha","12345",HASH,NOW-100,NOW));
  invalid(payload(UpdateManifestV2.DOMAIN,UpdateManifestV2.PACKAGE,"alpha","23","0.3.9-alpha","12345",HASH,NOW-1,NOW+8*86400L));
  int[] calls={0};
  verify(v,RSA,PQ,(p,s)->{calls[0]++;check(Arrays.equals(p,v));p[0]=0;return true;},(p,s)->{calls[0]++;check(Arrays.equals(p,v));return true;},22,22);
  check(calls[0]==2&&v[0]=='P');
  System.out.println(passed+" manifest policy assertions passed (mock verifiers only)");
 }
}
