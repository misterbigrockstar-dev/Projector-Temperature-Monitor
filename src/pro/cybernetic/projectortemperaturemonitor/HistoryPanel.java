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
  Spinner periods=new Spinner(a);List<String> ranges=new ArrayList<>();for(int i=0;i<HistoryRange.DURATIONS.length;i++)ranges.add(HistoryRange.label(Prefs.locale(),i));
  ArrayAdapter<String> rangeAdapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,ranges);rangeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);periods.setAdapter(rangeAdapter);layout.addView(periods);periods.setSelection(HistoryRange.valid(Prefs.get(a).getInt("historyRange",HistoryRange.DEFAULT)));
  Spinner sensors=new Spinner(a);layout.addView(sensors);
  HistoryGraph graph=new HistoryGraph(a);layout.addView(graph,new LinearLayout.LayoutParams(-1,(int)(180*a.getResources().getDisplayMetrics().density)));
  TextView stats=new TextView(a);layout.addView(stats);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle(Prefs.tr("Temperature history","История температур")).setView(layout).setPositiveButton(android.R.string.ok,null).setNeutralButton(Prefs.tr("Clear","Очистить"),null).create();
  dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(w->new AlertDialog.Builder(a).setMessage(Prefs.tr("Delete local history?","Удалить локальную историю?")).setPositiveButton(android.R.string.ok,(x,y)->new Thread(()->{
   try{HistoryStore.get(a).clear();a.runOnUiThread(()->{if(!a.isFinishing()){dialog.dismiss();show(a);}});}catch(RuntimeException e){a.runOnUiThread(()->info.setText(Prefs.tr("History unavailable","История недоступна")));}
  }).start()).setNegativeButton(android.R.string.cancel,null).show()));
  dialog.show();
  android.os.Handler refresh=new android.os.Handler(android.os.Looper.getMainLooper());
  Runnable[] task=new Runnable[1]; boolean[] loading={false};
  dialog.setOnDismissListener(d->refresh.removeCallbacks(task[0]));
  task[0]=()->{if(!dialog.isShowing()||a.isFinishing()||a.isDestroyed())return;if(loading[0])return;loading[0]=true;final int period=HistoryRange.valid(periods.getSelectedItemPosition());new Thread(()->{
   try{
    long end=System.currentTimeMillis();List<HistoryStore.Sample> samples=HistoryStore.get(a).recent(HistoryRange.duration(period),end);
    Set<String> keys=new TreeSet<>();for(HistoryStore.Sample s:samples)keys.addAll(s.values.keySet());
    a.runOnUiThread(()->{
     if(!dialog.isShowing()||a.isFinishing()||period!=periods.getSelectedItemPosition())return;
     if(keys.isEmpty()){sensors.setAdapter(null);graph.show(Collections.emptyList(),"",end,period);stats.setText("--");info.setText(Prefs.tr("No samples yet","Пока нет измерений")+(MonitorService.historyWriteFailed?"\n"+Prefs.tr("History unavailable","\u0418\u0441\u0442\u043e\u0440\u0438\u044f \u043d\u0435\u0434\u043e\u0441\u0442\u0443\u043f\u043d\u0430"):""));return;}
     Object selected=sensors.getSelectedItem();
     info.setText(HistoryRange.label(Prefs.locale(),period)+(MonitorService.historyWriteFailed?"\n"+Prefs.tr("History unavailable","\u0418\u0441\u0442\u043e\u0440\u0438\u044f \u043d\u0435\u0434\u043e\u0441\u0442\u0443\u043f\u043d\u0430"):""));
     List<String> names=new ArrayList<>(keys);
     ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);sensors.setAdapter(adapter);
     sensors.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
      public void onNothingSelected(AdapterView<?> p){}
      public void onItemSelected(AdapterView<?> p,View v,int pos,long id){
       String name=names.get(pos);graph.show(samples,name,end,period);
       double min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY,sum=0;int n=0;
       for(HistoryStore.Sample s:samples){Double t=s.values.get(name);if(t!=null){min=Math.min(min,t);max=Math.max(max,t);sum+=t;n++;}}
       stats.setText(n==0?"--":String.format(Prefs.locale(),Prefs.tr("Min %.1f / Avg %.1f / Max %.1f °C (%d)","Мин. %.1f / Сред. %.1f / Макс. %.1f °C (%d)"),min,sum/n,max,n));
      }
     });
     if(selected!=null&&names.contains(selected.toString()))sensors.setSelection(names.indexOf(selected.toString()));
     else sensors.setSelection(0);
     Object current=sensors.getSelectedItem();if(current!=null)graph.show(samples,current.toString(),end,period);
    });
   }catch(RuntimeException e){a.runOnUiThread(()->info.setText(Prefs.tr("History unavailable","История недоступна")));}
   finally{refresh.post(()->{loading[0]=false;if(dialog.isShowing()&&!a.isFinishing()&&!a.isDestroyed()){refresh.removeCallbacks(task[0]);refresh.postDelayed(task[0],period==periods.getSelectedItemPosition()?10000:0);}});}
  },"ptm-history").start();};
  periods.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
   public void onNothingSelected(AdapterView<?> p){}
   public void onItemSelected(AdapterView<?> p,View v,int pos,long id){Prefs.get(a).edit().putInt("historyRange",pos).apply();refresh.removeCallbacks(task[0]);task[0].run();}
  });
  task[0].run();
 }
}
