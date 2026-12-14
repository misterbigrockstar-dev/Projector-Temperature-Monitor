package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
final class Foreground {
 private long lastTime;
 private String active="";
 static boolean allowed(Context c){
  AppOpsManager a=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);
  return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;
 }
 void clear(){lastTime=System.currentTimeMillis();active="";}
 String current(Context c){
  if(!allowed(c)){clear();return "";}
  long now=System.currentTimeMillis();
  if(lastTime>now)clear();
  long start=lastTime==0?now-3600000:Math.max(0,lastTime-1);
  try{
   UsageStatsManager manager=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
   UsageEvents events=manager.queryEvents(start,now);
   if(events==null){clear();return "";}
   UsageEvents.Event e=new UsageEvents.Event();
   while(events.hasNextEvent()){events.getNextEvent(e);
    if(e.getTimeStamp()<lastTime)continue;
    if(e.getEventType()==UsageEvents.Event.MOVE_TO_FOREGROUND){active=e.getPackageName();lastTime=e.getTimeStamp();}
    else if(e.getEventType()==UsageEvents.Event.MOVE_TO_BACKGROUND&&active.equals(e.getPackageName())){active="";lastTime=e.getTimeStamp();}
   }
   return active;
  }catch(Exception e){clear();return "";}
 }
 static boolean isHome(Context c,String pkg){
  if(pkg.isEmpty())return false;
  Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
  ResolveInfo r=c.getPackageManager().resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY);
  return r!=null&&r.activityInfo!=null&&pkg.equals(r.activityInfo.packageName)&&!pkg.equals("android");
 }
}
