package pro.cybernetic.projectortemperaturemonitor;
public final class WidgetPositionTest {
 public static void main(String[] args){
  int checks=0;
  for(int i=0;i<9;i++){
   int[] expected={i%3==0?i:i-1,i%3==2?i:i+1,i<3?i:i-3,i>5?i:i+3};
   int[] actual={WidgetPosition.move(i,0,-1),WidgetPosition.move(i,0,1),WidgetPosition.move(i,-1,0),WidgetPosition.move(i,1,0)};
   for(int j=0;j<4;j++){if(actual[j]!=expected[j])throw new AssertionError(i+":"+j);checks++;}
  }
  if(WidgetPosition.clamp(-1)!=0||WidgetPosition.clamp(9)!=8)throw new AssertionError("bounds");
  String[] english=WidgetPosition.labels("en");
  for(String code:LanguageCatalog.codes()){
   if(code.equals("system"))continue;
   String lang=LanguageCatalog.explicit(code).getLanguage();
   String[] names=WidgetPosition.labels(lang);
   if(names.length!=9||new java.util.HashSet<String>(java.util.Arrays.asList(names)).size()!=9)throw new AssertionError(lang+" positions");checks++;
   for(int i=0;i<9;i++){
    if(names[i].trim().isEmpty()||(!lang.equals("en")&&names[i].equals(english[i])))throw new AssertionError(lang+":"+i);
    checks++;
   }
   if(!lang.equals("en")&&!lang.equals("ru")&&LocaleStrings.translate(lang,"Widget position").equals("Widget position"))throw new AssertionError(lang+" title");
   checks++;
  }
  System.out.println("Widget position: "+(checks+2)+" assertions passed");
 }
}
