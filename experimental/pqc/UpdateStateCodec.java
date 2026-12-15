package pro.cybernetic.projectortemperaturemonitor;
import java.io.IOException;

/** Canonical bounded record for trusted app-private update state; not a signature. */
final class UpdateStateCodec {
 private static final String HEADER="PTM-STATE-1";
 static String encode(VerifiedUpdateGate.State s){
  if(s==null)throw new IllegalArgumentException("Missing state");
  return HEADER+"\n"+s.code+"\n"+s.size+"\n"+s.version+"\n"+s.sha+"\n"+s.manifestSha+"\n"+s.issued+"\n"+s.lastSeen+"\n";
 }
 static VerifiedUpdateGate.State decode(String record)throws IOException{
  if(record==null||record.length()>512)throw new IOException("Missing or oversized state");
  try{
   String[] f=record.split("\n",-1);
   if(f.length!=9||!HEADER.equals(f[0])||!f[8].isEmpty())throw new IllegalArgumentException("State format");
   VerifiedUpdateGate.State s=new VerifiedUpdateGate.State(Integer.parseInt(f[1]),Integer.parseInt(f[2]),f[3],f[4],f[5],Long.parseLong(f[6]),Long.parseLong(f[7]));
   if(!encode(s).equals(record))throw new IllegalArgumentException("Noncanonical state");
   return s;
  }catch(IllegalArgumentException ex){throw new IOException("Invalid update state",ex);}
 }
}
