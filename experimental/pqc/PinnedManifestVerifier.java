package pro.cybernetic.projectortemperaturemonitor;

import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.jcajce.interfaces.MLDSAPublicKey;
import org.bouncycastle.jcajce.spec.ContextParameterSpec;
import org.bouncycastle.jcajce.spec.MLDSAParameterSpec;

/** Experimental host-side verifier. Keys MUST come from a trusted configuration. */
final class PinnedManifestVerifier {
 private final Provider bc = new BouncyCastleProvider();
 private final PublicKey rsa, pqc;
 PinnedManifestVerifier(byte[] trustedRsa, byte[] trustedPqc) throws GeneralSecurityException {
  if(trustedRsa==null||trustedRsa.length>2048||trustedPqc==null||trustedPqc.length>4096)
   throw new InvalidKeyException("Invalid trusted key size");
  rsa=KeyFactory.getInstance("RSA",bc).generatePublic(new X509EncodedKeySpec(trustedRsa));
  if(!(rsa instanceof RSAPublicKey)||((RSAPublicKey)rsa).getModulus().bitLength()!=3072)
   throw new InvalidKeyException("Expected RSA-3072");
  pqc=KeyFactory.getInstance("ML-DSA-87",bc).generatePublic(new X509EncodedKeySpec(trustedPqc));
  if(!(pqc instanceof MLDSAPublicKey)||
     !MLDSAParameterSpec.ml_dsa_87.getName().equals(((MLDSAPublicKey)pqc).getParameterSpec().getName()))
   throw new InvalidKeyException("Expected ML-DSA-87");
 }
 private boolean verify(String alg,PublicKey key,byte[] bytes,byte[] signature) throws GeneralSecurityException {
  Signature v=Signature.getInstance(alg,bc);
  v.initVerify(key);
  if("ML-DSA-87".equals(alg))v.setParameter(ContextParameterSpec.EMPTY_CONTEXT_SPEC);
  v.update(bytes);
  try{return v.verify(signature);}catch(SignatureException invalid){return false;}
 }
 UpdateManifestV2 verify(byte[] bytes,byte[] classical,byte[] quantum,long now,int installed,int highWater) throws Exception {
  return UpdateManifestV2.verify(bytes,classical,quantum,
      (p,s)->verify("SHA256withRSA",rsa,p,s),
      (p,s)->verify("ML-DSA-87",pqc,p,s),now,installed,highWater);
 }
}
