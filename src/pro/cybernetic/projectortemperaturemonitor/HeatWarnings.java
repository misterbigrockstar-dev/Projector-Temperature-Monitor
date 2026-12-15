package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class HeatWarnings {
 static final int NOTICE=27;
 private final HeatAlarm alarm=new HeatAlarm();
 private String previous="";
 boolean changed;
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("ptm_heat",Context.MODE_PRIVATE);}
 static Map<String,HeatAlarm.Limit> limits(Context c){
  Map<String,HeatAlarm.Limit> out=new TreeMap<>();
  for(Map.Entry<String,?> e:prefs(c).getAll().entrySet()){
   if(!e.getKey().startsWith("heat:")||!(e.getValue() instanceof String))continue;
   HeatAlarm.Limit limit=HeatAlarm.Limit.parse((String)e.getValue());
   if(limit!=null)out.put(e.getKey(),limit);
  }
  return out;
 }
 static void settings(Activity a,SensorSnapshot snapshot){
  Map<String,HeatAlarm.Limit> saved=limits(a);
  Set<String> keys=new TreeSet<>(saved.keySet());
  if(snapshot.source!=SensorSnapshot.Source.NONE)for(String name:snapshot.temperatures.keySet())keys.add(HeatAlarm.key(snapshot.source,name));
  if(keys.isEmpty()){new AlertDialog.Builder(a).setTitle(R.string.heat_settings).setMessage(R.string.heat_no_sensors).setPositiveButton(android.R.string.ok,null).show();return;}
  String[] ids=keys.toArray(new String[0]),labels=new String[ids.length];
  for(int i=0;i<ids.length;i++){
   HeatAlarm.Limit l=saved.get(ids[i]);labels[i]=ids[i].substring(5)+(l==null?"":"  "+l.warn+" / "+l.critical+" \u00b0C");
  }
  new AlertDialog.Builder(a).setTitle(R.string.heat_settings).setItems(labels,(d,i)->edit(a,ids[i],saved.get(ids[i]))).setNegativeButton(android.R.string.cancel,null).show();
 }
 private static void edit(Activity a,String key,HeatAlarm.Limit old){
  LinearLayout layout=new LinearLayout(a);layout.setOrientation(1);layout.setPadding(20,8,20,8);
  TextView info=new TextView(a);info.setText(R.string.heat_intro);layout.addView(info);
  EditText warn=new EditText(a),critical=new EditText(a);
  for(EditText v:new EditText[]{warn,critical}){v.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);}
  warn.setHint(R.string.heat_warning_limit);critical.setHint(R.string.heat_critical_limit);
  if(old!=null){warn.setText(Double.toString(old.warn));critical.setText(Double.toString(old.critical));}
  layout.addView(warn);layout.addView(critical);
  ScrollView scroll=new ScrollView(a);scroll.addView(layout);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle(key.substring(5)).setView(scroll).setPositiveButton(R.string.heat_set,null)
   .setNeutralButton(R.string.heat_remove,(d,w)->prefs(a).edit().remove(key).apply()).setNegativeButton(android.R.string.cancel,null).create();
  dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   try{HeatAlarm.Limit l=new HeatAlarm.Limit(number(warn),number(critical));prefs(a).edit().putString(key,l.encode()).apply();dialog.dismiss();}
   catch(IllegalArgumentException ex){critical.setError(a.getString(R.string.heat_invalid));}
  }));
  dialog.show();
 }
 private static double number(EditText v){
  String raw=v.getText().toString().trim().replace(',','.').replace('\u066b','.');
  StringBuilder b=new StringBuilder();for(char c:raw.toCharArray()){int digit=Character.digit(c,10);b.append(digit>=0?(char)('0'+digit):c);}
  return Double.parseDouble(b.toString());
 }
 static final class Display {
  final String text; final int color;
  Display(String text,int color){this.text=text;this.color=color;}
 }
 static Display display(Context c,List<HeatAlarm.Reading> list){return display(c,list,true);}
 private static Display display(Context c,List<HeatAlarm.Reading> list,boolean numeric){
  if(list.isEmpty())return new Display("",0);
  Context local=Prefs.localized(c);
  StringBuilder text=new StringBuilder();boolean critical=false;
  for(HeatAlarm.Reading reading:list){
   if(text.length()>0)text.append('\n');
   int label=reading.level==HeatAlarm.CRITICAL?R.string.heat_critical:reading.level==HeatAlarm.UNKNOWN?R.string.heat_unknown:R.string.heat_warn;
   text.append(local.getString(label)).append(": ").append(reading.sensor);
   if(numeric&&reading.level!=HeatAlarm.UNKNOWN)text.append(" ").append(JmgoX3.fmt(reading.value," \u00b0C"));
   if(reading.level==HeatAlarm.CRITICAL)critical=true;
  }
  return new Display(text.toString(),critical?0xffff6666:0xffffbd59);
 }
 List<HeatAlarm.Reading> tick(Context c,SensorSnapshot snapshot,long now){
  List<HeatAlarm.Reading> list=alarm.evaluate(snapshot,limits(c),now);
  StringBuilder signature=new StringBuilder();for(HeatAlarm.Reading v:list)signature.append(v.level).append(':').append(v.sensor).append(';');
  String next=signature.toString();
  changed=!next.equals(previous);
  if(changed){
   previous=next;
   try{
    NotificationManager manager=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
    if(list.isEmpty())manager.cancel(NOTICE);
    else{
     Context local=Prefs.localized(c);
     if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(new NotificationChannel("ptm_heat",local.getString(R.string.heat_channel),NotificationManager.IMPORTANCE_HIGH));
     Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"ptm_heat"):new Notification.Builder(c);
     String body=display(c,list,false).text+"\n"+local.getString(R.string.heat_advice);
     PendingIntent pi=PendingIntent.getActivity(c,NOTICE,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
     if(Build.VERSION.SDK_INT<26)b.setDefaults(Notification.DEFAULT_SOUND);
     manager.notify(NOTICE,b.setSmallIcon(R.drawable.ptm_notification).setContentTitle(local.getString(R.string.heat_channel)).setContentText(display(c,list,false).text).setStyle(new Notification.BigTextStyle().bigText(body)).setPriority(Notification.PRIORITY_HIGH).setContentIntent(pi).setAutoCancel(false).build());
    }
   }catch(RuntimeException ignored){}
  }
  return Collections.unmodifiableList(new ArrayList<>(list));
 }
 static void stop(Context c){try{((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(NOTICE);}catch(RuntimeException ignored){}}
}
