package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
final class WidgetStyle {
 static int bound(int n,int min,int max){return Math.max(min,Math.min(max,n));}
 static int size(Context c){return bound(Prefs.get(c).getInt("font",13),10,24);}
 static int margin(Context c){return bound(Prefs.get(c).getInt("margin",12),0,64);}
 static int opacity(Context c){return bound(Prefs.get(c).getInt("opacity",90),35,100);}
 static int color(Context c){return Prefs.get(c).getBoolean("amber",false)?0xffffdc8c:0xfff1f5f9;}
 static boolean fans(Context c){return Prefs.get(c).getBoolean("show_fans",true);}
 static int background(Context c){return (Math.round(opacity(c)*255/100f)<<24)|0x161c26;}
 static java.util.List<String> values(Context c,SensorSnapshot snapshot){
  java.util.Set<String> chosen=Prefs.get(c).getStringSet("sensors",null);
  java.util.List<String> out=new java.util.ArrayList<>();
  for(java.util.Map.Entry<String,Double> e:snapshot.temperatures.entrySet()){
   if(chosen==null||chosen.contains(e.getKey()))out.add(PanelText.display(e.getKey()+" "+JmgoX3.fmt(e.getValue()," °C"),Prefs.languageCode()));
  }
  return out;
 }
 static String header(Context c,SensorSnapshot snapshot,String fallback){
  String header=fallback;
  if(Prefs.get(c).contains("sensors")){
   java.util.List<String> v=values(c,snapshot);
   if(v.isEmpty())return Prefs.tr("Selected sensors unavailable","\u0412\u044b\u0431\u0440\u0430\u043d\u043d\u044b\u0435 \u0434\u0430\u0442\u0447\u0438\u043a\u0438 \u043d\u0435\u0434\u043e\u0441\u0442\u0443\u043f\u043d\u044b");
   header=android.text.TextUtils.join("  ",v.subList(0,Math.min(3,v.size())));
  }
  long age=snapshot.ageMs(android.os.SystemClock.elapsedRealtime());
  if(!snapshot.temperatures.isEmpty()&&age>20000)return header+Prefs.tr(" [old]"," [\u0443\u0441\u0442\u0430\u0440.]");
  return snapshot.cached?header+Prefs.tr(" [cache]"," [\u043a\u044d\u0448]"):header;
 }
 static String extra(Context c,SensorSnapshot snapshot){
  if(!Prefs.get(c).getBoolean("extended",false))return "";
  java.util.List<String> v=values(c,snapshot);
  StringBuilder b=new StringBuilder();
  for(int i=3;i<Math.min(6,v.size());i++)b.append(v.get(i)).append('\n');
  if(v.size()>6)b.append("+").append(v.size()-6).append(Prefs.tr(" sensors\n"," датч.\n"));
  android.app.ActivityManager.MemoryInfo m=new android.app.ActivityManager.MemoryInfo();
  ((android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);
  if(m.totalMem>0)b.append(Prefs.tr("RAM ","ОЗУ ")).append(Math.round(100.0*(m.totalMem-m.availMem)/m.totalMem)).append("%  ");
  long mins=android.os.SystemClock.elapsedRealtime()/60000;
  b.append(Prefs.tr("Uptime ","Время работы ")).append(mins/60).append(Prefs.tr("h "," ч ")).append(mins%60).append(Prefs.tr("m"," мин"));
  return b.toString();
 }
 static void select(Activity a){
  String[] keys=MonitorService.snapshot.temperatures.keySet().toArray(new String[0]);
  if(keys.length==0){Toast.makeText(a,Prefs.tr("Start monitoring first","Сначала запустите мониторинг"),Toast.LENGTH_LONG).show();return;}
  java.util.Set<String> old=Prefs.get(a).getStringSet("sensors",null);
  boolean[] checked=new boolean[keys.length];for(int i=0;i<keys.length;i++)checked[i]=old==null||old.contains(keys[i]);
  new AlertDialog.Builder(a).setTitle(Prefs.tr("Select temperatures","Выбор температур")).setMultiChoiceItems(keys,checked,(d,i,on)->checked[i]=on)
   .setPositiveButton(android.R.string.ok,(d,w)->{
    java.util.Set<String> set=new java.util.HashSet<>();for(int i=0;i<keys.length;i++)if(checked[i])set.add(keys[i]);
    if(set.isEmpty()){Toast.makeText(a,Prefs.tr("Select at least one sensor","Выберите хотя бы один датчик"),Toast.LENGTH_LONG).show();return;}
    Prefs.get(a).edit().putStringSet("sensors",set).apply();
   }).setNeutralButton(Prefs.tr("Automatic","Автоматически"),(d,w)->Prefs.get(a).edit().remove("sensors").apply()).setNegativeButton(android.R.string.cancel,null).show();
 }
 static void apply(Context c,View view){
  GradientDrawable bg=new GradientDrawable();bg.setColor(background(c));bg.setCornerRadius(8*c.getResources().getDisplayMetrics().density);view.setBackground(bg);
  for(int id:new int[]{R.id.widget_reading,R.id.widget_fan1,R.id.widget_fan2,R.id.widget_extra}){TextView t=view.findViewById(id);t.setTextSize(size(c));t.setTextColor(color(c));}
 }
 static void show(Activity a){
  LinearLayout l=new LinearLayout(a);l.setOrientation(1);l.setPadding(20,8,20,8);
  SharedPreferences p=Prefs.get(a);
  final View preview=a.getLayoutInflater().inflate(R.layout.temperature_widget,l,false);
  ((TextView)preview.findViewById(R.id.widget_reading)).setText(PanelText.display("CPU 53.0 °C  T1 40.9 °C",Prefs.languageCode()));
  ((TextView)preview.findViewById(R.id.widget_fan1)).setText(PanelText.display("FAN 1  100 · PWM 39.2%",Prefs.languageCode()));
  preview.findViewById(R.id.fan2_row).setVisibility(View.GONE);preview.findViewById(R.id.fan1_row).setVisibility(fans(a)?View.VISIBLE:View.GONE);
  preview.findViewById(R.id.widget_extra).setVisibility(View.GONE);
  l.addView(preview);apply(a,preview);
  Button choose=new Button(a);choose.setText(Prefs.tr("Choose sensors","Выбрать датчики"));choose.setOnClickListener(v->select(a));l.addView(choose);
  slider(a,l,Prefs.tr("Font (sp)","Шрифт (sp)"),10,24,size(a),"font",preview);
  slider(a,l,Prefs.tr("Opacity (%)","Непрозрачность (%)"),35,100,opacity(a),"opacity",preview);
  slider(a,l,Prefs.tr("Margin (dp)","Отступ (dp)"),0,64,margin(a),"margin",preview);
  CheckBox fans=new CheckBox(a);fans.setText(Prefs.tr("Show fans","Показывать вентиляторы"));fans.setChecked(fans(a));fans.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("show_fans",on).apply();preview.findViewById(R.id.fan1_row).setVisibility(on?View.VISIBLE:View.GONE);});l.addView(fans);
  CheckBox extended=new CheckBox(a);extended.setText(Prefs.tr("Extended: up to 6 temperatures, RAM, uptime","Расширенный: до 6 температур, ОЗУ, время работы"));extended.setChecked(p.getBoolean("extended",false));extended.setOnCheckedChangeListener((v,on)->p.edit().putBoolean("extended",on).apply());l.addView(extended);
  CheckBox amber=new CheckBox(a);amber.setText(Prefs.tr("Amber text","Янтарный текст"));amber.setChecked(p.getBoolean("amber",false));amber.setOnCheckedChangeListener((v,on)->{p.edit().putBoolean("amber",on).apply();apply(a,preview);});l.addView(amber);
  ScrollView sc=new ScrollView(a);sc.addView(l);
  new AlertDialog.Builder(a).setTitle(Prefs.tr("Widget appearance","Оформление виджета")).setView(sc).setPositiveButton(android.R.string.ok,null).show();
 }
 private static void slider(Activity a,LinearLayout l,String name,int min,int max,int value,String key,View preview){
  TextView label=new TextView(a);label.setText(name+": "+value);l.addView(label);
  SeekBar bar=new SeekBar(a);bar.setMax(max-min);bar.setProgress(value-min);l.addView(bar);
  bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){}
   public void onProgressChanged(SeekBar s,int progress,boolean user){if(user){int n=progress+min;Prefs.get(a).edit().putInt(key,n).apply();label.setText(name+": "+n);apply(a,preview);}}
  });
 }
}
