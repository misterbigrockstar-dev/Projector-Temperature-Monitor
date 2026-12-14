package pro.cybernetic.projectortemperaturemonitor;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.os.Build;
import android.widget.RemoteViews;
public final class TemperatureWidget extends AppWidgetProvider {
 static int count(Context c){return ids(c).length;}
 private static int[] ids(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,TemperatureWidget.class));}
 static void refresh(Context c,String reading){update(c,AppWidgetManager.getInstance(c),ids(c),reading);}
 private static void update(Context c,AppWidgetManager manager,int[] ids,String reading){
  if(ids.length==0)return;
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.temperature_widget);
  String[] rows=PanelText.lines(reading,Prefs.ru());
  v.setTextViewText(R.id.widget_reading,rows[0]);
  v.setTextViewText(R.id.widget_fan1,rows[1]);
  v.setTextViewText(R.id.widget_fan2,rows[2]);
  v.setViewVisibility(R.id.fan1_row,rows[1].isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
  v.setViewVisibility(R.id.fan2_row,rows[2].isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
  v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,1,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  manager.updateAppWidget(ids,v);
 }
 @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
  update(c,manager,ids,Prefs.get(c).getBoolean("enabled",false)?MonitorService.reading:Prefs.tr("Monitoring stopped. Open PTM.","Monitoring stopped. Open PTM."));
  if(Prefs.get(c).getBoolean("enabled",false)){
   Intent i=new Intent(c,MonitorService.class);
   try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);}catch(RuntimeException ignored){}
  }
 }
}
