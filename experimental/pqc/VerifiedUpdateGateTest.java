package pro.cybernetic.projectortemperaturemonitor;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.jcajce.spec.ContextParameterSpec;
import org.bouncycastle.jcajce.spec.MLDSAParameterSpec;

public final class VerifiedUpdateGateTest {
 private static final long NOW=1800000000L;
 private static final Provider BC=new BouncyCastleProvider();
 private static KeyPair rsa,pqc;
 private static int passed=0;
 private static final byte[] APK={1,2,3,4,5};
 private static class Memory implements VerifiedUpdateGate.Store {
  VerifiedUpdateGate.State value; boolean fail;
  public VerifiedUpdateGate.State read(){return value;}
  public void commit(VerifiedUpdateGate.State next)throws IOException{
   if(fail)throw new IOException("Simulated storage failure");
   value=next;
  }
 }
 private static class Signed {
  final byte[] body,r,q;
  Signed(int code,String version,byte[] apk,long issued,long expiry)throws Exception{
   StringBuilder h=new StringBuilder();
   for(byte b:MessageDigest.getInstance("SHA-256").digest(apk))h.append(String.format(java.util.Locale.US,"%02x",b&255));
   body=UpdateManifestV2Test.payload(UpdateManifestV2.DOMAIN,UpdateManifestV2.PACKAGE,"alpha",
       Integer.toString(code),version,Integer.toString(apk.length),h.toString(),issued,expiry);
   r=sign("SHA256withRSA",rsa,body);q=sign("ML-DSA-87",pqc,body);
  }
  UpdateManifestV2 accept(VerifiedUpdateGate g,long time,int installed)throws Exception{
   return g.accept(body,r,q,time,installed);
  }
  UpdateManifestV2 check(VerifiedUpdateGate g,long time,int installed,byte[] apk)throws Exception{
   return g.checkApk(body,r,q,time,installed,new ByteArrayInputStream(apk));
  }
 }
 private static byte[] sign(String algorithm,KeyPair kp,byte[] body)throws Exception{
  Signature s=Signature.getInstance(algorithm,BC);s.initSign(kp.getPrivate());
  if("ML-DSA-87".equals(algorithm))s.setParameter(ContextParameterSpec.EMPTY_CONTEXT_SPEC);
  s.update(body);return s.sign();
 }
 private interface Case{void run()throws Exception;}
 private static void denied(Case c)throws Exception{
  try{c.run();}catch(SecurityException|IOException e){passed++;return;}
  throw new AssertionError("Unexpected approval");
 }
 private static void check(boolean b){if(!b)throw new AssertionError("Unexpected result");passed++;}
 public static void main(String[] args)throws Exception{
  KeyPairGenerator rg=KeyPairGenerator.getInstance("RSA",BC);rg.initialize(3072);rsa=rg.generateKeyPair();
  KeyPairGenerator qg=KeyPairGenerator.getInstance("ML-DSA-87",BC);qg.initialize(MLDSAParameterSpec.ml_dsa_87);pqc=qg.generateKeyPair();
  PinnedManifestVerifier v=new PinnedManifestVerifier(rsa.getPublic().getEncoded(),pqc.getPublic().getEncoded());
  Memory m=new Memory();VerifiedUpdateGate g=new VerifiedUpdateGate(v,m);
  Signed first=new Signed(23,"0.3.9-alpha",APK,NOW-10,NOW+3600);
  denied(()->first.check(g,NOW,22,APK));
  check(first.accept(g,NOW,22).code==23&&m.value.code==23);
  check(first.check(g,NOW+1,22,APK).code==23&&m.value.lastSeen==NOW+1);
  Signed alternateExpiry=new Signed(23,"0.3.9-alpha",APK,NOW-10,NOW+7200);
  denied(()->alternateExpiry.accept(g,NOW+2,22));
  denied(()->alternateExpiry.check(g,NOW+2,22,APK));
  check(m.value.manifestSha.length()==64);
  denied(()->first.check(g,NOW+2,22,new byte[]{1,2,3,4,6}));
  denied(()->first.check(g,NOW+2,22,new byte[]{1,2}));
  denied(()->first.check(g,NOW+2,22,new byte[]{1,2,3,4,5,6}));
  denied(()->first.check(g,NOW+3600,22,APK));
  denied(()->first.check(g,NOW,22,APK));
  denied(()->first.check(g,NOW+2,23,APK));
  Signed conflict=new Signed(23,"0.3.9-alpha",new byte[]{9},NOW+2,NOW+3600);
  denied(()->conflict.accept(g,NOW+3,22));
  Signed renamed=new Signed(23,"0.4.0-alpha",APK,NOW+2,NOW+3600);
  denied(()->renamed.accept(g,NOW+3,22));
  Signed refreshed=new Signed(23,"0.3.9-alpha",APK,NOW+2,NOW+3600);
  denied(()->refreshed.check(g,NOW+3,22,APK));
  check(refreshed.accept(g,NOW+3,22).issued==NOW+2);
  denied(()->first.accept(g,NOW+4,22));
  Signed next=new Signed(24,"0.4.0-alpha",APK,NOW+4,NOW+3600);
  m.fail=true;denied(()->next.accept(g,NOW+5,22));check(m.value.code==23);
  denied(()->refreshed.check(g,NOW+5,22,APK));
  m.fail=false;check(next.accept(g,NOW+5,22).code==24);
  VerifiedUpdateGate restarted=new VerifiedUpdateGate(v,m);
  denied(()->refreshed.accept(restarted,NOW+6,22));
  check(next.check(restarted,NOW+6,22,APK).code==24);
  System.out.println(passed+" update state and APK gate assertions passed");
 }
}
