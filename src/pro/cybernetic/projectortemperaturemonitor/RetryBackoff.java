package pro.cybernetic.projectortemperaturemonitor;
/** Bounded monotonic retry delay; owned by the sampling worker. */
final class RetryBackoff {
 private long deadline;
 private long delay=5000;
 boolean ready(long now){return now>=deadline;}
 void failed(long now){
  deadline=now+delay;
  delay=Math.min(60000,delay*2);
 }
 void reset(){deadline=0;delay=5000;}
}
