package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
final class HistoryRange {
 static final long HOUR=3600000L;
 static final long[] DURATIONS={HOUR,6*HOUR,24*HOUR,72*HOUR,168*HOUR};
 static final int DEFAULT=2;
 static int valid(int i){return i>=0&&i<DURATIONS.length?i:DEFAULT;}
 static long duration(int i){return DURATIONS[valid(i)];}
 static String label(Locale locale,int i){
  i=valid(i); int n=i<3?(int)(duration(i)/HOUR):(int)(duration(i)/(24*HOUR));
  String h="h",d="d";
  switch(locale.getLanguage()){
   case "ru": case "be": h="\u0447";d="\u0441\u0443\u0442";break;
   case "uk": h="\u0433\u043e\u0434";d="\u0434\u0456\u0431";break;
   case "kk": h="\u0441\u0430\u0493";d="\u043a\u04af\u043d";break;
   case "tt": h="\u0441\u04d9\u0433";d="\u043a\u04e9\u043d";break;
   case "zh": h="\u5c0f\u65f6";d="\u5929";break;
   case "ja": h="\u6642\u9593";d="\u65e5";break;
   case "ar": h="\u0633";d="\u064a\u0648\u0645";break;
   case "de": h="Std.";d="Tage";break;
   case "fr": d="j";break;
  }
  return String.format(locale,"%d %s",n,i<3?h:d);
 }
}
