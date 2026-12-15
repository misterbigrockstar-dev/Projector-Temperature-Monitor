package pro.cybernetic.projectortemperaturemonitor;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;
final class HistoryStore extends SQLiteOpenHelper {
 static final long DAY=HistoryRetention.DAY;
 static final int CAP=HistoryRetention.CAP;
 private long lastPrune=-1;
 static final class Sample{
  final long time;final Map<String,Double> values;
  Sample(long t,Map<String,Double> v){time=t;values=v;}
 }
 private static HistoryStore instance;
 static synchronized HistoryStore get(Context c){
  if(instance==null)instance=new HistoryStore(c.getApplicationContext());return instance;
 }
 private HistoryStore(Context c){super(c,"ptm_history.db",null,1);}
 @Override public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE samples (time INTEGER PRIMARY KEY, data TEXT NOT NULL)");}
 @Override public void onUpgrade(SQLiteDatabase db,int old,int now){throw new IllegalStateException("Unknown history schema");}
 synchronized boolean record(SensorSnapshot snapshot){
  long elapsed=android.os.SystemClock.elapsedRealtime();
  if(!snapshot.freshForHistory(elapsed))return false;
  long now=System.currentTimeMillis()-snapshot.ageMs(elapsed);
  JSONObject data=new JSONObject(snapshot.temperatures);
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{
   // The database survives service restarts; preserve the one-minute spacing.
   try(Cursor existing=db.rawQuery(HistoryRetention.RECENT_SAMPLE,new String[]{Long.toString(now-60000L),Long.toString(now)})){
    if(existing.moveToFirst()){db.setTransactionSuccessful();return false;}
   }
   ContentValues v=new ContentValues();v.put("time",now);v.put("data",data.toString());
   if(db.insertWithOnConflict("samples",null,v,SQLiteDatabase.CONFLICT_REPLACE)==-1)throw new SQLiteException("History insert failed");
   pruneRows(db,System.currentTimeMillis());
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  lastPrune=elapsed;
  return true;
 }
 private static void pruneRows(SQLiteDatabase db,long now){
  db.execSQL(HistoryRetention.DELETE_OLD,new Object[]{HistoryRetention.cutoff(now)});
  db.execSQL(HistoryRetention.DELETE_EXCESS);
 }
 synchronized void prune(boolean force){
  long elapsed=android.os.SystemClock.elapsedRealtime();
  if(!force&&!HistoryRetention.due(lastPrune,elapsed))return;
  SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
  try{pruneRows(db,System.currentTimeMillis());db.setTransactionSuccessful();}finally{db.endTransaction();}
  lastPrune=elapsed;
 }
 synchronized List<Sample> recent(long duration){return recent(duration,System.currentTimeMillis());}
 synchronized List<Sample> recent(long duration,long now){
  prune(false);
  duration=HistoryRetention.duration(duration);
  List<Sample> out=new ArrayList<>();
  try(Cursor c=getReadableDatabase().query("samples",new String[]{"time","data"},"time >= ? AND time <= ?",new String[]{Long.toString(now-duration),Long.toString(now)},null,null,"time ASC")){
   while(c.moveToNext()){
    try{
     JSONObject o=new JSONObject(c.getString(1));Map<String,Double> values=new LinkedHashMap<>();
     Iterator<String> keys=o.keys();while(keys.hasNext()){String k=keys.next();double v=o.getDouble(k);if(v>=-40&&v<=150)values.put(k,v);}
     out.add(new Sample(c.getLong(0),values));
    }catch(JSONException ignored){}
   }
  }return out;
 }
 synchronized void writeCsv(java.io.Writer out)throws java.io.IOException{
  prune(false);
  out.write("timestamp_utc,sensor,temperature_c\n");
  java.text.SimpleDateFormat format=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.US);
  format.setTimeZone(TimeZone.getTimeZone("UTC"));
  long now=System.currentTimeMillis();
  try(Cursor c=getReadableDatabase().query("samples",new String[]{"time","data"},"time >= ? AND time <= ?",new String[]{Long.toString(HistoryRetention.cutoff(now)),Long.toString(now)},null,null,"time ASC")){
   while(c.moveToNext()){
    try{
     JSONObject obj=new JSONObject(c.getString(1));Iterator<String> keys=obj.keys();
     while(keys.hasNext()){
      String k=keys.next();double v=obj.getDouble(k);
      if(v>=-40&&v<=150)out.write(format.format(new Date(c.getLong(0)))+","+csv(k)+","+String.format(Locale.US,"%.3f",v)+"\n");
     }
    }catch(JSONException ignored){}
   }
  }
 }
 static String csv(String s){return "\""+s.replace("\"","\"\"")+"\"";}
 synchronized void clear(){getWritableDatabase().delete("samples",null,null);}
}
