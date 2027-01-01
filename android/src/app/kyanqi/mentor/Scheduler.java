package app.kyanqi.mentor;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.Calendar;
import org.json.JSONArray;
import org.json.JSONObject;

/** Keeps exactly one alarm set: the next block start in the weekly plan the page handed over. */
public class Scheduler {
    static JSONArray plan(Context c) {
        try { return new JSONArray(c.getSharedPreferences("p", 0).getString("plan", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    /** Time of entry o (d = day of week 0..6 from Sunday, m = minute of day) strictly after `after`. */
    static long timeOf(JSONObject o, long after) {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(after);
        int m = o.optInt("m", 0), d = o.optInt("d", 0);
        k.set(Calendar.HOUR_OF_DAY, m / 60);
        k.set(Calendar.MINUTE, m % 60);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        int cur = k.get(Calendar.DAY_OF_WEEK) - 1;
        k.add(Calendar.DAY_OF_YEAR, (d - cur + 7) % 7);
        if (k.getTimeInMillis() <= after) k.add(Calendar.DAY_OF_YEAR, 7);
        return k.getTimeInMillis();
    }

    static long nextTime(Context c, long after) {
        JSONArray a = plan(c);
        long best = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            long t = timeOf(o, after);
            if (best == 0 || t < best) best = t;
        }
        return best;
    }

    static void next(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, new Intent(c, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        long t = nextTime(c, System.currentTimeMillis());
        c.getSharedPreferences("p", 0).edit().putLong("due", t).apply();
        if (t <= 0) return;
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
        }
    }
}
