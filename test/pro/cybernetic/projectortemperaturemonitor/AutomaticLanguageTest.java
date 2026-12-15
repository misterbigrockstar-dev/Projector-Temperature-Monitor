package pro.cybernetic.projectortemperaturemonitor;
import java.util.Locale;
public class AutomaticLanguageTest {
 static int n;
 static void eq(String a,String b){n++;if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  for(String tag:new String[]{"ru-RU","en-US","es-MX","ar-EG","pt-BR","uk-UA","be-BY","kk-KZ","tt-RU","de-AT","fr-CA","ja-JP","zh-CN","zh-Hans-SG"}){
   Locale l=Locale.forLanguageTag(tag);eq(LanguageCatalog.missing(l),"");eq(LanguageCatalog.automatic(l).getLanguage(),l.getLanguage());
  }
  for(String tag:new String[]{"nl-NL","ko-KR","vi-VN","fil-PH","it-IT","tr-TR","hi-IN"}){
   Locale l=Locale.forLanguageTag(tag);eq(LanguageCatalog.automatic(l).getLanguage(),"en");eq(LanguageCatalog.missing(l),l.getLanguage());
  }
  for(String tag:new String[]{"zh-Hant","zh-TW","zh-HK","zh-MO"}){
   Locale l=Locale.forLanguageTag(tag);eq(LanguageCatalog.missing(l),"zh-Hant");eq(LanguageCatalog.automatic(l).getLanguage(),"en");
  }
  eq(LanguageCatalog.automatic(null).getLanguage(),"en");eq(LanguageCatalog.missing(null),"");
  eq(LanguageCatalog.automatic(Locale.ROOT).getLanguage(),"en");eq(LanguageCatalog.missing(Locale.ROOT),"");
  eq(LanguageCatalog.missing(new Locale("private")),"");
  System.out.println("Automatic language: "+n+" assertions passed");
 }
}
