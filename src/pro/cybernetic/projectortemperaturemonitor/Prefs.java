package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
final class Prefs {
 static SharedPreferences get(Context c){return c.getSharedPreferences("ptm",Context.MODE_PRIVATE);}
 static final int DESKTOP=0,ALL=1,APP=2,HIDDEN=3;
 static void init(Context c){if(get(c).contains("language"))get(c).edit().remove("language").apply();}
 static java.util.Locale systemLocale(){
  android.content.res.Configuration config=android.content.res.Resources.getSystem().getConfiguration();
  if(android.os.Build.VERSION.SDK_INT>=24&&!config.getLocales().isEmpty())return config.getLocales().get(0);
  return config.locale;
 }
 static java.util.Locale locale(){return LanguageCatalog.automatic(systemLocale());}
 static String missingLanguage(){return LanguageCatalog.missing(systemLocale());}
 static String languageCode(){return LanguageCatalog.effective(locale().getLanguage());}
 static boolean zh(){return "zh".equals(languageCode());}
 static boolean ar(){return "ar".equals(languageCode());}
 static boolean ru(){return "ru".equals(languageCode());}
 static Context localized(Context c){
  init(c);android.content.res.Configuration config=new android.content.res.Configuration(c.getResources().getConfiguration());config.setLocale(locale());return c.createConfigurationContext(config);
 }
 static String[] translateArray(String[] values){String l=languageCode();for(int i=0;i<values.length;i++)values[i]=LocaleStrings.translate(l,values[i]);return values;}
 static String yes(boolean v){return v?tr("Yes","Да"):tr("No","Нет");}
 static String tr(String en,String ru){return ru()?ru:LocaleStrings.translate(languageCode(),en);}
}
