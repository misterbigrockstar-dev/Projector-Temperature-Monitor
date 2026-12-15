package pro.cybernetic.projectortemperaturemonitor;
public final class PtmApplication extends android.app.Application {
 @Override public void onCreate(){super.onCreate();Prefs.init(this);Diagnostics.init(this);Updater.observeInstalled(this);DiagnosticUpload.requestLocaleReport(this);new Thread(()->{try{if(getDatabasePath("ptm_history.db").exists())HistoryStore.get(this).prune(true);}catch(RuntimeException e){MonitorService.historyWriteFailed=true;android.util.Log.w("PTM","History retention failed: "+e.getClass().getSimpleName());}},"ptm-history-retention").start();}
}
