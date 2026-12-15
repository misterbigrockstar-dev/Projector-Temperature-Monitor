package pro.cybernetic.projectortemperaturemonitor;
public final class HistoryRetentionTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  check(HistoryRetention.WINDOW==604800000L);
  check(HistoryRetention.cutoff(700000000L)==95200000L);
  check(HistoryRetention.CAP==10080);
  check(HistoryRetention.duration(Long.MAX_VALUE)==HistoryRetention.WINDOW);
  check(HistoryRetention.duration(-1)==0);
  check(HistoryRetention.duration(86400000L)==86400000L);
  check(HistoryRetention.due(-1,0));
  check(!HistoryRetention.due(0,59999));
  check(HistoryRetention.due(0,60000));
  check(HistoryRetention.due(100,50));
  if(args.length>0){
   System.out.println(HistoryRetention.DELETE_OLD);
   System.out.println(HistoryRetention.DELETE_EXCESS);
   System.out.println(HistoryRetention.RECENT_SAMPLE);
   return;
  }
  System.out.println(n+" retention policy assertions passed");
 }
}
