package pro.cybernetic.projectortemperaturemonitor;
import android.app.*;
import android.view.*;
import android.widget.*;
import java.util.*;
final class HistoryPanel {
 static void show(Activity a){
  LinearLayout layout=new LinearLayout(a);layout.setOrientation(1);layout.setPadding(24,16,24,16);
  CheckBox enabled=new CheckBox(a);enabled.setText(Prefs.tr("Save history","Сохранять историю"));enabled.setChecked(Prefs.get(a).getBoolean("history",true));enabled.setOnCheckedChangeListener((v,on)->Prefs.get(a).edit().putBoolean("history",on).apply());layout.addView(enabled);
  TextView info=new TextView(a);info.setText(Prefs.tr("Last 24 hours","Последние 24 часа"));layout.addView(info);
  Spinner sensors=new Spinner(a);layout.addView(sensors);
  HistoryGraph graph=new HistoryGraph(a);layout.addView(graph,new LinearLayout.LayoutParams(-1,(int)(180*a.getResources().getDisplayMetrics().density)));
  TextView stats=new TextView(a);layout.addView(stats);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle(Prefs.tr("Temperature history","История температур")).setView(layout).setPositiveButton(android.R.string.ok,null).setNeutralButton(Prefs.tr("Clear","Очистить"),null).create();
  dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(w->new AlertDialog.Builder(a).setMessage(Prefs.tr("Delete local history?","Удалить локальную историю?")).setPositiveButton(android.R.string.ok,(x,y)->new Thread(()->{
   try{HistoryStore.get(a).clear();a.runOnUiThread(()->{if(!a.isFinishing()){dialog.dismiss();show(a);}});}catch(RuntimeException e){a.runOnUiThread(()->info.setText(Prefs.tr("History unavailable","История недоступна")));}
  }).start()).setNegativeButton(android.R.string.cancel,null).show()));
  dialog.show();
  new Thread(()->{
   try{
    long end=System.currentTimeMillis();List<HistoryStore.Sample> samples=HistoryStore.get(a).recent(HistoryStore.DAY);
    Set<String> keys=new TreeSet<>();for(HistoryStore.Sample s:samples)keys.addAll(s.values.keySet());
    a.runOnUiThread(()->{
     if(!dialog.isShowing()||a.isFinishing())return;
     if(keys.isEmpty()){info.setText(Prefs.tr("No samples yet","Пока нет измерений"));return;}
     List<String> names=new ArrayList<>(keys);
     ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);sensors.setAdapter(adapter);
     sensors.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
      public void onNothingSelected(AdapterView<?> p){}
      public void onItemSelected(AdapterView<?> p,View v,int pos,long id){
       String name=names.get(pos);graph.show(samples,name,end);
       double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY,sum=0;int n=0;
       for(HistoryStore.Sample s:samples){Double t=s.values.get(name);if(t!=null){min=Math.min(min,t);max=Math.max(max,t);sum+=t;n++;}}
       stats.setText(n==0?"--":String.format(Prefs.locale(),Prefs.tr("Min %.1f / Avg %.1f / Max %.1f °C (%d)","Мин. %.1f / Сред. %.1f / Макс. %.1f °C (%d)"),min,sum/n,max,n));
      }
     });
    });
   }catch(RuntimeException e){a.runOnUiThread(()->info.setText(Prefs.tr("History unavailable","История недоступна")));}
  },"ptm-history").start();
 }
}
