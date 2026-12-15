package pro.cybernetic.projectortemperaturemonitor;
import android.content.SharedPreferences;
import java.io.IOException;

/** Experimental single-process adapter. Use one instance, private preferences excluded from backups. */
final class PreferenceUpdateStateStore implements VerifiedUpdateGate.Store {
 static final String KEY="verified_update_state_v1";
 private final SharedPreferences preferences;
 private boolean failed;
 PreferenceUpdateStateStore(SharedPreferences preferences){
  if(preferences==null)throw new IllegalArgumentException("Missing preferences");
  this.preferences=preferences;
 }
 private void ready()throws IOException{if(failed)throw new IOException("Update state unavailable");}
 public synchronized VerifiedUpdateGate.State read()throws IOException{
  ready();
  try{
   if(!preferences.contains(KEY))return null;
   return UpdateStateCodec.decode(preferences.getString(KEY,null));
  }catch(IOException|RuntimeException e){
   failed=true;throw new IOException("Cannot read update state",e);
  }
 }
 public synchronized void commit(VerifiedUpdateGate.State next)throws IOException{
  ready();
  try{
   String record=UpdateStateCodec.encode(next);
   if(!preferences.edit().putString(KEY,record).commit()||
      !record.equals(preferences.getString(KEY,null)))throw new IOException("State commit failed");
  }catch(IOException|RuntimeException e){
   failed=true;throw new IOException("Cannot persist update state",e);
  }
 }
}
