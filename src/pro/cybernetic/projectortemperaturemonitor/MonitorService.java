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
 static volatile String status="Stopped";
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
 private final ScheduledExecutorService uploadWorker=Executors.newSingleThreadScheduledExecutor();
 private boolean missingPreviously=false;
 private final Foreground foreground=new Foreground();
 private final Telemetry telemetry=new Telemetry();
 private WindowManager wm;
 private View panel;
 private int panelPosition=-1;
 private boolean dreaming=false;
 private final BroadcastReceiver screen=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
  String a=i.getAction();
  if(Intent.ACTION_DREAMING_STARTED.equals(a))dreaming=true;
  if(Intent.ACTION_DREAMING_STOPPED.equals(a))dreaming=false;
  foreground.clear();hide();
 }};
 private final Runnable tick=new Runnable(){public void run(){try{updatePanel();}catch(RuntimeException e){hide();if(!"Panel error".equals(status))Diagnostics.record(MonitorService.this,"panel",e);status="Panel error";}ui.postDelayed(this,1000);}};
 @Override public void onCreate(){
  super.onCreate();Diagnostics.record(this,"service_start",null);wm=(WindowManager)getSystemService(WINDOW_SERVICE);
  IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_DREAMING_STARTED);f.addAction(Intent.ACTION_DREAMING_STOPPED);registerReceiver(screen,f);
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("ptm","PTM",NotificationManager.IMPORTANCE_LOW));
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"ptm"):new Notification.Builder(this);
  PendingIntent pi=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  startForeground(23,b.setSmallIcon(R.drawable.ptm_notification).setContentTitle(getString(R.string.app_name)).setContentText("Read-only monitoring").setOngoing(true).setContentIntent(pi).build());
  worker.scheduleWithFixedDelay(()->{try{reading=telemetry.sample(Prefs.get(this).getBoolean("root",false));boolean missing=reading.contains("--");if(missing&&!missingPreviously)Diagnostics.record(this,"missing_sensor",null);missingPreviously=missing;}catch(Exception e){if(!"Measurements unavailable".equals(reading))Diagnostics.record(this,"sampling",e);reading="Measurements unavailable";} ui.post(()->{try{TemperatureWidget.refresh(this,reading);}catch(RuntimeException e){Diagnostics.record(this,"widget",e);}});},0,5,TimeUnit.SECONDS);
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
  if(panel!=null&&panelPosition!=position)hide();
  if(panel==null){
   panel=LayoutInflater.from(this).inflate(R.layout.temperature_widget,null);
   int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
   WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-2,-2,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
   int[] vertical={Gravity.TOP,Gravity.CENTER_VERTICAL,Gravity.BOTTOM};int[] horizontal={Gravity.LEFT,Gravity.CENTER_HORIZONTAL,Gravity.RIGHT};
   lp.gravity=vertical[position/3]|horizontal[position%3];
   lp.x=position%3==1?0:24;lp.y=position/3==1?0:24;wm.addView(panel,lp);panelPosition=position;
  }
  String[] rows=PanelText.lines(reading,Prefs.ru());
  int[] ids={R.id.widget_reading,R.id.widget_fan1,R.id.widget_fan2};
  for(int j=0;j<ids.length;j++)((TextView)panel.findViewById(ids[j])).setText(rows[j]);
  panel.findViewById(R.id.fan1_row).setVisibility(rows[1].isEmpty()?View.GONE:View.VISIBLE);
  panel.findViewById(R.id.fan2_row).setVisibility(rows[2].isEmpty()?View.GONE:View.VISIBLE);
  status="Panel visible";
 }
 @Override public IBinder onBind(Intent i){return null;}
 @Override public void onDestroy(){ui.removeCallbacks(tick);worker.shutdownNow();uploadWorker.shutdownNow();hide();unregisterReceiver(screen);status="Stopped";try{TemperatureWidget.refresh(this,"Monitoring stopped. Open PTM.");}catch(RuntimeException ignored){}stopForeground(true);super.onDestroy();}
}
