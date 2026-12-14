package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import android.os.Build;
import org.json.*;
final class Diagnostics {
 private static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("ptm_diagnostics",Context.MODE_PRIVATE);}
 private static final String[] EVENTS={"service_start","uncaught","panel","sampling","widget","boot","icon","missing_sensor"};
 static synchronized void record(Context c,String event,Throwable error){
  try{
   if(error==null||!isFault(event))return;
   String key="event_"+event;
   android.content.SharedPreferences p=prefs(c);
   int n=p.getInt(key,0);
   String detail=error==null?"":error.getClass().getName();
   p.edit().putInt(key,n==Integer.MAX_VALUE?n:n+1).putString("type_"+event,detail).commit();
  }catch(RuntimeException ignored){}
 }
 static boolean isFault(String event){return !event.equals("service_start")&&!event.equals("missing_sensor");}
 static synchronized String report(Context c){
  JSONObject o=new JSONObject();
  try{
   o.put("schema",1);o.put("version",c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName);
   o.put("manufacturer",Build.MANUFACTURER);o.put("model",Build.MODEL);o.put("api",Build.VERSION.SDK_INT);
   o.put("profile",DeviceProfile.current().name());
   o.put("overlay_permission",android.provider.Settings.canDrawOverlays(c));
   o.put("usage_permission",Foreground.allowed(c));
   JSONObject events=new JSONObject();
   for(String event:EVENTS){
    JSONObject e=new JSONObject();e.put("count",isFault(event)?prefs(c).getInt("event_"+event,0):0);e.put("type",isFault(event)?prefs(c).getString("type_"+event,""):"");events.put(event,e);
   }
   o.put("errors",events);
   return o.toString(2);
  }catch(Exception e){return "{}";}
 }
 static synchronized void clear(Context c){prefs(c).edit().clear().commit();}
 static void init(Context c){
  final Context app=c.getApplicationContext();
  final Thread.UncaughtExceptionHandler old=Thread.getDefaultUncaughtExceptionHandler();
  Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
   record(app,"uncaught",error);
   if(old!=null)old.uncaughtException(thread,error);else android.os.Process.killProcess(android.os.Process.myPid());
  });
 }
}
