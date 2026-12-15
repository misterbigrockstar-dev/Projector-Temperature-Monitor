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
 private TextView values,status,heatStatus,adbStatus,serviceStatus,deliveryStatus;
 private Switch monitoring;
 private boolean syncingMonitoring;
 private static final UpdateWorkflow checks=new UpdateWorkflow(),downloads=new UpdateWorkflow();
 private ProgressDialog downloadProgress;
 private boolean launchChecked,resumed,launchPromptHandled;
 private Updater.Info launchCandidate;
 private AlertDialog launchPrompt;
 private void startLaunchCheck(){
  if(launchChecked||launchPromptHandled)return;
  launchChecked=true;
  new Thread(()->{
   try{
    Updater.Info next=Updater.startupCandidate(getApplicationContext());
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed()||launchPromptHandled)return;
     launchCandidate=next;maybeShowLaunchUpdate();
    });
   }catch(Exception ignored){}
  },"ptm-launch-check").start();
 }
 private void maybeShowLaunchUpdate(){
  if(!resumed||!hasWindowFocus()||isFinishing()||isDestroyed()||launchPromptHandled||updateBusy||downloads.busy()||launchCandidate==null)return;
  final Updater.Info next=launchCandidate;
  if(!Updater.mayRemind(this,next.code)){launchCandidate=null;return;}
  launchPromptHandled=true;launchCandidate=null;
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);int pad=(int)(20*getResources().getDisplayMetrics().density);list.setPadding(pad,pad/2,pad,pad/2);
  TextView installed=new TextView(this);installed.setText(getString(R.string.update_installed_version,installedVersion()));installed.setTextSize(16);list.addView(installed);
  TextView available=new TextView(this);available.setText(getString(R.string.update_target_version,next.version));available.setTextSize(16);list.addView(available);
  TextView heading=new TextView(this);heading.setText(R.string.update_changes_heading);heading.setTextSize(16);heading.setTypeface(null,android.graphics.Typeface.BOLD);heading.setPadding(0,pad/2,0,0);list.addView(heading);
  ScrollView scroll=new ScrollView(this);scroll.setFocusable(true);
  TextView notes=new TextView(this);notes.setText(next.notes.trim().isEmpty()?getString(R.string.update_changes_unavailable):next.notes);notes.setTextSize(16);
  scroll.addView(notes);
  int max=Math.max(pad*2,(int)(getResources().getDisplayMetrics().heightPixels*0.22));
  notes.measure(View.MeasureSpec.makeMeasureSpec(Math.max(pad,getResources().getDisplayMetrics().widthPixels/2-pad*2),View.MeasureSpec.AT_MOST),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
  list.addView(scroll,new LinearLayout.LayoutParams(-1,Math.min(max,notes.getMeasuredHeight()+pad)));

  CheckBox skip=new CheckBox(this);skip.setText(R.string.ignore_update_version);skip.setChecked(false);skip.setFocusable(true);list.addView(skip);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(getString(R.string.update_available_title,next.version)).setView(list)
   .setPositiveButton(R.string.update_now,(a,b)->downloadUpdate(next))
   .setNegativeButton(R.string.update_cancel,(a,b)->{if(skip.isChecked())Updater.ignoreVersion(this,next.code);}).create();
  launchPrompt=dialog;
  dialog.setOnCancelListener(a->{if(skip.isChecked())Updater.ignoreVersion(this,next.code);});
  dialog.setOnDismissListener(a->{if(launchPrompt==dialog)launchPrompt=null;});
  dialog.setOnShowListener(a->{
   Button update=dialog.getButton(AlertDialog.BUTTON_POSITIVE),cancel=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
   update.setFocusable(true);update.requestFocus();
   skip.setId(View.generateViewId());update.setId(View.generateViewId());cancel.setId(View.generateViewId());scroll.setId(View.generateViewId());
   update.setNextFocusUpId(skip.getId());cancel.setNextFocusUpId(skip.getId());skip.setNextFocusDownId(update.getId());skip.setNextFocusUpId(scroll.getId());scroll.setNextFocusDownId(skip.getId());
  });
  dialog.show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus();
 }
 @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)maybeShowLaunchUpdate();}

 private void refreshAdb(){
  int state=-1;
  try{state=UpdateWorkflow.adbState(Settings.Global.getInt(getContentResolver(),Settings.Global.ADB_ENABLED,-1));}catch(RuntimeException ignored){}
  adbStatus.setText("ADB: "+(state<0?"--":Prefs.yes(state==1)));
 }
 private void syncMonitoring(){
  if(monitoring==null)return;
  boolean desired=Prefs.get(this).getBoolean("enabled",false);
  syncingMonitoring=true;try{if(monitoring.isChecked()!=desired)monitoring.setChecked(desired);}finally{syncingMonitoring=false;}
  textIfChanged(serviceStatus,getString(R.string.monitoring_active)+": "+Prefs.yes(MonitorService.running));
  SharedPreferences diag=DiagnosticUpload.settings(this);
  boolean consent=diag.getBoolean("consent_decided_v2",false)&&diag.getBoolean("consent",false);
  String delivery=consent?diag.getString("last_status","--"):Prefs.yes(false);
  long success=consent?diag.getLong("last_success",0):0;
  if(success>0)delivery+=" | "+java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT,Prefs.locale()).format(new java.util.Date(success));
  textIfChanged(deliveryStatus,getString(R.string.diagnostic_delivery)+": "+delivery);
 }
 private void textIfChanged(TextView v,String text){if(!android.text.TextUtils.equals(v.getText(),text))v.setText(text);}

 private final Runnable tick=new Runnable(){public void run(){syncMonitoring();textIfChanged(values,PanelText.display(MonitorService.reading,Prefs.languageCode())+(MonitorService.thermal.isEmpty()?"":"\n"+MonitorService.thermal));textIfChanged(status,PanelText.display(MonitorService.status,Prefs.languageCode())+Prefs.tr(" | Overlay: "," | Поверх окон: ")+Prefs.yes(Settings.canDrawOverlays(MainActivity.this))+Prefs.tr(" | Usage: "," | Статистика: ")+Prefs.yes(Foreground.allowed(MainActivity.this))+Prefs.tr(" | Widgets: "," | Виджеты: ")+TemperatureWidget.count(MainActivity.this));HeatWarnings.Display heat=HeatWarnings.display(MainActivity.this,MonitorService.heatAlerts);textIfChanged(heatStatus,heat.text);if(heatStatus.getCurrentTextColor()!=heat.color)heatStatus.setTextColor(heat.color);int visibility=heat.text.isEmpty()?View.GONE:View.VISIBLE;if(heatStatus.getVisibility()!=visibility)heatStatus.setVisibility(visibility);ui.postDelayed(this,2000);}};
 private Button button(LinearLayout l,String text,Runnable action){Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->action.run());l.addView(b);return b;}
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
  String[] names=WidgetPosition.labels(Prefs.languageCode());
  int selected=WidgetPosition.clamp(Prefs.get(this).getInt("position",8));
  LinearLayout grid=new LinearLayout(this);grid.setOrientation(1);grid.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  int pad=(int)(12*getResources().getDisplayMetrics().density+.5f);grid.setPadding(pad,pad,pad,pad);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Prefs.tr("Widget position","Позиция виджета")).setView(grid).setNegativeButton(R.string.position_cancel,null).create();
  Button[] cells=new Button[9];
  String[] arrows={"\u2196","\u2191","\u2197","\u2190","\u2022","\u2192","\u2199","\u2193","\u2198"};
  for(int row=0;row<3;row++){
   LinearLayout line=new LinearLayout(this);line.setOrientation(0);grid.addView(line,new LinearLayout.LayoutParams(-1,-2));
   for(int col=0;col<3;col++){
    final int pos=row*3+col;Button cell=new Button(this);cells[pos]=cell;cell.setId(View.generateViewId());
    cell.setText((pos==selected?"\u2713 ":"")+arrows[pos]+"\n"+names[pos]);cell.setContentDescription(names[pos]);cell.setAllCaps(false);cell.setTextSize(14);cell.setMinHeight(pad*6);cell.setFocusable(true);
    line.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
    cell.setOnClickListener(v->{Prefs.get(this).edit().putInt("position",pos).apply();dialog.dismiss();});
   }
  }
  for(int i=0;i<9;i++){
   Button cell=cells[i];cell.setNextFocusLeftId(cells[WidgetPosition.move(i,0,-1)].getId());cell.setNextFocusRightId(cells[WidgetPosition.move(i,0,1)].getId());
   cell.setNextFocusUpId(cells[WidgetPosition.move(i,-1,0)].getId());cell.setNextFocusDownId(cells[WidgetPosition.move(i,1,0)].getId());
  }
  dialog.show();
  int width=Math.min(getResources().getDisplayMetrics().widthPixels-pad*4,pad*50);
  dialog.getWindow().setLayout(width,-2);cells[selected].requestFocus();
 }
 private void privacy(boolean initial){
  String message=Prefs.tr("Help improve PTM by sharing optional diagnostic reports with the app developer? Reports contain device model, Android and app versions, permission flags and error counts. No serial numbers, viewing history or temperature history. The HTTPS server necessarily sees the connection IP. You may decline and use all features. You can change your choice in Privacy.","Помогите улучшить PTM: разрешить отправку обезличенных диагностических данных разработчику приложения? Передаются модель устройства, версии Android и приложения, состояние разрешений и счётчики ошибок. Серийные номера, история просмотра и температур не передаются. Сервер HTTPS видит IP подключения. Отказ не ограничивает функции. Согласие можно изменить в разделе конфиденциальности.");
  message+="\n\n"+getString(R.string.missing_language_privacy);
  AlertDialog consentDialog=new AlertDialog.Builder(this).setTitle(Prefs.tr("Optional diagnostics","Добровольная диагностика")).setMessage(message)
   .setPositiveButton(Prefs.tr("Allow","Разрешить"),(x,y)->setConsent(true))
   .setNegativeButton(Prefs.tr("Decline","Отказаться"),(x,y)->setConsent(false))
   .setCancelable(!initial).create();
  if(initial)consentDialog.setOnDismissListener(x->{if(!isFinishing()&&!isDestroyed()){if(getIntent().getBooleanExtra("show_updates",false))updates();else startLaunchCheck();}});
  consentDialog.show();
 }
 private void setConsent(boolean consent){
  DiagnosticUpload.configure(this,consent,DiagnosticUpload.DEFAULT_ENDPOINT);
  if(consent)new Thread(()->DiagnosticUpload.sendIfChanged(getApplicationContext()),"ptm-report").start();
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
  launchPromptHandled=true;launchCandidate=null;
  updateBusy=true;
  android.content.SharedPreferences p=Updater.prefs(this);
  boolean auto=p.getBoolean("auto",true);
  String history=p.getString("last_update",Prefs.tr("No update recorded","Обновлений пока нет"));
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);list.setPadding(24,12,24,12);
  CheckBox automatic=new CheckBox(this);automatic.setText(Prefs.tr("Check daily","Проверять ежедневно"));automatic.setChecked(auto);
  automatic.setOnCheckedChangeListener((v,on)->p.edit().putBoolean("auto",on).apply());list.addView(automatic);
  TextView current=new TextView(this);current.setText(versionLabel());current.setTextSize(18);list.addView(current);
  TextView info=new TextView(this);info.setText(history+"\n"+p.getString("status",""));list.addView(info);
  Button checkNow=button(list,Prefs.tr("Check now","Проверить сейчас"),()->{});
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(Prefs.tr("PTM updates","Обновления PTM")).setView(list).setPositiveButton(android.R.string.ok,null).create();
  checkNow.setOnClickListener(v->{
   if(!checks.begin())return;
   checkNow.setEnabled(false);
   info.setText(Prefs.tr("Checking...","Проверка…"));
   new Thread(()->{
    try{Updater.Info next=Updater.check(getApplicationContext(),true);
     runOnUiThread(()->{
      if(isFinishing()||isDestroyed()||!dialog.isShowing())return;
      if(next==null){info.setText(Prefs.tr("Latest version installed","Установлена последняя версия"));return;}
      info.setText(next.version+"\n"+next.notes);
      new AlertDialog.Builder(this).setTitle(next.version).setMessage(next.notes)
       .setPositiveButton(Prefs.tr("Download and install","Скачать и установить"),(a,b)->downloadUpdate(next)).setNegativeButton(android.R.string.cancel,null).show();
     });
    }catch(Exception e){runOnUiThread(()->{if(dialog.isShowing())info.setText(Prefs.tr("Update check failed: ","Ошибка проверки обновлений: ")+e.getClass().getSimpleName());});}finally{checks.end();runOnUiThread(()->{if(dialog.isShowing())checkNow.setEnabled(true);});}
   },"ptm-check").start();
  });
  checkNow.setFocusable(true);
  dialog.setOnShowListener(v->checkNow.requestFocus());
  dialog.setOnDismissListener(v->updateBusy=false);dialog.show();
  checkNow.requestFocus();
 }
 private void downloadUpdate(Updater.Info next){
  if(android.os.Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(this).setMessage(Prefs.tr("Allow installation from PTM, then check for updates again.","Разрешите установку из PTM, затем повторите проверку."))
    .setPositiveButton(android.R.string.ok,(a,b)->settings(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName()))))
    .setNegativeButton(android.R.string.cancel,null).show();return;
  }
  if(!downloads.begin())return;
  final String downloading=Prefs.tr("Downloading update...","Загрузка обновления…");
  final ProgressDialog progress=new ProgressDialog(this);downloadProgress=progress;
  progress.setMessage(downloading);progress.setIndeterminate(true);progress.setCancelable(false);progress.show();
  new Thread(()->{
   try{
    Updater.download(getApplicationContext(),next,pct->runOnUiThread(()->{if(progress.isShowing())progress.setMessage(downloading+(pct<0?"":" "+pct+"%"));}));
    Intent installer=UpdateInstaller.prepare(getApplicationContext(),next);
    runOnUiThread(()->{
     finishDownload(progress);
     if(isFinishing()||isDestroyed())return;
     try{startActivity(installer);}
     catch(RuntimeException e){Toast.makeText(this,Prefs.tr("Installer unavailable","Системный установщик недоступен"),Toast.LENGTH_LONG).show();}
    });
   }catch(Exception e){runOnUiThread(()->{finishDownload(progress);if(!isFinishing()&&!isDestroyed())Toast.makeText(this,Prefs.tr("Update failed: ","Ошибка обновления: ")+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();});}
  },"ptm-download").start();
 }
 private void finishDownload(ProgressDialog progress){downloads.end();if(progress.isShowing())progress.dismiss();if(downloadProgress==progress)downloadProgress=null;}
 @Override protected void onDestroy(){launchCandidate=null;launchPromptHandled=true;if(launchPrompt!=null&&launchPrompt.isShowing())launchPrompt.dismiss();if(downloadProgress!=null&&downloadProgress.isShowing())downloadProgress.dismiss();super.onDestroy();}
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
  adbStatus=new TextView(this);adbStatus.setTextSize(14);l.addView(adbStatus);refreshAdb();
  monitoring=new Switch(this);monitoring.setText(R.string.monitoring_switch);monitoring.setTextSize(20);monitoring.setFocusable(true);monitoring.setShowText(false);
  monitoring.setChecked(Prefs.get(this).getBoolean("enabled",false));l.addView(monitoring);
  serviceStatus=new TextView(this);serviceStatus.setTextSize(14);l.addView(serviceStatus);
  monitoring.setOnCheckedChangeListener((v,checked)->{if(syncingMonitoring)return;if(checked)start();else{Prefs.get(this).edit().putBoolean("enabled",false).apply();stopService(new Intent(this,MonitorService.class));}});
  button(l,Prefs.tr("Appearance / Icon theme","Оформление / Тема иконки"),()->chooseIcon());
  button(l,Prefs.tr("Widget position","Позиция виджета"),()->choosePosition());
  button(l,Prefs.tr("Widget appearance","Оформление виджета"),()->WidgetStyle.show(this));
  button(l,Prefs.tr("Temperature history","История температур"),()->HistoryPanel.show(this));
  button(l,Prefs.tr("Export temperature CSV","Экспорт температур CSV"),()->exportHistory());
  button(l,Prefs.tr("Detected sensors","Обнаруженные датчики"),()->new AlertDialog.Builder(this).setTitle(Prefs.tr("Sensors","Датчики")).setMessage(sensorDetails(MonitorService.snapshot)).setPositiveButton(android.R.string.ok,null).show());
  button(l,getString(R.string.heat_settings),()->HeatWarnings.settings(this,MonitorService.snapshot));
  button(l,Prefs.tr("PTM updates","Обновления PTM"),()->updates());
  button(l,Prefs.tr("Privacy","Конфиденциальность"),()->privacy(false));
  deliveryStatus=new TextView(this);deliveryStatus.setTextSize(14);l.addView(deliveryStatus);
  button(l,Prefs.tr("Allow overlay","Разрешить показ поверх приложений"),()->settings(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
  button(l,Prefs.tr("Allow usage access (desktop detection)","Разрешить доступ к статистике (рабочий стол)"),()->settings(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
  CheckBox root=new CheckBox(this);root.setText(Prefs.tr("Allow root for fixed read-only sensor paths","Разрешить root для чтения известных датчиков"));root.setChecked(Prefs.get(this).getBoolean("root",false));root.setOnCheckedChangeListener((v,checked)->Prefs.get(this).edit().putBoolean("root",checked).apply());root.setEnabled(DeviceProfile.current() instanceof JmgoX3);l.addView(root);
  RadioGroup modes=new RadioGroup(this);String[] names=Prefs.ru()?new String[]{"Только рабочий стол","Во всех приложениях (по выбору)","Только приложение / виджет лаунчера","Панель скрыта"}:Prefs.translateArray(new String[]{"Desktop only","All apps (explicit opt-in)","App / launcher widget only","Panel hidden"});
  for(int i=0;i<names.length;i++){RadioButton r=new RadioButton(this);r.setId(100+i);r.setText(names[i]);modes.addView(r);}
  modes.check(100+Prefs.get(this).getInt("mode",0));modes.setOnCheckedChangeListener((g,id)->Prefs.get(this).edit().putInt("mode",id-100).apply());l.addView(modes);
  TextView disclaimer=new TextView(this);disclaimer.setText(Prefs.tr("Unavailable data: --. T1/T2 locations and fan speed units are unverified. PWM is duty cycle, not RPM. PTM only reads sensor data. Use the launcher widget menu if supported.","-- означает отсутствие данных. Расположение T1/T2 и единицы скорости вентилятора не подтверждены. PWM — коэффициент заполнения, а не обороты. PTM только считывает данные. Виджет можно добавить через меню лаунчера, если оно поддерживается."));l.addView(disclaimer);
  if(DiagnosticUpload.needsConsent(this))ui.post(()->privacy(true));
  else if(getIntent().getBooleanExtra("show_updates",false))ui.post(()->updates());
  else startLaunchCheck();
 }
 @Override protected void onResume(){super.onResume();resumed=true;DiagnosticUpload.requestLocaleReport(getApplicationContext());refreshAdb();syncMonitoring();if(Prefs.get(this).getBoolean("enabled",false)&&!MonitorService.running)try{start();}catch(RuntimeException e){Diagnostics.record(this,"boot",e);}ui.removeCallbacks(tick);ui.post(tick);}
 @Override protected void onPause(){resumed=false;ui.removeCallbacks(tick);super.onPause();}
}
