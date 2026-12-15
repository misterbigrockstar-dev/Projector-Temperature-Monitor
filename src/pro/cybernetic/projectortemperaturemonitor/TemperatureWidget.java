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
  String[] rows=PanelText.lines(reading,Prefs.languageCode());
  boolean active=Prefs.get(c).getBoolean("enabled",false)&&reading.equals(MonitorService.snapshot.text);
  if(active)rows[0]=WidgetStyle.header(c,MonitorService.snapshot,rows[0]);
  v.setTextViewText(R.id.widget_reading,rows[0]);
  HeatWarnings.Display heat=HeatWarnings.display(c,MonitorService.heatAlerts);
  v.setTextViewText(R.id.widget_heat,heat.text);v.setTextColor(R.id.widget_heat,heat.color);
  v.setViewVisibility(R.id.widget_heat,heat.text.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);

  v.setViewVisibility(R.id.widget_update,Updater.updateAvailable(c)?android.view.View.VISIBLE:android.view.View.GONE);
  v.setOnClickPendingIntent(R.id.widget_update,PendingIntent.getActivity(c,26,new Intent(c,MainActivity.class).putExtra("show_updates",true),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));

  for(int id:new int[]{R.id.widget_reading,R.id.widget_fan1,R.id.widget_fan2,R.id.widget_extra}){
   v.setTextViewTextSize(id,android.util.TypedValue.COMPLEX_UNIT_SP,WidgetStyle.size(c));v.setTextColor(id,WidgetStyle.color(c));
  }
  String extra=active?WidgetStyle.extra(c,MonitorService.snapshot):"";if(active&&!MonitorService.thermal.isEmpty())extra=extra.isEmpty()?MonitorService.thermal:MonitorService.thermal+"\n"+extra;
  v.setTextViewText(R.id.widget_extra,extra);
  v.setViewVisibility(R.id.widget_extra,extra.isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
  v.setTextViewText(R.id.widget_fan1,rows[1]);
  v.setTextViewText(R.id.widget_fan2,rows[2]);
  v.setViewVisibility(R.id.fan1_row,!WidgetStyle.fans(c)||rows[1].isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
  v.setViewVisibility(R.id.fan2_row,!WidgetStyle.fans(c)||rows[2].isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
  v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,1,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  manager.updateAppWidget(ids,v);
 }
 @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
  update(c,manager,ids,Prefs.get(c).getBoolean("enabled",false)?MonitorService.reading:Prefs.tr("Monitoring stopped. Open PTM.","\u041c\u043e\u043d\u0438\u0442\u043e\u0440\u0438\u043d\u0433 \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u043b\u0435\u043d. \u041e\u0442\u043a\u0440\u043e\u0439\u0442\u0435 PTM."));
  if(Prefs.get(c).getBoolean("enabled",false)){
   Intent i=new Intent(c,MonitorService.class);
   try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);}catch(RuntimeException ignored){}
  }
 }
}
