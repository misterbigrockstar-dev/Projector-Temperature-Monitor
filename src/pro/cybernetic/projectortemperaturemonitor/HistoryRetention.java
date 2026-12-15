package pro.cybernetic.projectortemperaturemonitor;
final class HistoryRetention {
 static final long DAY=86400000L, WINDOW=7*DAY, MAINTENANCE=60000L;
 static final int CAP=10080;
 static final String RECENT_SAMPLE="SELECT 1 FROM samples WHERE time > ? AND time <= ? LIMIT 1";
 static final String DELETE_OLD="DELETE FROM samples WHERE time < ?";
 static final String DELETE_EXCESS="DELETE FROM samples WHERE time IN (SELECT time FROM samples ORDER BY time DESC LIMIT -1 OFFSET 10080)";
 static long cutoff(long now){return now-WINDOW;}
 static long duration(long requested){return Math.max(0,Math.min(WINDOW,requested));}
 static boolean due(long previous,long now){return previous<0||now<previous||now-previous>=MAINTENANCE;}
}
