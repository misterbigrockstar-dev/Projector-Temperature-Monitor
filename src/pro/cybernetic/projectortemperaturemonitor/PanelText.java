package pro.cybernetic.projectortemperaturemonitor;
final class PanelText {
 static String[] lines(String reading,boolean russian){
  String[] rows=reading.split("\\n",-1);
  String[] out={rows[0],rows.length>1?rows[1]:"",rows.length>2?rows[2]:""};
  if(russian)for(int j=0;j<out.length;j++)out[j]=out[j].replaceAll("(?<=\\d)\\.(?=\\d)",",");
  return out;
 }
}
