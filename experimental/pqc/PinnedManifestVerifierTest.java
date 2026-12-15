package pro.cybernetic.projectortemperaturemonitor;
import java.security.*;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.jcajce.spec.ContextParameterSpec;
import org.bouncycastle.jcajce.spec.MLDSAParameterSpec;

public final class PinnedManifestVerifierTest {
 private static final long NOW=1800000000L;
 private static final Provider BC=new BouncyCastleProvider();
 private static KeyPair fresh(String algorithm) throws Exception {
  KeyPairGenerator generator=KeyPairGenerator.getInstance(algorithm,BC);
  if("RSA".equals(algorithm))generator.initialize(3072);
  else generator.initialize(MLDSAParameterSpec.ml_dsa_87);
  return generator.generateKeyPair();
 }
 private static byte[] testSignature(String algorithm,KeyPair pair,byte[] payload) throws Exception {
  Signature sig=Signature.getInstance(algorithm,BC);
  sig.initSign(pair.getPrivate());
  if("ML-DSA-87".equals(algorithm))sig.setParameter(ContextParameterSpec.EMPTY_CONTEXT_SPEC);
  sig.update(payload);
  return sig.sign();
 }
 private static int passed=0;
 private static void check(boolean value){if(!value)throw new AssertionError("Unexpected result");passed++;}
 private interface Case { void run() throws Exception; }
 private static void denied(Case action) throws Exception {
  try{action.run();}catch(SecurityException|GeneralSecurityException expected){passed++;return;}
  throw new AssertionError("Unexpected acceptance");
 }
 public static void main(String[] args) throws Exception {
  // All private keys are fresh, ephemeral JVM test fixtures; no files or release keystores.
  KeyPair r=fresh("RSA"),q=fresh("ML-DSA-87");
  byte[] payload=UpdateManifestV2Test.valid();
  byte[] rs=testSignature("SHA256withRSA",r,payload),qs=testSignature("ML-DSA-87",q,payload);
  check(rs.length==384&&qs.length==4627);
  PinnedManifestVerifier v=new PinnedManifestVerifier(r.getPublic().getEncoded(),q.getPublic().getEncoded());
  check(v.verify(payload,rs,qs,NOW,22,22).code==23);
  byte[] changed=payload.clone();changed[0]^=1;
  denied(()->v.verify(changed,rs,qs,NOW,22,22));
  byte[] badR=rs.clone(),badQ=qs.clone();badR[0]^=1;badQ[0]^=1;
  denied(()->v.verify(payload,badR,qs,NOW,22,22));
  denied(()->v.verify(payload,rs,badQ,NOW,22,22));
  denied(()->v.verify(payload,rs,null,NOW,22,22));
  denied(()->v.verify(payload,null,qs,NOW,22,22));
  denied(()->v.verify(payload,rs,qs,NOW+3601,22,22));
  denied(()->v.verify(payload,rs,qs,NOW,23,23));
  denied(()->v.verify(payload,rs,qs,NOW,22,24));
  KeyPair wrong=fresh("ML-DSA-87");
  byte[] wrongSignature=testSignature("ML-DSA-87",wrong,payload);
  denied(()->v.verify(payload,rs,wrongSignature,NOW,22,22));
  PinnedManifestVerifier unknown=new PinnedManifestVerifier(r.getPublic().getEncoded(),wrong.getPublic().getEncoded());
  denied(()->unknown.verify(payload,rs,qs,NOW,22,22));
  denied(()->new PinnedManifestVerifier(q.getPublic().getEncoded(),r.getPublic().getEncoded()));
  System.out.println(passed+" real dual-signature manifest assertions passed; ephemeral keys only");
 }
}
