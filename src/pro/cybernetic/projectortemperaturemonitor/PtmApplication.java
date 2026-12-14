package pro.cybernetic.projectortemperaturemonitor;
public final class PtmApplication extends android.app.Application {
 @Override public void onCreate(){super.onCreate();Prefs.init(this);Diagnostics.init(this);Updater.observeInstalled(this);}
}
