package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
final class Prefs {
 static SharedPreferences get(Context c){return c.getSharedPreferences("ptm",Context.MODE_PRIVATE);}
 static final int DESKTOP=0,ALL=1,APP=2,HIDDEN=3;
 static boolean ru(){return java.util.Locale.getDefault().getLanguage().equals("ru");}
 static String tr(String en,String ru){return ru()?ru:en;}
}
