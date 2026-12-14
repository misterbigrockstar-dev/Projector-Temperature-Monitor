package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
final class Prefs {
 static SharedPreferences get(Context c){return c.getSharedPreferences("ptm",Context.MODE_PRIVATE);}
 static final int DESKTOP=0,ALL=1,APP=2,HIDDEN=3;
 private static volatile String language="system";
 static void init(Context c){language=get(c).getString("language","system");}
 static void language(Context c,String lang){get(c).edit().putString("language",lang).apply();language=lang;}
 static java.util.Locale locale(){return "ru".equals(language)?new java.util.Locale("ru"):"en".equals(language)?java.util.Locale.ENGLISH:android.content.res.Resources.getSystem().getConfiguration().locale;}
 static boolean ru(){return "ru".equals(locale().getLanguage());}
 static Context localized(Context c){
  init(c);android.content.res.Configuration config=new android.content.res.Configuration(c.getResources().getConfiguration());config.setLocale(locale());return c.createConfigurationContext(config);
 }
 static String yes(boolean v){return v?tr("Yes","Да"):tr("No","Нет");}
 static String tr(String en,String ru){return ru()?ru:en;}
}
