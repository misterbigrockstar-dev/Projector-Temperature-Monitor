package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
final class Prefs {
 static SharedPreferences get(Context c){return c.getSharedPreferences("ptm",Context.MODE_PRIVATE);}
 static final int DESKTOP=0,ALL=1,APP=2,HIDDEN=3;
 private static volatile String language="system";
 static void init(Context c){language=get(c).getString("language","system");}
 static void language(Context c,String lang){get(c).edit().putString("language",lang).apply();language=lang;}
 static java.util.Locale locale(){
  String l=language;
  if("zh-CN".equals(l))return java.util.Locale.SIMPLIFIED_CHINESE;
  if("pt".equals(l))return new java.util.Locale("pt","PT");
  if("ru".equals(l)||"en".equals(l)||"es".equals(l)||"ar".equals(l)||"pt".equals(l))return new java.util.Locale(l);
  return android.content.res.Resources.getSystem().getConfiguration().locale;
 }
 static String languageCode(){
  String l=locale().getLanguage();
  return "zh".equals(l)||"ru".equals(l)||"es".equals(l)||"ar".equals(l)||"pt".equals(l)?l:"en";
 }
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
