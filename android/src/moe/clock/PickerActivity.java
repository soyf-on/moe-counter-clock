package moe.clock;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/** Grid of every theme showing the current time; tap one to use it. */
public class PickerActivity extends Activity {
    private int widgetId;
    private List<Themes.Theme> themes;
    private Adapter adapter;
    private TextView hint;
    private Button battery, download;
    private LinearLayout welcome;
    private TextView message;
    private GridView grid;
    private final BroadcastReceiver minute = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { adapter.notifyDataSetChanged(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        themes = Themes.all(this);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        // leaving with "back" still keeps the new widget, with the default theme
        if (widgetId != 0) setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(20), dp(16), dp(16), dp(10));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(text("Moe Clock", 24, Color.WHITE));
        titles.addView(hint = text("", 13, 0xffa9acb8));
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        if (widgetId == 0 && m.isRequestPinAppWidgetSupported()) {
            Button add = new Button(this);
            add.setText("Add widget");
            add.setAllCaps(false);
            add.setOnClickListener(v -> {
                if (!m.requestPinAppWidget(new ComponentName(this, ClockWidget.class), null, null))
                    Toast.makeText(this, "Long-press your home screen and pick Widgets > Moe Clock", Toast.LENGTH_LONG).show();
            });
            head.addView(add);
        }
        root.addView(head);

        // phones that kill background apps (Xiaomi above all) would freeze the clock
        battery = new Button(this);
        battery.setText("Keep the clock on time: allow background use");
        battery.setAllCaps(false);
        battery.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))));
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(-1, -2);
        wide.setMargins(dp(12), 0, dp(12), dp(8));
        root.addView(battery, wide);
        Intent auto = new Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity");
        if (android.os.Build.MANUFACTURER.equalsIgnoreCase("xiaomi")) {
            Button autostart = new Button(this);
            autostart.setText("Xiaomi: turn on Autostart for Moe Clock");
            autostart.setAllCaps(false);
            autostart.setOnClickListener(v -> {
                try { startActivity(auto); }
                catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
            });
            root.addView(autostart, wide);
        }

        welcome = new LinearLayout(this);
        welcome.setOrientation(LinearLayout.VERTICAL);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(dp(32), 0, dp(32), dp(48));
        welcome.addView(message = text("", 16, 0xffd5d7e0));
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 0, 0, dp(20));
        download = new Button(this);
        download.setText("Download themes");
        download.setAllCaps(false);
        download.setOnClickListener(v -> Download.start(this));
        welcome.addView(download, new LinearLayout.LayoutParams(-2, -2));
        root.addView(welcome, new LinearLayout.LayoutParams(-1, 0, 1));

        grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(dp(160));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setPadding(dp(12), 0, dp(12), dp(12));
        grid.setClipToPadding(false);
        grid.setHorizontalSpacing(dp(10));
        grid.setVerticalSpacing(dp(10));
        grid.setAdapter(adapter = new Adapter());
        grid.setOnItemClickListener((p, v, pos, id) -> choose(pos));
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        grid.setSelection(Themes.indexFor(this, widgetId));
        root.requestApplyInsets();
    }

    /** Before the first download: a short explanation instead of the grid. */
    private void showState() {
        boolean ready = Themes.ready(this);
        welcome.setVisibility(ready ? View.GONE : View.VISIBLE);
        grid.setVisibility(ready ? View.VISIBLE : View.GONE);
        download.setVisibility(Download.running ? View.GONE : View.VISIBLE);
        message.setText(Download.running ? "Downloading the themes…" : Download.error != null ? Download.error
            : "The clock's pictures come from the Moe-Counter project on GitHub.\nThis downloads them once (about 3 MB).");
        int n = ClockWidget.ids(this).length;
        hint.setText(!ready ? "" : themes.size() + " themes" + (widgetId != 0 ? " • tap one for this widget"
            : n > 0 ? " • tap one to change your clock" : " • tap one, then add the widget"));
        if (ready) adapter.notifyDataSetChanged();
    }

    @Override protected void onResume() {
        super.onResume();
        registerReceiver(minute, new IntentFilter(Intent.ACTION_TIME_TICK));
        adapter.notifyDataSetChanged();
        ClockWidget.updateAll(this); // also restarts the minute alarm if the system had stopped it
        battery.setVisibility(getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()) ? View.GONE : View.VISIBLE);
        Download.listener = this::showState;
        showState();
    }

    @Override protected void onPause() {
        super.onPause();
        Download.listener = null;
        unregisterReceiver(minute);
    }

    private void choose(int pos) {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        Themes.set(this, 0, pos);
        if (widgetId != 0) {
            Themes.set(this, widgetId, pos);
            ClockWidget.update(this, m, widgetId);
            finish();
            return;
        }
        for (int id : ClockWidget.ids(this)) { // opened from the app icon: change every clock
            Themes.set(this, id, pos);
            ClockWidget.update(this, m, id);
        }
        adapter.notifyDataSetChanged();
        Toast.makeText(this, themes.get(pos).name, Toast.LENGTH_SHORT).show();
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, float sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private final class Adapter extends BaseAdapter {
        @Override public int getCount() { return themes.size(); }
        @Override public Object getItem(int i) { return themes.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View old, ViewGroup parent) {
            LinearLayout card = (LinearLayout) old;
            if (card == null) {
                card = new LinearLayout(PickerActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.CENTER);
                card.setPadding(dp(8), dp(10), dp(8), dp(8));
                card.setLayoutParams(new GridView.LayoutParams(-1, dp(112)));
                ImageView clock = new ImageView(PickerActivity.this);
                clock.setScaleType(ImageView.ScaleType.CENTER);
                card.addView(clock, new LinearLayout.LayoutParams(-1, 0, 1));
                TextView name = text("", 12, 0xffd5d7e0);
                name.setSingleLine();
                card.addView(name, new LinearLayout.LayoutParams(-2, -2));
            }
            Themes.Theme t = themes.get(i);
            ((ImageView) card.getChildAt(0)).setImageBitmap(Themes.draw(PickerActivity.this, t, dp(Math.min(66, 138 / t.wide()))));
            boolean on = i == Themes.indexFor(PickerActivity.this, widgetId);
            ((TextView) card.getChildAt(1)).setText(t.name);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(on ? 0xff343a55 : 0xff23252e);
            bg.setCornerRadius(dp(16));
            if (on) bg.setStroke(dp(2), 0xff9db2ff);
            card.setBackground(bg);
            return card;
        }
    }
}
