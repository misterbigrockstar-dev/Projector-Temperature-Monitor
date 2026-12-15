package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import android.view.*;
public class MainActivity extends Activity {
 private final Handler ui=new Handler(Looper.getMainLooper());
 private TextView values,status,heatStatus;
 private final Runnable tick=new Runnable(){public void run(){values.setText(PanelText.display(MonitorService.reading,Prefs.languageCode())+(MonitorService.thermal.isEmpty()?"":"\n"+MonitorService.thermal));status.setText(PanelText.display(MonitorService.status,Prefs.languageCode())+Prefs.tr(" | Overlay: "," | Поверх окон: ")+Prefs.yes(Settings.canDrawOverlays(MainActivity.this))+Prefs.tr(" | Usage: "," | Статистика: ")+Prefs.yes(Foreground.allowed(MainActivity.this))+Prefs.tr(" | Widgets: "," | Виджеты: ")+TemperatureWidget.count(MainActivity.this));HeatWarnings.Display heat=HeatWarnings.display(MainActivity.this,MonitorService.heatAlerts);heatStatus.setText(heat.text);heatStatus.setTextColor(heat.color);heatStatus.setVisibility(heat.text.isEmpty()?View.GONE:View.VISIBLE);ui.postDelayed(this,1000);}};
 private void button(LinearLayout l,String text,Runnable action){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->action.run());l.addView(b);}
 private void chooseIcon(){
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);list.setPadding(20,8,20,8);
  RadioGroup options=new RadioGroup(this);options.setOrientation(1);
  ImageView preview=new ImageView(this);preview.setImageResource(IconTheme.ICONS[IconTheme.current(this)]);
  preview.setContentDescription(Prefs.tr("Icon preview","Предпросмотр"));
  int size=(int)(96*getResources().getDisplayMetrics().density);list.addView(preview,new LinearLayout.LayoutParams(size,size));
  String[] names=IconTheme.names();
  for(int j=0;j<names.length;j++){RadioButton choice=new RadioButton(this);choice.setId(200+j);choice.setText(names[j]);options.addView(choice);}
  options.check(200+IconTheme.current(this));
  options.setOnCheckedChangeListener((g,id)->{if(id>=200&&id<204)preview.setImageResource(IconTheme.ICONS[id-200]);});
  list.addView(options);
  new AlertDialog.Builder(this).setTitle(Prefs.tr("Icon theme","Тема иконки")).setView(list)
  .setPositiveButton(Prefs.tr("Apply","Применить"),(dialog,which)->{
   int selected=options.getCheckedRadioButtonId()-200;if(selected<0||selected>=4)return;
   try{IconTheme.apply(this,selected);Toast.makeText(this,Prefs.tr("Icon applied. Launcher may refresh later.","Иконка изменена. Лаунчер может обновить её позже."),Toast.LENGTH_LONG).show();}
   catch(RuntimeException e){Diagnostics.record(this,"icon",e);Toast.makeText(this,Prefs.tr("Icon change unavailable","Не удалось изменить иконку"),Toast.LENGTH_LONG).show();}
  }).setNegativeButton(android.R.string.cancel,null).show();
 }
 private void choosePosition(){
  String[] names=Prefs.ru()?new String[]{"Сверху слева","Сверху по центру","Сверху справа","Слева","По центру","Справа","Снизу слева","Снизу по центру","Снизу справа"}:Prefs.translateArray(new String[]{"Top left","Top center","Top right","Center left","Center","Center right","Bottom left","Bottom center","Bottom right"});
  final int[] selected={Math.max(0,Math.min(8,Prefs.get(this).getInt("position",8)))};
  new AlertDialog.Builder(this).setTitle(Prefs.tr("Widget position","Позиция виджета")).setSingleChoiceItems(names,selected[0],(a,b)->selected[0]=b)
   .setPositiveButton(android.R.string.ok,(a,b)->Prefs.get(this).edit().putInt("position",selected[0]).apply()).setNegativeButton(android.R.string.cancel,null).show();
 }
 private void privacy(boolean initial){
  String message=Prefs.tr("Help improve PTM by sharing optional diagnostic reports with the app developer? Reports contain device model, Android and app versions, permission flags and error counts. No serial numbers, viewing history or temperature history. The HTTPS server necessarily sees the connection IP. You may decline and use all features. You can change your choice in Privacy.","Помогите улучшить PTM: разрешить отправку обезличенных диагностических данных разработчику приложения? Передаются модель устройства, версии Android и приложения, состояние разрешений и счётчики ошибок. Серийные номера, история просмотра и температур не передаются. Сервер HTTPS видит IP подключения. Отказ не ограничивает функции. Согласие можно изменить в разделе конфиденциальности.");
  new AlertDialog.Builder(this).setTitle(Prefs.tr("Optional diagnostics","Добровольная диагностика")).setMessage(message)
   .setPositiveButton(Prefs.tr("Allow","Разрешить"),(x,y)->setConsent(true))
   .setNegativeButton(Prefs.tr("Decline","Отказаться"),(x,y)->setConsent(false))
   .setCancelable(!initial).show();
 }
 private void setConsent(boolean consent){
  DiagnosticUpload.configure(this,consent,DiagnosticUpload.DEFAULT_ENDPOINT);
  if(consent)new Thread(()->DiagnosticUpload.sendIfChanged(getApplicationContext()),"ptm-report").start();
 }
 private void chooseLanguage(){
  String[] keys={"system","ru","en","zh-CN","es","ar","pt"};String[] labels={Prefs.tr("System","Системный"),"Русский","English","\u7b80\u4f53\u4e2d\u6587","Espa\u00f1ol","\u0627\u0644\u0639\u0631\u0628\u064a\u0629","Portugu\u00eas"};
  int selected=java.util.Arrays.asList(keys).indexOf(Prefs.get(this).getString("language","system"));
  new AlertDialog.Builder(this).setTitle(Prefs.tr("Language","Язык")).setSingleChoiceItems(labels,Math.max(0,selected),(dialog,i)->{
   Prefs.language(this,keys[i]);dialog.dismiss();recreate();
  }).setNegativeButton(android.R.string.cancel,null).show();
 }
 @Override protected void attachBaseContext(Context base){super.attachBaseContext(Prefs.localized(base));}
 private String availabilityLabel(SensorAvailability.Status status){
  switch(status){
   case AVAILABLE:return Prefs.tr("Available","\u0414\u043e\u0441\u0442\u0443\u043f\u0435\u043d");
   case NOT_EXPOSED:return Prefs.tr("Interface not exposed","\u0418\u043d\u0442\u0435\u0440\u0444\u0435\u0439\u0441 \u043e\u0442\u0441\u0443\u0442\u0441\u0442\u0432\u0443\u0435\u0442");
   case ACCESS_DENIED:return Prefs.tr("Access denied","\u0414\u043e\u0441\u0442\u0443\u043f \u0437\u0430\u043f\u0440\u0435\u0449\u0451\u043d");
   case UNAVAILABLE:return Prefs.tr("Temporarily unavailable or read failed","\u0412\u0440\u0435\u043c\u0435\u043d\u043d\u043e \u043d\u0435\u0434\u043e\u0441\u0442\u0443\u043f\u0435\u043d \u0438\u043b\u0438 \u043e\u0448\u0438\u0431\u043a\u0430 \u0447\u0442\u0435\u043d\u0438\u044f");
   case INVALID:return Prefs.tr("Invalid reading","\u041d\u0435\u043a\u043e\u0440\u0440\u0435\u043a\u0442\u043d\u044b\u0435 \u0434\u0430\u043d\u043d\u044b\u0435");
   case DISABLED:return Prefs.tr("Disabled","\u041e\u0442\u043a\u043b\u044e\u0447\u0451\u043d");
   case FAULT:return Prefs.tr("Hardware fault indicated","\u041f\u0440\u0438\u0437\u043d\u0430\u043a \u043d\u0435\u0438\u0441\u043f\u0440\u0430\u0432\u043d\u043e\u0441\u0442\u0438");
   case CACHED:return Prefs.tr("Cached reading","\u0414\u0430\u043d\u043d\u044b\u0435 \u0438\u0437 \u043a\u044d\u0448\u0430");
   case NOT_SAMPLED:return Prefs.tr("Not sampled","\u041d\u0435 \u043e\u043f\u0440\u043e\u0448\u0435\u043d");
   default:return "--";
  }
 }
 private String sensorDetails(SensorSnapshot snapshot){
  String source;
  switch(snapshot.source){
   case VENDOR:source=Prefs.tr("Device profile","Профиль производителя");break;
   case SYSFS:source=Prefs.tr("Linux thermal (sysfs)","Linux thermal (sysfs)");break;
   case HWMON:source=Prefs.tr("Linux hwmon","Linux hwmon");break;
   case HAL:source=Prefs.tr("Thermal HAL (dumpsys)","Thermal HAL (dumpsys)");break;
   default:source=Prefs.tr("No accessible temperature source","Нет доступного источника температуры");
  }
  String result=Prefs.tr("Source: ","Источник: ")+source+"\n"+Prefs.tr("Available sensors: ","Доступных датчиков: ")+snapshot.temperatures.size()+"\n\n"+snapshot.inventory();
  long age=snapshot.ageMs(android.os.SystemClock.elapsedRealtime());
  if(age>=0)result+=Prefs.tr("Reading age: ","\u0412\u043e\u0437\u0440\u0430\u0441\u0442 \u0437\u0430\u043c\u0435\u0440\u0430: ")+(age/1000)+Prefs.tr(" s"," \u0441")+(snapshot.cached?Prefs.tr(" (cached)"," (\u043a\u044d\u0448)"):"")+"\n";
  if(!snapshot.vendorAvailability.isEmpty()){
   result+="\n"+Prefs.tr("Manufacturer profile:","\u041f\u0440\u043e\u0444\u0438\u043b\u044c \u043f\u0440\u043e\u0438\u0437\u0432\u043e\u0434\u0438\u0442\u0435\u043b\u044f:")+"\n";
   for(java.util.Map.Entry<String,SensorAvailability.Status> e:snapshot.vendorAvailability.entrySet())
    result+=e.getKey()+": "+availabilityLabel(e.getValue())+"\n";
  }
  return result+Prefs.tr("Physical sensors not exposed by the firmware may be unavailable.","Физические датчики, недоступные через прошивку, могут не отображаться.");
 }
 private String installedVersion(){
  try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
  catch(android.content.pm.PackageManager.NameNotFoundException e){return "--";}
 }
 private String versionLabel(){return Prefs.tr("Installed version: ","Установленная версия: ")+installedVersion();}
 private boolean updateBusy=false;
 private void updates(){
  if(updateBusy)return;
  updateBusy=true;
  android.content.SharedPreferences p=Updater.prefs(this);
  boolean auto=p.getBoolean("auto",true);
  String history=p.getString("last_update",Prefs.tr("No update recorded","Обновлений пока нет"));
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);list.setPadding(24,12,24,12);
  CheckBox automatic=new CheckBox(this);automatic.setText(Prefs.tr("Check daily","Проверять ежедневно"));automatic.setChecked(auto);
  automatic.setOnCheckedChangeListener((v,on)->p.edit().putBoolean("auto",on).apply());list.addView(automatic);
  TextView current=new TextView(this);current.setText(versionLabel());current.setTextSize(18);list.addView(current);
  TextView info=new TextView(this);info.setText(history+"\n"+p.getString("status",""));list.addView(info);
  button(list,Prefs.tr("Check now","Проверить сейчас"),()->{
   info.setText(Prefs.tr("Checking...","Проверка…"));
   new Thread(()->{
    try{Updater.Info next=Updater.check(getApplicationContext(),true);
     runOnUiThread(()->{
      if(isFinishing()||isDestroyed())return;
      if(next==null){info.setText(Prefs.tr("Latest version installed","Установлена последняя версия"));return;}
      info.setText(next.version+"\n"+next.notes);
      new AlertDialog.Builder(this).setTitle(next.version).setMessage(next.notes)
       .setPositiveButton(Prefs.tr("Download and install","Скачать и установить"),(a,b)->downloadUpdate(next)).setNegativeButton(android.R.string.cancel,null).show();
     });
    }catch(Exception e){runOnUiThread(()->info.setText(Prefs.tr("Update check failed: ","Ошибка проверки обновлений: ")+e.getClass().getSimpleName()));}
   },"ptm-check").start();
  });
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Prefs.tr("PTM updates","Обновления PTM")).setView(list).setPositiveButton(android.R.string.ok,null).create();
  dialog.setOnDismissListener(v->updateBusy=false);dialog.show();
 }
 private void downloadUpdate(Updater.Info next){
  if(android.os.Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(this).setMessage(Prefs.tr("Allow installation from PTM, then check for updates again.","Разрешите установку из PTM, затем повторите проверку."))
    .setPositiveButton(android.R.string.ok,(a,b)->settings(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName()))))
    .setNegativeButton(android.R.string.cancel,null).show();return;
  }
  Toast.makeText(this,Prefs.tr("Downloading update...","Загрузка обновления…"),Toast.LENGTH_SHORT).show();
  new Thread(()->{
   try{Updater.download(getApplicationContext(),next);
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     try{
      Intent i=new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(Uri.parse("content://"+getPackageName()+".update/apk"),"application/vnd.android.package-archive");
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(i);
     }catch(RuntimeException e){Toast.makeText(this,Prefs.tr("Installer unavailable","Системный установщик недоступен"),Toast.LENGTH_LONG).show();}
    });
   }catch(Exception e){runOnUiThread(()->Toast.makeText(this,Prefs.tr("Update failed: ","Ошибка обновления: ")+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show());}
  },"ptm-download").start();
 }
 private static final int EXPORT_HISTORY=303;
 private void exportHistory(){
  Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv").putExtra(Intent.EXTRA_TITLE,"PTM-temperatures.csv");
  try{startActivityForResult(i,EXPORT_HISTORY);}catch(ActivityNotFoundException e){Toast.makeText(this,Prefs.tr("File picker unavailable","На этой прошивке нет выбора файла"),Toast.LENGTH_LONG).show();}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=EXPORT_HISTORY||result!=RESULT_OK||data==null||data.getData()==null)return;
  Uri destination=data.getData();
  new Thread(()->{
   try(java.io.OutputStream stream=getContentResolver().openOutputStream(destination,"w")){
    if(stream==null)throw new java.io.IOException("No stream");
    try(java.io.Writer writer=new java.io.BufferedWriter(new java.io.OutputStreamWriter(stream,"UTF-8"))){HistoryStore.get(this).writeCsv(writer);}
    runOnUiThread(()->Toast.makeText(this,Prefs.tr("CSV saved","CSV сохранён"),Toast.LENGTH_LONG).show());
   }catch(Exception e){runOnUiThread(()->Toast.makeText(this,Prefs.tr("CSV export failed","Ошибка экспорта CSV"),Toast.LENGTH_LONG).show());}
  },"ptm-export").start();
 }
 private void settings(Intent i){try{startActivity(i);}catch(ActivityNotFoundException e){Toast.makeText(this,Prefs.tr("Settings screen unavailable on this firmware","Настройки недоступны на этой прошивке"),Toast.LENGTH_LONG).show();}}
 private void start(){Prefs.get(this).edit().putBoolean("enabled",true).apply();Intent s=new Intent(this,MonitorService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().getDecorView().setLayoutDirection(Prefs.ar()?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
  ScrollView sc=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,24,32,24);sc.addView(l);setContentView(sc);
  TextView title=new TextView(this);title.setText(getString(R.string.app_name));title.setTextSize(26);l.addView(title);
  TextView version=new TextView(this);version.setText(versionLabel());version.setTextSize(18);l.addView(version);
  TextView profile=new TextView(this);profile.setText(Prefs.tr("Profile: ","Профиль: ")+PanelText.display(DeviceProfile.current().name(),Prefs.languageCode()));profile.setTextSize(16);l.addView(profile);
  values=new TextView(this);values.setTextSize(24);values.setPadding(0,20,0,20);l.addView(values);
  status=new TextView(this);status.setTextSize(14);l.addView(status);
  heatStatus=new TextView(this);heatStatus.setTextSize(18);heatStatus.setVisibility(View.GONE);l.addView(heatStatus);
  button(l,Prefs.tr("Start monitoring","Запустить мониторинг"),()->start());
  button(l,Prefs.tr("Stop monitoring","Остановить мониторинг"),()->{Prefs.get(this).edit().putBoolean("enabled",false).apply();stopService(new Intent(this,MonitorService.class));});
  button(l,Prefs.tr("Appearance / Icon theme","Оформление / Тема иконки"),()->chooseIcon());
  button(l,Prefs.tr("Widget position","Позиция виджета"),()->choosePosition());
  button(l,Prefs.tr("Widget appearance","Оформление виджета"),()->WidgetStyle.show(this));
  button(l,Prefs.tr("Temperature history","История температур"),()->HistoryPanel.show(this));
  button(l,Prefs.tr("Export temperature CSV","Экспорт температур CSV"),()->exportHistory());
  button(l,Prefs.tr("Detected sensors","Обнаруженные датчики"),()->new AlertDialog.Builder(this).setTitle(Prefs.tr("Sensors","Датчики")).setMessage(sensorDetails(MonitorService.snapshot)).setPositiveButton(android.R.string.ok,null).show());
  button(l,getString(R.string.heat_settings),()->HeatWarnings.settings(this,MonitorService.snapshot));
  button(l,Prefs.tr("PTM updates","Обновления PTM"),()->updates());
  button(l,Prefs.tr("Language","Язык"),()->chooseLanguage());
  button(l,Prefs.tr("Privacy","Конфиденциальность"),()->privacy(false));
  button(l,Prefs.tr("Allow overlay","Разрешить показ поверх приложений"),()->settings(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
  button(l,Prefs.tr("Allow usage access (desktop detection)","Разрешить доступ к статистике (рабочий стол)"),()->settings(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
  CheckBox root=new CheckBox(this);root.setText(Prefs.tr("Allow root for fixed read-only sensor paths","Разрешить root для чтения известных датчиков"));root.setChecked(Prefs.get(this).getBoolean("root",false));root.setOnCheckedChangeListener((v,checked)->Prefs.get(this).edit().putBoolean("root",checked).apply());root.setEnabled(DeviceProfile.current() instanceof JmgoX3);l.addView(root);
  RadioGroup modes=new RadioGroup(this);String[] names=Prefs.ru()?new String[]{"Только рабочий стол","Во всех приложениях (по выбору)","Только приложение / виджет лаунчера","Панель скрыта"}:Prefs.translateArray(new String[]{"Desktop only","All apps (explicit opt-in)","App / launcher widget only","Panel hidden"});
  for(int i=0;i<names.length;i++){RadioButton r=new RadioButton(this);r.setId(100+i);r.setText(names[i]);modes.addView(r);}
  modes.check(100+Prefs.get(this).getInt("mode",0));modes.setOnCheckedChangeListener((g,id)->Prefs.get(this).edit().putInt("mode",id-100).apply());l.addView(modes);
  TextView disclaimer=new TextView(this);disclaimer.setText(Prefs.tr("Unavailable data: --. T1/T2 locations and fan speed units are unverified. PWM is duty cycle, not RPM. PTM only reads sensor data. Use the launcher widget menu if supported.","-- означает отсутствие данных. Расположение T1/T2 и единицы скорости вентилятора не подтверждены. PWM — коэффициент заполнения, а не обороты. PTM только считывает данные. Виджет можно добавить через меню лаунчера, если оно поддерживается."));l.addView(disclaimer);
  if(!DiagnosticUpload.settings(this).getBoolean("consent_decided_v2",false))ui.post(()->privacy(true));
  else if(getIntent().getBooleanExtra("show_updates",false))ui.post(()->updates());
  new Thread(()->{try{Updater.check(getApplicationContext(),false);}catch(Exception ignored){}},"ptm-auto-check").start();
 }
 @Override protected void onResume(){super.onResume();ui.post(tick);}
 @Override protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
}
