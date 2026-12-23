package moe.clock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;

/**
 * The home screen widget. Widgets can't use custom fonts, so the digits are a picture that is redrawn on
 * every minute by an exact alarm. The alarm never wakes a sleeping phone: a missed one arrives as soon as
 * the phone wakes up. The date line is a TextClock, which the launcher runs by itself.
 */
public class ClockWidget extends AppWidgetProvider {
    static final String TICK = "moe.clock.TICK";
    static final String NEXT = "moe.clock.NEXT";
    private static final float DATE_HEIGHT_DP = 24;

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
        scheduleTick(c);
    }

    /** Redraw every widget and plan the next minute. */
    static void updateAll(Context c) { new ClockWidget().onUpdate(c, AppWidgetManager.getInstance(c), ids(c)); }

    static void scheduleTick(Context c) {
        AlarmManager alarms = c.getSystemService(AlarmManager.class);
        PendingIntent tick = PendingIntent.getBroadcast(c, 0, new Intent(c, ClockWidget.class).setAction(TICK).addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (ids(c).length == 0) { alarms.cancel(tick); return; }
        long next = (System.currentTimeMillis() / 60000 + 1) * 60000;
        if (android.os.Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExact(AlarmManager.RTC, next, tick);
        else alarms.setWindow(AlarmManager.RTC, next, 1000, tick);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { update(c, m, id); }

    @Override public void onDeleted(Context c, int[] ids) {
        for (int id : ids) Themes.forget(c, id);
    }

    @Override public void onReceive(Context c, Intent i) {
        if (NEXT.equals(i.getAction())) {
            int id = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
            Themes.set(c, id, (Themes.indexFor(c, id) + 1) % Themes.all(c).size());
            update(c, AppWidgetManager.getInstance(c), id);
            return;
        }
        super.onReceive(c, i);
        String a = i.getAction();
        // minute tick, start-up, app update, or the clock / time zone was changed
        if (TICK.equals(a) || (a != null && a.startsWith("android.intent.action."))) updateAll(c);
    }

    static int[] ids(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, ClockWidget.class));
    }

    static void update(Context c, AppWidgetManager m, int id) {
        int index = Themes.indexFor(c, id);
        Themes.set(c, id, index); // remember it, so changing the default never changes this widget
        Themes.Theme t = Themes.all(c).get(index);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);

        Bundle o = m.getAppWidgetOptions(id);
        boolean land = c.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int w = o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int h = o.getInt(land ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        if (w <= 0) w = 250;
        if (h <= 0) h = 110;
        boolean showDate = h >= 70; // one-row widgets only get the digits
        float size = Math.min(w * 0.96f / t.wide(), (h - (showDate ? DATE_HEIGHT_DP : 0)) * 0.96f);
        float px = Math.min(700, Math.max(12, size) * c.getResources().getDisplayMetrics().density);
        v.setImageViewBitmap(R.id.clock, Themes.draw(c, t, px));
        if (t.noNumbers) { // cakes and faces: also give the time as text
            v.setCharSequence(R.id.date, "setFormat12Hour", "h:mm a  •  EEE, d/M");
            v.setCharSequence(R.id.date, "setFormat24Hour", "HH:mm  •  EEE, d/M");
        } else {
            v.setCharSequence(R.id.date, "setFormat12Hour", "a  •  EEE, d/M");
            v.setCharSequence(R.id.date, "setFormat24Hour", "EEE, d/M");
        }
        v.setViewVisibility(R.id.date, showDate ? 0 : 8);

        Uri unique = Uri.parse("moeclock://widget/" + id);
        Intent pick = new Intent(c, PickerActivity.class).setData(unique)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        Intent next = new Intent(c, ClockWidget.class).setAction(NEXT).setData(unique)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, id, pick, flags));
        v.setOnClickPendingIntent(R.id.date, Themes.ready(c) ? PendingIntent.getBroadcast(c, id, next, flags) : PendingIntent.getActivity(c, id, pick, flags));
        m.updateAppWidget(id, v);
    }
}
