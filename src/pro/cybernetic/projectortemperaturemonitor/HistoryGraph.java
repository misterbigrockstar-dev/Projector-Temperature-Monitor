package pro.cybernetic.projectortemperaturemonitor;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;
final class HistoryGraph extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private List<HistoryStore.Sample> rows=Collections.emptyList();
 private String sensor="";
 private long end;
 HistoryGraph(Context c){super(c);}
 void show(List<HistoryStore.Sample> r,String name,long until){rows=r;sensor=name;end=until;invalidate();}
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);
  float d=getResources().getDisplayMetrics().density,left=42*d,top=16*d,right=getWidth()-12*d,bottom=getHeight()-24*d;
  if(right<=left||bottom<=top)return;
  double lo=Double.POSITIVE_INFINITY,hi=Double.NEGATIVE_INFINITY;
  for(HistoryStore.Sample r:rows){Double t=r.values.get(sensor);if(t!=null){lo=Math.min(lo,t);hi=Math.max(hi,t);}}
  if(Double.isInfinite(lo))return;
  lo=Math.floor(lo/5)*5;hi=Math.ceil(hi/5)*5;if(hi<=lo)hi=lo+5;
  p.setTextSize(12*d);
  for(int i=0;i<=4;i++){
   float y=bottom-(bottom-top)*i/4;
   p.setColor(0xff475569);p.setStrokeWidth(d);c.drawLine(left,y,right,y,p);
   p.setColor(0xffcbd5e1);c.drawText(String.format(Prefs.locale(),"%.0f",lo+(hi-lo)*i/4),2*d,y,p);
  }
  long start=end-HistoryStore.DAY,last=0;
  float px=0,py=0;
  p.setColor(0xff38bdf8);p.setStrokeWidth(2*d);
  for(HistoryStore.Sample r:rows){
   Double t=r.values.get(sensor);if(t==null||r.time<start||r.time>end){last=0;continue;}
   float x=left+(right-left)*(float)((r.time-start)/(double)HistoryStore.DAY),y=bottom-(bottom-top)*(float)((t-lo)/(hi-lo));
   if(last!=0&&r.time-last<=150000)c.drawLine(px,py,x,y,p);else c.drawCircle(x,y,2*d,p);
   last=r.time;px=x;py=y;
  }
  p.setColor(0xffcbd5e1);c.drawText(Prefs.tr("-24h","-24 ч"),left,getHeight()-5*d,p);c.drawText(Prefs.tr("Now","Сейчас"),Math.max(left,right-28*d),getHeight()-5*d,p);
 }
}
