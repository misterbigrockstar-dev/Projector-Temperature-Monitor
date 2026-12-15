package pro.cybernetic.projectortemperaturemonitor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Experimental schema-2 policy. Both verifiers must use independently pinned keys. */
final class UpdateManifestV2 {
 static final int MAX_PAYLOAD=16384;
 static final int MAX_APK=32*1024*1024;
 static final long MAX_LIFETIME=7*86400L;
 static final String DOMAIN="PTM-UPDATE-V2";
 static final String PACKAGE="pro.cybernetic.projectortemperaturemonitor";
 static final String CHANNEL="alpha";
 interface Verifier { boolean verify(byte[] payload,byte[] signature) throws Exception; }
 final int code,size;
 final String version,sha;
 final long issued,expires;
 private UpdateManifestV2(int c,int s,String v,String h,long i,long e){
  code=c;size=s;version=v;sha=h;issued=i;expires=e;
 }
 static UpdateManifestV2 verify(byte[] payload,byte[] rsa,byte[] pqc,
                                Verifier classical,Verifier postQuantum,
                                long now,int installed,int highWater) throws Exception {
  if(payload==null||payload.length==0||payload.length>MAX_PAYLOAD||
     rsa==null||rsa.length!=384||pqc==null||pqc.length!=4627||
     classical==null||postQuantum==null)throw new SecurityException("Invalid envelope");
  byte[] bytes=payload.clone();
  if(!classical.verify(bytes.clone(),rsa.clone())||
     !postQuantum.verify(bytes.clone(),pqc.clone()))throw new SecurityException("Signature rejected");
  // Fixed ASCII field order: no duplicate, optional, or attacker-selected algorithm fields.
  for(byte b:bytes)if(b!=10&&(b<32||b>126))throw new SecurityException("Invalid encoding");
  String[] lines=new String(bytes,StandardCharsets.US_ASCII).split("\n",-1);
  if(lines.length!=10||!DOMAIN.equals(lines[0])||!PACKAGE.equals(lines[1])||
     !CHANNEL.equals(lines[2])||!lines[9].isEmpty())throw new SecurityException("Invalid manifest");
  int code=(int)decimal(lines[3],Integer.MAX_VALUE);
  String version=lines[4];
  int size=(int)decimal(lines[5],MAX_APK);
  String sha=lines[6];
  long issued=decimal(lines[7],253402300799L);
  long expires=decimal(lines[8],253402300799L);
  if(code<=0||size<=0||version.length()>40||
     !version.matches("[0-9]+\\.[0-9]+\\.[0-9]+-alpha")||
     !sha.matches("[a-f0-9]{64}"))throw new SecurityException("Invalid fields");
  if(now<0||issued>now||expires<=now||expires<=issued||expires-issued>MAX_LIFETIME)
   throw new SecurityException("Manifest outside validity window");
  if(installed<0||highWater<0||code<=installed||code<highWater)
   throw new SecurityException("Rollback rejected");
  return new UpdateManifestV2(code,size,version,sha,issued,expires);
 }
 private static long decimal(String s,long limit){
  if(!s.matches("0|[1-9][0-9]{0,11}"))throw new SecurityException("Invalid integer");
  long n=Long.parseLong(s);
  if(n>limit)throw new SecurityException("Integer out of range");
  return n;
 }
 boolean matchesApk(long actualSize,byte[] actualHash){
  if(actualSize!=size||actualHash==null||actualHash.length!=32)return false;
  byte[] expected=new byte[32];
  for(int i=0;i<32;i++)expected[i]=(byte)Integer.parseInt(sha.substring(2*i,2*i+2),16);
  return MessageDigest.isEqual(expected,actualHash);
 }
}
