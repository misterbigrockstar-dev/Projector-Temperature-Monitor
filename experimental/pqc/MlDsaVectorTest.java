package pro.cybernetic.projectortemperaturemonitor;
import java.nio.file.*;
import java.util.*;
import java.security.*;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.jcajce.spec.*;

public final class MlDsaVectorTest {
 public static void main(String[] args) throws Exception {
  Provider bc=new BouncyCastleProvider();
  int valid=0,invalid=0;
  KeyFactory factory=KeyFactory.getInstance("ML-DSA-87",bc);
  for(String line:Files.readAllLines(Paths.get(args[0]))){
   String[] fields=line.split("\t",-1);
   if(fields.length!=6)throw new AssertionError("Bad fixture");
   Base64.Decoder b64=Base64.getDecoder();
   byte[] key=b64.decode(fields[1]),message=b64.decode(fields[2]),context=b64.decode(fields[3]),signature=b64.decode(fields[4]);
   if(key.length!=2592||signature.length!=4627)throw new AssertionError("Unexpected lengths");
   PublicKey pub=factory.generatePublic(new MLDSAPublicKeySpec(MLDSAParameterSpec.ml_dsa_87,key));
   Signature check=Signature.getInstance("ML-DSA-87",bc);
   check.initVerify(pub);
   check.setParameter(new ContextParameterSpec(context));
   check.update(message);
   boolean actual=check.verify(signature),expected=Boolean.parseBoolean(fields[5]);
   if(actual!=expected)throw new AssertionError("NIST test "+fields[0]+" expected "+expected);
   if(actual)valid++;else invalid++;
  }
  if(valid==0||invalid==0)throw new AssertionError("Missing cases");
  System.out.println("NIST public verification vectors: "+valid+" valid, "+invalid+" invalid; all matched");
 }
}
