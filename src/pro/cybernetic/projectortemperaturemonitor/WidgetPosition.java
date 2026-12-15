package pro.cybernetic.projectortemperaturemonitor;
final class WidgetPosition {
 static String[] labels(String lang){
  if("ru".equals(lang))return new String[]{"Сверху слева","Сверху по центру","Сверху справа","Слева","По центру","Справа","Снизу слева","Снизу по центру","Снизу справа"};
  String[] names={"Top left","Top center","Top right","Center left","Center","Center right","Bottom left","Bottom center","Bottom right"};
  for(int i=0;i<names.length;i++)names[i]=LocaleStrings.translate(lang,names[i]);
  return names;
 }
 static int clamp(int p){return Math.max(0,Math.min(8,p));}
 static int move(int p,int row,int col){
  p=clamp(p);
  return 3*Math.max(0,Math.min(2,p/3+row))+Math.max(0,Math.min(2,p%3+col));
 }
}
