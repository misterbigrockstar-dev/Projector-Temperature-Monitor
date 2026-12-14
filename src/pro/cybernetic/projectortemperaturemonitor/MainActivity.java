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
 private TextView values,status;
 private final Runnable tick=new Runnable(){public void run(){values.setText(MonitorService.reading);status.setText(MonitorService.status+" | Overlay: "+Settings.canDrawOverlays(MainActivity.this)+" | Usage: "+Foreground.allowed(MainActivity.this)+" | AppWidgets: "+TemperatureWidget.count(MainActivity.this));ui.postDelayed(this,1000);}};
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
   catch(RuntimeException e){Diagnostics.record(this,"icon",e);Toast.makeText(this,"Icon change unavailable",Toast.LENGTH_LONG).show();}
  }).setNegativeButton(android.R.string.cancel,null).show();
 }
 private void choosePosition(){
  String[] names=Prefs.ru()?new String[]{"Сверху слева","Сверху по центру","Сверху справа","Слева","По центру","Справа","Снизу слева","Снизу по центру","Снизу справа"}:new String[]{"Top left","Top center","Top right","Center left","Center","Center right","Bottom left","Bottom center","Bottom right"};
  final int[] selected={Math.max(0,Math.min(8,Prefs.get(this).getInt("position",8)))};
  new AlertDialog.Builder(this).setTitle(Prefs.tr("Widget position","Позиция виджета")).setSingleChoiceItems(names,selected[0],(a,b)->selected[0]=b)
   .setPositiveButton(android.R.string.ok,(a,b)->Prefs.get(this).edit().putInt("position",selected[0]).apply()).setNegativeButton(android.R.string.cancel,null).show();
 }
 private void diagnosticSettings(){
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);list.setPadding(20,8,20,8);
  TextView info=new TextView(this);info.setText("Optional HTTPS reports: app version, device model, Android API and error counters. The receiver can see your network IP. No serial numbers or viewing history.");list.addView(info);
  EditText address=new EditText(this);address.setSingleLine(true);address.setHint("https://...");address.setText(DiagnosticUpload.endpoint(this));list.addView(address);
  CheckBox consent=new CheckBox(this);consent.setText("Allow automatic diagnostic reports");consent.setChecked(DiagnosticUpload.settings(this).getBoolean("consent",false));list.addView(consent);
  TextView delivery=new TextView(this);long last=DiagnosticUpload.settings(this).getLong("last_success",0);delivery.setText(Prefs.tr("Last successful delivery: ","Последняя отправка: ")+(last==0?Prefs.tr("Never","Нет"):java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(last)))+" | "+DiagnosticUpload.settings(this).getString("last_status",""));list.addView(delivery);
  button(list,"Preview / share diagnostics",()->{
   String report=Diagnostics.report(this);
   new AlertDialog.Builder(this).setTitle("Diagnostics").setMessage(report).setPositiveButton("Share",(a,b)->{
    Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,report);try{startActivity(Intent.createChooser(send,"Share diagnostics"));}catch(ActivityNotFoundException e){Toast.makeText(this,"No sharing app",Toast.LENGTH_SHORT).show();}
   }).setNegativeButton(android.R.string.cancel,null).show();
  });
  button(list,"Clear local diagnostic counters",()->{Diagnostics.clear(this);Toast.makeText(this,"Cleared",Toast.LENGTH_SHORT).show();});
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Diagnostics / privacy").setView(list).setPositiveButton("Save",null).setNegativeButton(android.R.string.cancel,null).create();
  dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->{
   try{DiagnosticUpload.configure(this,consent.isChecked(),address.getText().toString().trim());if(consent.isChecked())new Thread(()->DiagnosticUpload.sendIfChanged(getApplicationContext()),"ptm-report").start();dialog.dismiss();}
   catch(IllegalArgumentException e){address.setError("Valid HTTPS address required");}
  }));dialog.show();
 }
 private boolean updateBusy=false;
 private void updates(){
  if(updateBusy)return;
  updateBusy=true;
  android.content.SharedPreferences p=Updater.prefs(this);
  boolean auto=p.getBoolean("auto",true);
  String history=p.getString("last_update",Prefs.tr("No update recorded","No update recorded"));
  LinearLayout list=new LinearLayout(this);list.setOrientation(1);list.setPadding(24,12,24,12);
  CheckBox automatic=new CheckBox(this);automatic.setText(Prefs.tr("Check daily","Check daily"));automatic.setChecked(auto);
  automatic.setOnCheckedChangeListener((v,on)->p.edit().putBoolean("auto",on).apply());list.addView(automatic);
  TextView info=new TextView(this);info.setText("0.3.0-alpha\n"+history+"\n"+p.getString("status",""));list.addView(info);
  button(list,Prefs.tr("Check now","Check now"),()->{
   info.setText("Checking...");
   new Thread(()->{
    try{Updater.Info next=Updater.check(getApplicationContext(),true);
     runOnUiThread(()->{
      if(isFinishing()||isDestroyed())return;
      if(next==null){info.setText("Latest version installed");return;}
      info.setText(next.version+"\n"+next.notes);
      new AlertDialog.Builder(this).setTitle(next.version).setMessage(next.notes)
       .setPositiveButton("Download and install",(a,b)->downloadUpdate(next)).setNegativeButton(android.R.string.cancel,null).show();
     });
    }catch(Exception e){runOnUiThread(()->info.setText("Update check failed: "+e.getClass().getSimpleName()));}
   },"ptm-check").start();
  });
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("PTM updates").setView(list).setPositiveButton(android.R.string.ok,null).create();
  dialog.setOnDismissListener(v->updateBusy=false);dialog.show();
 }
 private void downloadUpdate(Updater.Info next){
  if(android.os.Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
   new AlertDialog.Builder(this).setMessage("Allow installation from PTM, then check for updates again.")
    .setPositiveButton(android.R.string.ok,(a,b)->settings(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName()))))
    .setNegativeButton(android.R.string.cancel,null).show();return;
  }
  Toast.makeText(this,"Downloading update...",Toast.LENGTH_SHORT).show();
  new Thread(()->{
   try{Updater.download(getApplicationContext(),next);
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     try{
      Intent i=new Intent(Intent.ACTION_VIEW);
      i.setDataAndType(Uri.parse("content://"+getPackageName()+".update/apk"),"application/vnd.android.package-archive");
      i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(i);
     }catch(RuntimeException e){Toast.makeText(this,"Installer unavailable",Toast.LENGTH_LONG).show();}
    });
   }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Update failed: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show());}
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
 private void settings(Intent i){try{startActivity(i);}catch(ActivityNotFoundException e){Toast.makeText(this,"Settings screen unavailable on this firmware",Toast.LENGTH_LONG).show();}}
 private void start(){Prefs.get(this).edit().putBoolean("enabled",true).apply();Intent s=new Intent(this,MonitorService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  ScrollView sc=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(32,24,32,24);sc.addView(l);setContentView(sc);
  TextView title=new TextView(this);title.setText(getString(R.string.app_name));title.setTextSize(26);l.addView(title);
  TextView profile=new TextView(this);profile.setText("0.3.0-alpha | Profile: "+DeviceProfile.current().name());profile.setTextSize(16);l.addView(profile);
  values=new TextView(this);values.setTextSize(24);values.setPadding(0,20,0,20);l.addView(values);
  status=new TextView(this);status.setTextSize(14);l.addView(status);
  button(l,"Start monitoring",()->start());
  button(l,"Stop monitoring",()->{Prefs.get(this).edit().putBoolean("enabled",false).apply();stopService(new Intent(this,MonitorService.class));});
  button(l,Prefs.tr("Appearance / Icon theme","Оформление / Тема иконки"),()->chooseIcon());
  button(l,Prefs.tr("Widget position","Позиция виджета"),()->choosePosition());
  button(l,Prefs.tr("Widget appearance","Оформление виджета"),()->WidgetStyle.show(this));
  button(l,Prefs.tr("Temperature history","История температур"),()->HistoryPanel.show(this));
  button(l,Prefs.tr("Export temperature CSV","Экспорт температур CSV"),()->exportHistory());
  button(l,Prefs.tr("Detected sensors","Обнаруженные датчики"),()->new AlertDialog.Builder(this).setTitle(Prefs.tr("Sensors","Датчики")).setMessage(MonitorService.snapshot.temperatures.isEmpty()?Prefs.tr("No readable sensors","Нет доступных датчиков"):MonitorService.snapshot.inventory()).setPositiveButton(android.R.string.ok,null).show());
  button(l,"PTM updates",()->updates());
  button(l,"Diagnostics / privacy",()->diagnosticSettings());
  button(l,"Allow overlay",()->settings(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
  button(l,"Allow usage access (desktop detection)",()->settings(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
  CheckBox root=new CheckBox(this);root.setText("Allow root for fixed read-only sensor paths");root.setChecked(Prefs.get(this).getBoolean("root",false));root.setOnCheckedChangeListener((v,checked)->Prefs.get(this).edit().putBoolean("root",checked).apply());root.setEnabled(DeviceProfile.current() instanceof JmgoX3);l.addView(root);
  RadioGroup modes=new RadioGroup(this);String[] names={"Desktop only","All apps (explicit opt-in)","App / launcher widget only","Panel hidden"};
  for(int i=0;i<names.length;i++){RadioButton r=new RadioButton(this);r.setId(100+i);r.setText(names[i]);modes.addView(r);}
  modes.check(100+Prefs.get(this).getInt("mode",0));modes.setOnCheckedChangeListener((g,id)->Prefs.get(this).edit().putInt("mode",id-100).apply());l.addView(modes);
  TextView disclaimer=new TextView(this);disclaimer.setText("-- = unavailable. T1/T2 physical locations unknown. The number after FAN is the original Speed value; units unverified. RPM unavailable. PWM is duty cycle, not measured speed. No fan or firmware changes. Add the PTM widget using the launcher widget menu if supported. Select App / launcher widget only to avoid duplicate panels.");l.addView(disclaimer);
  if(getIntent().getBooleanExtra("show_updates",false))ui.post(()->updates());
  new Thread(()->{try{Updater.check(getApplicationContext(),false);}catch(Exception ignored){}},"ptm-auto-check").start();
 }
 @Override protected void onResume(){super.onResume();ui.post(tick);}
 @Override protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
}
