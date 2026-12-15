package pro.cybernetic.projectortemperaturemonitor;
final class PanelText {
 static String display(String s,boolean ru){if(!ru)return s;
 s=s.replace("Waiting for measurements","Ожидание измерений");
 s=s.replace("Measurements unavailable","Измерения недоступны");
 s=s.replace("Thermal sensors --","Температурные датчики недоступны");
 s=s.replace("Monitoring stopped. Open PTM.","Мониторинг остановлен. Откройте PTM.");
 s=s.replace("Monitoring stopped","Мониторинг остановлен");
 s=s.replace("Panel hidden","Панель скрыта");
 s=s.replace(" (usage access required)"," (нужен доступ к статистике)");
 s=s.replace("Panel visible","Панель видна");
 s=s.replace("Panel error","Ошибка панели");
 s=s.replace("Stopped","Остановлено");
 s=s.replace("Generic Linux thermal","Универсальный профиль Linux");
 s=s.replace("FAN ","ВЕНТ. ");
 s=s.replace("CPU ","ЦП ");
 s=s.replace("Board ","Плата ");
 s=s.replace("PWM ","ШИМ ");
 return s.replaceAll("(?<=\\d)\\.(?=\\d)",",");
 }
 static String display(String s,String language){
  if("ru".equals(language))return display(s,true);
  if("en".equals(language))return s;
  String[] keys={"Waiting for measurements","Measurements unavailable","Thermal sensors --","Monitoring stopped. Open PTM.","Monitoring stopped","Panel hidden"," (usage access required)","Panel visible","Panel error","Stopped","Generic Linux thermal","FAN ","CPU ","Board ","PWM "};
  for(String key:keys)s=s.replace(key,LocaleStrings.translate(language,key));
  return s;
 }
 static String[] lines(String reading,String language){
  String[] rows=lines(reading,false);
  for(int j=0;j<rows.length;j++)rows[j]=display(rows[j],language);
  return rows;
 }
 static String[] lines(String reading,boolean russian){
  String[] rows=reading.split("\\n",-1);
  String[] out={rows[0],rows.length>1?rows[1]:"",rows.length>2?rows[2]:""};
  if(russian)for(int j=0;j<out.length;j++)out[j]=display(out[j],true);
  return out;
 }
}
