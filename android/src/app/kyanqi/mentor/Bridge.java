package app.kyanqi.mentor;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;

/** Called from the page as window.Android. */
public class Bridge {
    final Activity act;
    final Context c;

    Bridge(Activity a) { act = a; c = a.getApplicationContext(); }

    @JavascriptInterface
    public void setPlan(String json) {
        c.getSharedPreferences("p", 0).edit().putString("plan", json == null ? "[]" : json).apply();
        Scheduler.next(c);
    }

    @JavascriptInterface
    public void test() {
        Notifier.show(c, "Կյանքի մենթոր", "Ծանուցումներն աշխատում են։");
    }

    /** Time of the alarm that is set now (ms since 1970), or "0" when none is set. */
    @JavascriptInterface
    public String due() {
        return String.valueOf(c.getSharedPreferences("p", 0).getLong("due", 0));
    }

    @JavascriptInterface
    public String status() {
        boolean n = Build.VERSION.SDK_INT < 33
                || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        n = n && nm.areNotificationsEnabled();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        boolean ex = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        return (n ? "1" : "0") + (ex ? "1" : "0");
    }

    @JavascriptInterface
    public void askNotif() {
        act.runOnUiThread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= 33
                        && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        && act.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false
                        && !c.getSharedPreferences("p", 0).getBoolean("asked", false)) {
                    c.getSharedPreferences("p", 0).edit().putBoolean("asked", true).apply();
                    act.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                } else {
                    Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
                    act.startActivity(i);
                }
            } catch (Exception e) { }
        });
    }

    @JavascriptInterface
    public void openSettings() {
        act.runOnUiThread(() -> {
            try {
                act.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + c.getPackageName())));
            } catch (Exception e) { }
        });
    }
}
