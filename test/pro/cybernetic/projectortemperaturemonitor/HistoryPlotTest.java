package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
public final class HistoryPlotTest{
 static int n;
 static void check(boolean b){n++;if(!b)throw new AssertionError("case "+n);}
 public static void main(String[] args){
  check(HistoryRange.duration(0)==3600000L);check(HistoryRange.duration(4)==604800000L);
  check(HistoryRange.duration(-1)==86400000L);
  for(String lang:LanguageCatalog.codes())for(int i=0;i<5;i++)check(!HistoryRange.label(new Locale(lang),i).isEmpty());
  List<HistoryPlot.Point> in=new ArrayList<>();
  for(int i=0;i<10080;i++)in.add(new HistoryPlot.Point(i*60000L,i==5050?149:i==5051?-30:45));
  List<List<HistoryPlot.Point>> out=HistoryPlot.reduce(in,0,604800000L,300);
  check(out.size()==1);check(out.get(0).size()<=1200);
  check(out.get(0).stream().anyMatch(p->p.value==149));check(out.get(0).stream().anyMatch(p->p.value==-30));
  check(out.get(0).get(0)==in.get(0));check(out.get(0).get(out.get(0).size()-1)==in.get(in.size()-1));
  in.set(100,null);in.set(101,null);check(HistoryPlot.reduce(in,0,604800000L,300).size()==2);
  check(HistoryPlot.reduce(Arrays.asList(new HistoryPlot.Point(0,30),new HistoryPlot.Point(200000,31)),0,300000,1).size()==2);
  check(HistoryPlot.reduce(in,0,0,10).isEmpty());check(HistoryPlot.reduce(in,0,100,0).isEmpty());
  System.out.println("HistoryPlotTest: "+n+"/"+n);
 }
}
