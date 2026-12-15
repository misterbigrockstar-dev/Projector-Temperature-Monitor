package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
public class MonitorService extends Service {
 static volatile String reading="Waiting for measurements";
 static volatile SensorSnapshot snapshot=new SensorSnapshot("Waiting",java.util.Collections.emptyMap());
 private long lastHistory=-60000;
 static volatile String status="Stopped";
 static volatile String thermal="";
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
 private final ScheduledExecutorService uploadWorker=Executors.newSingleThreadScheduledExecutor();
 private final Foreground foreground=new Foreground();
 private final Telemetry telemetry=new Telemetry();
 private final HeatWarnings heatWarnings=new HeatWarnings();
 static volatile java.util.List<HeatAlarm.Reading> heatAlerts=java.util.Collections.emptyList();
 private WindowManager wm;
 private View panel;
 private int panelPosition=-1,panelMargin=-1;
 private String panelStyle="";
 private boolean dreaming=false;
 private final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  String a=i.getAction();
  if(Intent.ACTION_DREAMING_STARTED.equals(a))dreaming=true;
  if(Intent.ACTION_DREAMING_STOPPED.equals(a))dreaming=false;
  foreground.clear();hide();
 }};
 private final Runnable tick=new Runnable(){public void run(){try{heatAlerts=heatWarnings.tick(MonitorService.this,snapshot,SystemClock.elapsedRealtime());if(heatWarnings.changed)TemperatureWidget.refresh(MonitorService.this,reading);updatePanel();}catch(RuntimeException e){hide();if(!"Panel error".equals(status))Diagnostics.record(MonitorService.this,"panel",e);status="Panel error";}ui.postDelayed(this,1000);}};
 @Override public void onCreate(){
  super.onCreate();wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_DREAMING_STARTED);f.addAction(Intent.ACTION_DREAMING_STOPPED);registerReceiver(screen,f);
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("ptm","PTM",NotificationManager.IMPORTANCE_LOW));
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"ptm"):new Notification.Builder(this);
  PendingIntent pi=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  startForeground(23,b.setSmallIcon(R.drawable.ptm_notification).setContentTitle(Prefs.localized(this).getString(R.string.app_name)).setContentText(Prefs.tr("Read-only monitoring","Мониторинг без изменения системы")).setOngoing(true).setContentIntent(pi).build());
  worker.scheduleWithFixedDelay(()->{try{snapshot=telemetry.sample(this,Prefs.get(this).getBoolean("root",false));reading=snapshot.text;thermal=telemetry.thermal(this);long now=android.os.SystemClock.elapsedRealtime();if(Prefs.get(this).getBoolean("history",true)&&now-lastHistory>=60000&&snapshot.freshForHistory(now)){lastHistory=now;try{HistoryStore.get(this).record(snapshot);}catch(RuntimeException e){android.util.Log.w("PTM","Local history unavailable");}}}catch(Exception e){if(!"Measurements unavailable".equals(reading))Diagnostics.record(this,"sampling",e);reading="Measurements unavailable";snapshot=new SensorSnapshot(reading,java.util.Collections.emptyMap());} ui.post(()->{try{TemperatureWidget.refresh(this,reading);}catch(RuntimeException e){Diagnostics.record(this,"widget",e);}});},0,5,TimeUnit.SECONDS);
  uploadWorker.scheduleWithFixedDelay(()->DiagnosticUpload.sendIfChanged(this),30,900,TimeUnit.SECONDS);
  uploadWorker.scheduleWithFixedDelay(()->{try{Updater.check(this,false);}catch(Exception ignored){}},60,3600,TimeUnit.SECONDS);
  ui.post(tick);
 }
 @Override public int onStartCommand(Intent i,int flags,int id){if(!Prefs.get(this).getBoolean("enabled",false)){stopSelf();return START_NOT_STICKY;}return START_STICKY;}
 private void hide(){if(panel!=null){try{wm.removeViewImmediate(panel);}catch(RuntimeException ignored){}panel=null;}}
 private void updatePanel(){
  SharedPreferences p=Prefs.get(this);int mode=p.getInt("mode",0);
  PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
  KeyguardManager key=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
  String active=foreground.current(this);
  boolean show=Prefs.get(this).getBoolean("enabled",false)&&Settings.canDrawOverlays(this)&&power.isInteractive()&&!key.isKeyguardLocked()&&!dreaming
      &&(mode==Prefs.ALL||(mode==Prefs.DESKTOP&&Foreground.isHome(this,active)));
  if(!show){hide();status="Panel hidden"+(mode==Prefs.DESKTOP&&!Foreground.allowed(this)?" (usage access required)":"");return;}
  int position=Math.max(0,Math.min(8,p.getInt("position",8)));
  int margin=(int)(WidgetStyle.margin(this)*getResources().getDisplayMetrics().density+.5f);
  if(panel!=null&&(panelPosition!=position||panelMargin!=margin))hide();
  if(panel==null){
   panel=LayoutInflater.from(this).inflate(R.layout.temperature_widget,null);
   int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
   WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-2,-2,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
   int[] vertical={Gravity.TOP,Gravity.CENTER_VERTICAL,Gravity.BOTTOM};int[] horizontal={Gravity.LEFT,Gravity.CENTER_HORIZONTAL,Gravity.RIGHT};
   lp.gravity=vertical[position/3]|horizontal[position%3];
   lp.x=position%3==1?0:margin;lp.y=position/3==1?0:margin;wm.addView(panel,lp);panelPosition=position;panelMargin=margin;panelStyle="";
  }
  String style=WidgetStyle.size(this)+":"+WidgetStyle.color(this)+":"+WidgetStyle.opacity(this);
  if(!style.equals(panelStyle)){WidgetStyle.apply(this,panel);panelStyle=style;}
  panel.setLayoutDirection(Prefs.ar()?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
  View update=panel.findViewById(R.id.widget_update);
  boolean available=Updater.updateAvailable(this);
  update.setVisibility(available?View.VISIBLE:View.GONE);
  if(available)update.setAlpha(UpdateIndicator.bright(SystemClock.elapsedRealtime())?1f:0.18f);

  String[] rows=PanelText.lines(reading,Prefs.languageCode());
  rows[0]=WidgetStyle.header(this,snapshot,rows[0]);
  int[] ids={R.id.widget_reading,R.id.widget_fan1,R.id.widget_fan2};
  for(int j=0;j<ids.length;j++)((TextView)panel.findViewById(ids[j])).setText(rows[j]);
  panel.findViewById(R.id.fan1_row).setVisibility(!WidgetStyle.fans(this)||rows[1].isEmpty()?View.GONE:View.VISIBLE);
  panel.findViewById(R.id.fan2_row).setVisibility(!WidgetStyle.fans(this)||rows[2].isEmpty()?View.GONE:View.VISIBLE);
  TextView extra=panel.findViewById(R.id.widget_extra);String more=WidgetStyle.extra(this,snapshot);if(!thermal.isEmpty())more=more.isEmpty()?thermal:thermal+"\n"+more;extra.setText(more);extra.setVisibility(more.isEmpty()?View.GONE:View.VISIBLE);
  HeatWarnings.Display heat=HeatWarnings.display(this,heatAlerts);
  TextView warning=panel.findViewById(R.id.widget_heat);
  warning.setText(heat.text);warning.setTextColor(heat.color);warning.setVisibility(heat.text.isEmpty()?View.GONE:View.VISIBLE);
  status="Panel visible";
 }
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onDestroy(){ui.removeCallbacks(tick);worker.shutdownNow();uploadWorker.shutdownNow();hide();HeatWarnings.stop(this);heatAlerts=java.util.Collections.emptyList();unregisterReceiver(screen);status="Stopped";thermal="";snapshot=new SensorSnapshot("Monitoring stopped",java.util.Collections.emptyMap());try{TemperatureWidget.refresh(this,"Monitoring stopped. Open PTM.");}catch(RuntimeException ignored){}stopForeground(true);super.onDestroy();}
}
