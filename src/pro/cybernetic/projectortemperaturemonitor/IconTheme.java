package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import android.content.pm.PackageManager;
final class IconTheme {
 static final int[] ICONS={R.drawable.ptm_icon_white,R.drawable.ptm_icon_blue,R.drawable.ptm_icon_room,R.drawable.ptm_icon_dark};
 static final String[] ALIASES={"IconWhite","IconBlue","IconRoom","IconDark"};
 static String[] names(){return Prefs.ru()?new String[]{"\u0411\u0435\u043b\u044b\u0439 \u044d\u043a\u0440\u0430\u043d","\u0413\u043e\u043b\u0443\u0431\u0430\u044f \u043f\u0440\u043e\u0435\u043a\u0446\u0438\u044f","\u0422\u0451\u043c\u043d\u0430\u044f \u043a\u043e\u043c\u043d\u0430\u0442\u0430","\u0422\u0451\u043c\u043d\u044b\u0439 \u044d\u043a\u0440\u0430\u043d"}:Prefs.translateArray(new String[]{"White screen","Blue projection","Dark room","Dark screen"});}
 static int current(Context c){
  PackageManager pm=c.getPackageManager();
  for(int j=0;j<ALIASES.length;j++)if(pm.getComponentEnabledSetting(component(c,j))==PackageManager.COMPONENT_ENABLED_STATE_ENABLED)return j;
  return 0;
 }
 private static ComponentName component(Context c,int i){return new ComponentName(c.getPackageName(),c.getPackageName()+"."+ALIASES[i]);}
 static void apply(Context c,int i){
  if(i<0||i>=ALIASES.length)throw new IllegalArgumentException("Invalid icon theme");
  PackageManager pm=c.getPackageManager();
  pm.setComponentEnabledSetting(component(c,i),PackageManager.COMPONENT_ENABLED_STATE_ENABLED,PackageManager.DONT_KILL_APP);
  for(int j=0;j<ALIASES.length;j++)if(j!=i)pm.setComponentEnabledSetting(component(c,j),PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
  Prefs.get(c).edit().putInt("icon_theme",i).apply();
 }
}
