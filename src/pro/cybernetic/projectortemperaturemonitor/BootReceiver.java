package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import android.os.Build;
public class BootReceiver extends BroadcastReceiver{
 @Override public void onReceive(Context c,Intent i){
  if((Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())||Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))&&Prefs.get(c).getBoolean("enabled",false)){
   android.util.Log.i("PTM","Starting monitoring service after "+i.getAction());
   Intent s=new Intent(c,MonitorService.class);
   try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s);else c.startService(s);}catch(RuntimeException e){Diagnostics.record(c,"boot",e);}
  }
 }
}
