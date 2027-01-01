package app.kyanqi.mentor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONObject;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        long due = c.getSharedPreferences("p", 0).getLong("due", 0);
        long now = System.currentTimeMillis();
        // Show the block that was due, unless the phone was off and it is long past.
        if (due > 0 && now >= due - 60000 && now - due < 30 * 60000) {
            JSONArray a = Scheduler.plan(c);
            for (int k = 0; k < a.length(); k++) {
                JSONObject o = a.optJSONObject(k);
                if (o != null && Scheduler.timeOf(o, due - 1) == due) {
                    Notifier.show(c, o.optString("t", "Կյանքի մենթոր"), o.optString("x", ""));
                    break;
                }
            }
        }
        Scheduler.next(c);
    }
}
