package pro.cybernetic.projectortemperaturemonitor;
public class RetryBackoffTest {
 private static int count;
 private static void check(boolean b){if(!b)throw new AssertionError();count++;}
 public static void main(String[] args){
  RetryBackoff r=new RetryBackoff();long now=1000;
  check(r.ready(now));
  for(long interval:new long[]{5000,10000,20000,40000,60000,60000}){
   r.failed(now);check(!r.ready(now+interval-1));check(r.ready(now+interval));now+=interval;
  }
  r.reset();check(r.ready(now));r.failed(now);check(r.ready(now+5000));
  r.reset();check(r.ready(now));
  System.out.println(count+" retry backoff assertions passed");
 }
}
