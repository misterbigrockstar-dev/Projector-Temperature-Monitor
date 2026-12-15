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
 private final HistorySchedule historySchedule=new HistorySchedule();
 static volatile boolean historyWriteFailed,running;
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
 private volatile boolean dreaming=false,active=false;
 private long lastSample=-1;
 private boolean interactive(){return ((PowerManager)getSystemService(POWER_SERVICE)).isInteractive()&&!dreaming;}
 private static void textIfChanged(TextView v,String text){if(!android.text.TextUtils.equals(v.getText(),text))v.setText(text);}
 private static void visibilityIfChanged(View v,int visibility){if(v.getVisibility()!=visibility)v.setVisibility(visibility);}
 private final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  String a=i.getAction();
  if(Intent.ACTION_DREAMING_STARTED.equals(a))dreaming=true;
  if(Intent.ACTION_DREAMING_STOPPED.equals(a))dreaming=false;
  foreground.clear();hide();ui.removeCallbacks(tick);ui.post(tick);
  if(Intent.ACTION_SCREEN_ON.equals(a)||Intent.ACTION_DREAMING_STOPPED.equals(a))try{worker.execute(()->sample(true));}catch(RejectedExecutionException ignored){}
 }};
 private final Runnable tick=new Runnable(){public void run(){try{heatAlerts=heatWarnings.tick(MonitorService.this,snapshot,SystemClock.elapsedRealtime());if(heatWarnings.changed)TemperatureWidget.refresh(MonitorService.this,reading);updatePanel();}catch(RuntimeException e){hide();if(!"Panel error".equals(status))Diagnostics.record(MonitorService.this,"panel",e);status="Panel error";}ui.postDelayed(this,MonitoringCadence.panelInterval(interactive(),Updater.updateAvailable(MonitorService.this),!HeatWarnings.limits(MonitorService.this).isEmpty()));}};
 @Override public void onCreate(){
  super.onCreate();reading="Waiting for measurements";thermal="";status="Waiting for measurements";wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_DREAMING_STARTED);f.addAction(Intent.ACTION_DREAMING_STOPPED);registerReceiver(screen,f);
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("ptm","PTM",NotificationManager.IMPORTANCE_LOW));
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"ptm"):new Notification.Builder(this);
  PendingIntent pi=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  startForeground(23,b.setSmallIcon(R.drawable.ptm_notification).setContentTitle(Prefs.localized(this).getString(R.string.app_name)).setContentText(Prefs.tr("Read-only monitoring","Мониторинг без изменения системы")).setOngoing(true).setContentIntent(pi).build());
  active=true;running=true;
  worker.scheduleWithFixedDelay(()->sample(false),0,5,TimeUnit.SECONDS);
  worker.scheduleWithFixedDelay(()->{try{HistoryStore.get(this).prune(false);}catch(RuntimeException e){historyWriteFailed=true;android.util.Log.w("PTM","History retention failed: "+e.getClass().getSimpleName());}},0,60,TimeUnit.SECONDS);
  uploadWorker.scheduleWithFixedDelay(()->DiagnosticUpload.sendIfChanged(this),30,900,TimeUnit.SECONDS);
  uploadWorker.scheduleWithFixedDelay(()->{try{Updater.check(this,false);}catch(Exception ignored){}},60,3600,TimeUnit.SECONDS);
  ui.post(tick);
 }
 private void sample(boolean wake){try{long start=SystemClock.elapsedRealtime();boolean warnings=!HeatWarnings.limits(this).isEmpty();if(!active||!Prefs.get(this).getBoolean("enabled",false)||worker.isShutdown()||!(wake?MonitoringCadence.wakeDue(lastSample,start):MonitoringCadence.sampleDue(lastSample,start,interactive(),warnings)))return;lastSample=start;SensorSnapshot measured=telemetry.sample(this,Prefs.get(this).getBoolean("root",false));String thermalState=telemetry.thermal(this);if(!active||Thread.currentThread().isInterrupted())return;snapshot=measured;reading=measured.text;thermal=thermalState;long now=android.os.SystemClock.elapsedRealtime();if(historySchedule.due(Prefs.get(this).getBoolean("history",true),snapshot,now)){
   try{if(HistoryStore.get(this).record(snapshot)){historySchedule.saved(snapshot,now);historyWriteFailed=false;}}
   catch(RuntimeException e){historySchedule.failed(now);historyWriteFailed=true;android.util.Log.w("PTM","Local history unavailable: "+e.getClass().getSimpleName());}
  }}catch(Exception e){if(!active||Thread.currentThread().isInterrupted())return;if(!"Measurements unavailable".equals(reading))Diagnostics.record(this,"sampling",e);reading="Measurements unavailable";snapshot=new SensorSnapshot(reading,java.util.Collections.emptyMap());} ui.post(()->{if(!active)return;try{TemperatureWidget.refresh(this,reading);}catch(RuntimeException e){Diagnostics.record(this,"widget",e);}});}
 @Override public int onStartCommand(Intent i,int flags,int id){if(!Prefs.get(this).getBoolean("enabled",false)){stopSelf();return START_NOT_STICKY;}return START_STICKY;}
 private void hide(){if(panel!=null){try{wm.removeViewImmediate(panel);}catch(RuntimeException ignored){}panel=null;}}
 private void updatePanel(){
  SharedPreferences p=Prefs.get(this);int mode=p.getInt("mode",0);
  PowerManager power=(PowerManager)getSystemService(POWER_SERVICE);
  KeyguardManager key=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
  boolean show=p.getBoolean("enabled",false)&&Settings.canDrawOverlays(this)&&power.isInteractive()&&!key.isKeyguardLocked()&&!dreaming;
  show=show&&(mode==Prefs.ALL||(mode==Prefs.DESKTOP&&Foreground.isHome(this,foreground.current(this))));
  if(!show){hide();status="Panel hidden"+(mode==Prefs.DESKTOP&&!Foreground.allowed(this)?" (usage access required)":"");return;}
  int position=WidgetPosition.clamp(p.getInt("position",8));
  int margin=(int)(WidgetStyle.margin(this)*getResources().getDisplayMetrics().density+.5f);
  if(panel!=null&&(panelPosition!=position||panelMargin!=margin))hide();
  if(panel==null){
   panel=LayoutInflater.from(Prefs.localized(this)).inflate(R.layout.temperature_widget,null);
   int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
   WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-2,-2,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
   int[] vertical={Gravity.TOP,Gravity.CENTER_VERTICAL,Gravity.BOTTOM};int[] horizontal={Gravity.LEFT,Gravity.CENTER_HORIZONTAL,Gravity.RIGHT};
   lp.gravity=vertical[position/3]|horizontal[position%3];
   lp.x=position%3==1?0:margin;lp.y=position/3==1?0:margin;wm.addView(panel,lp);panelPosition=position;panelMargin=margin;panelStyle="";
  }
  String style=WidgetStyle.size(this)+":"+WidgetStyle.color(this)+":"+WidgetStyle.opacity(this);
  if(!style.equals(panelStyle)){WidgetStyle.apply(this,panel);panelStyle=style;}
  int direction=Prefs.ar()?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR;if(panel.getLayoutDirection()!=direction)panel.setLayoutDirection(direction);
  View update=panel.findViewById(R.id.widget_update);
  boolean available=Updater.updateAvailable(this);
  visibilityIfChanged(update,available?View.VISIBLE:View.GONE);
  if(available){float alpha=UpdateIndicator.bright(SystemClock.elapsedRealtime())?1f:0.18f;if(update.getAlpha()!=alpha)update.setAlpha(alpha);}

  String[] rows=PanelText.lines(reading,Prefs.languageCode());
  rows[0]=WidgetStyle.header(this,snapshot,rows[0]);
  int[] ids={R.id.widget_reading,R.id.widget_fan1,R.id.widget_fan2};
  for(int j=0;j<ids.length;j++)textIfChanged((TextView)panel.findViewById(ids[j]),rows[j]);
  visibilityIfChanged(panel.findViewById(R.id.fan1_row),!WidgetStyle.fans(this)||rows[1].isEmpty()?View.GONE:View.VISIBLE);
  visibilityIfChanged(panel.findViewById(R.id.fan2_row),!WidgetStyle.fans(this)||rows[2].isEmpty()?View.GONE:View.VISIBLE);
  TextView extra=panel.findViewById(R.id.widget_extra);String more=WidgetStyle.extra(this,snapshot);if(!thermal.isEmpty())more=more.isEmpty()?thermal:thermal+"\n"+more;textIfChanged(extra,more);visibilityIfChanged(extra,more.isEmpty()?View.GONE:View.VISIBLE);
  HeatWarnings.Display heat=HeatWarnings.display(this,heatAlerts);
  TextView warning=panel.findViewById(R.id.widget_heat);
  textIfChanged(warning,heat.text);if(warning.getCurrentTextColor()!=heat.color)warning.setTextColor(heat.color);visibilityIfChanged(warning,heat.text.isEmpty()?View.GONE:View.VISIBLE);
  status="Panel visible";
 }
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onDestroy(){active=false;running=false;ui.removeCallbacks(tick);worker.shutdownNow();uploadWorker.shutdownNow();hide();HeatWarnings.stop(this);heatAlerts=java.util.Collections.emptyList();unregisterReceiver(screen);status="Stopped";reading="Monitoring stopped";thermal="";snapshot=new SensorSnapshot("Monitoring stopped",java.util.Collections.emptyMap());try{TemperatureWidget.refresh(this,"Monitoring stopped. Open PTM.");}catch(RuntimeException ignored){}stopForeground(true);super.onDestroy();}
}
