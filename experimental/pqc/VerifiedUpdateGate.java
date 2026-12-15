package pro.cybernetic.projectortemperaturemonitor;

import java.io.IOException;
import java.security.MessageDigest;
import java.io.InputStream;

/** Experimental state/installation gate. Store must commit atomically before approval. */
final class VerifiedUpdateGate {
 static final class State {
  final int code,size;
  final String version,sha,manifestSha;
  final long issued,lastSeen;
  State(int code,int size,String version,String sha,String manifestSha,long issued,long lastSeen){
   if(code<=0||size<=0||size>UpdateManifestV2.MAX_APK||version==null||
      !version.matches("[0-9]+\\.[0-9]+\\.[0-9]+-alpha")||version.length()>40||
      sha==null||!sha.matches("[a-f0-9]{64}")||manifestSha==null||!manifestSha.matches("[a-f0-9]{64}")||issued<0||lastSeen<issued||lastSeen>253402300799L)
    throw new IllegalArgumentException("Invalid update state");
   this.code=code;this.size=size;this.version=version;this.sha=sha;
   this.manifestSha=manifestSha;this.issued=issued;this.lastSeen=lastSeen;
  }
 }
 interface Store { State read() throws IOException; void commit(State next) throws IOException; }
 private final PinnedManifestVerifier verifier;
 private final Store store;
 VerifiedUpdateGate(PinnedManifestVerifier verifier,Store store){
  if(verifier==null||store==null)throw new IllegalArgumentException("Missing trust or state");
  this.verifier=verifier;this.store=store;
 }
 private static void sameRelease(State old,UpdateManifestV2 m){
  if(old.code==m.code&&(!old.sha.equals(m.sha)||old.size!=m.size||!old.version.equals(m.version)))
   throw new SecurityException("Version reused with different APK identity");
 }
 private UpdateManifestV2 verified(byte[] payload,byte[] rsa,byte[] pqc,long now,int installed,State old) throws Exception {
  if(old!=null&&now<old.lastSeen)throw new SecurityException("Clock moved backwards");
  UpdateManifestV2 m=verifier.verify(payload,rsa,pqc,now,installed,old==null?0:old.code);
  if(old!=null){
   sameRelease(old,m);
   if(m.issued<old.issued)throw new SecurityException("Older metadata");
   if(m.code==old.code&&m.issued==old.issued&&!old.manifestSha.equals(digest(payload)))throw new SecurityException("Conflicting manifest at same issue time");
  }
  return m;
 }
 private static String digest(byte[] payload) throws Exception {
  byte[] hash=MessageDigest.getInstance("SHA-256").digest(payload);
  StringBuilder out=new StringBuilder(64);
  for(byte b:hash)out.append(String.format(java.util.Locale.US,"%02x",b&255));
  return out.toString();
 }
 private static byte[] snapshot(byte[] payload){
  if(payload==null||payload.length==0||payload.length>UpdateManifestV2.MAX_PAYLOAD)
   throw new SecurityException("Invalid manifest");
  return payload.clone();
 }
 private static State state(UpdateManifestV2 m,long now,byte[] payload) throws Exception{
  return new State(m.code,m.size,m.version,m.sha,digest(payload),m.issued,now);
 }
 synchronized UpdateManifestV2 accept(byte[] payload,byte[] rsa,byte[] pqc,long now,int installed) throws Exception {
  payload=snapshot(payload);
  State old=store.read();
  UpdateManifestV2 m=verified(payload,rsa,pqc,now,installed,old);
  store.commit(state(m,now,payload));
  return m;
 }
 synchronized UpdateManifestV2 checkApk(byte[] payload,byte[] rsa,byte[] pqc,long now,int installed,InputStream apk) throws Exception {
  payload=snapshot(payload);
  State old=store.read();
  if(old==null)throw new SecurityException("No accepted release");
  UpdateManifestV2 m=verified(payload,rsa,pqc,now,installed,old);
  if(m.code!=old.code||m.issued!=old.issued||!old.manifestSha.equals(digest(payload)))throw new SecurityException("Accept current manifest first");
  MessageDigest hash=MessageDigest.getInstance("SHA-256");
  byte[] buffer=new byte[8192];long length=0;
  for(int n;(n=apk.read(buffer))!=-1;){
   if(n==0)throw new IOException("Non-progressing input");
   length+=n;
   if(length>m.size)throw new SecurityException("APK too large");
   hash.update(buffer,0,n);
  }
  if(!m.matchesApk(length,hash.digest()))throw new SecurityException("APK identity mismatch");
  store.commit(state(m,now,payload));
  return m;
 }
}
