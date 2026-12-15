package pro.cybernetic.projectortemperaturemonitor;

/** Presentation only: availability comes from the existing update checker. */
final class UpdateIndicator {
 static boolean available(int installed,int candidate){
  return installed>0&&candidate>installed;
 }
 static boolean bright(long elapsedMs){return elapsedMs>=0&&(elapsedMs/1000L)%2L==0L;}
}
