package moe.clock;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** The themes (listed in assets/themes.json, pictures fetched by Download), the theme chosen per widget, and drawing the time. */
final class Themes {
    static final class Part { String file, sha256; int w, h; }

    static final class Theme {
        String name;
        int h;
        boolean framed, noNumbers;
        final Map<String, Part> parts = new HashMap<>();
        float colon() { return framed ? 0 : h * 0.18f; }
        /** widest possible "00:00" as a multiple of the digit height, so the size never jumps */
        float wide() {
            int digit = 0;
            for (int i = 0; i < 10; i++) digit = Math.max(digit, parts.get("" + i).w);
            return (4 * digit + colon() + (framed ? parts.get("_start").w + parts.get("_end").w : 0)) / h;
        }
    }

    private static List<Theme> cache;
    private static String source;

    static String source(Context c) { all(c); return source; }

    /** One folder per version of the pictures, so an app update that needs other pictures downloads them again. */
    static File dir(Context c) { return new File(c.getNoBackupFilesDir(), "themes-" + Integer.toHexString(source(c).hashCode())); }

    static boolean ready(Context c) { return dir(c).isDirectory(); }

    static synchronized List<Theme> all(Context c) {
        if (cache != null) return cache;
        try (InputStream in = c.getAssets().open("themes.json")) {
            ByteArrayOutputStream text = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) text.write(buf, 0, n);
            JSONObject file = new JSONObject(text.toString("UTF-8"));
            source = file.getString("source");
            JSONArray a = file.getJSONArray("themes");
            List<Theme> out = new ArrayList<>();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i), ps = o.getJSONObject("parts");
                Theme t = new Theme();
                t.name = o.getString("name");
                t.h = o.getInt("h");
                t.noNumbers = o.getBoolean("noNumbers");
                for (Iterator<String> k = ps.keys(); k.hasNext(); ) {
                    String key = k.next();
                    JSONObject j = ps.getJSONObject(key);
                    Part p = new Part();
                    p.file = t.name + "/" + j.getString("f");
                    p.sha256 = j.getString("sha256");
                    p.w = j.getInt("w");
                    p.h = j.getInt("h");
                    t.parts.put(key, p);
                }
                t.framed = t.parts.containsKey("_start");
                out.add(t);
            }
            return cache = out;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Draws the current time, digits `height` pixels tall. */
    static Bitmap draw(Context c, Theme t, float height) {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        if (!DateFormat.is24HourFormat(c)) hour = hour % 12 == 0 ? 12 : hour % 12;
        int min = now.get(Calendar.MINUTE);
        List<String> keys = new ArrayList<>();
        if (t.framed) keys.add("_start");
        keys.add("" + hour / 10); keys.add("" + hour % 10); keys.add(":"); keys.add("" + min / 10); keys.add("" + min % 10);
        if (t.framed) keys.add("_end");

        File dir = dir(c);
        if (!dir.isDirectory()) return plain(String.format(Locale.ROOT, "%02d:%02d", hour, min), height);

        float f = height / t.h, width = 0;
        for (String k : keys) width += (k.equals(":") ? t.colon() : t.parts.get(k).w) * f;
        Bitmap out = Bitmap.createBitmap(Math.max(1, Math.round(width)), Math.max(1, Math.round(height)), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        float x = 0, colonX = 0;
        for (String k : keys) {
            if (k.equals(":")) {
                colonX = x + t.colon() * f / 2;
                x += t.colon() * f;
                continue;
            }
            Part p = t.parts.get(k);
            Bitmap b = BitmapFactory.decodeFile(new File(dir, p.file).getPath());
            if (b != null) {
                if (f < 0.6f) { // shrinking a lot: go through a clean half-size step first
                    b = Bitmap.createScaledBitmap(b, Math.max(1, b.getWidth() / 2), Math.max(1, b.getHeight() / 2), true);
                }
                // enlarged pixel art stays crisp, everything else is smoothed
                Paint paint = new Paint(f > 1 ? 0 : Paint.FILTER_BITMAP_FLAG);
                paint.setFilterBitmap(f <= 1);
                canvas.drawBitmap(b, null, new RectF(Math.round(x), Math.round(height - p.h * f), Math.round(x + p.w * f), Math.round(height)), paint);
            }
            x += p.w * f;
        }
        // Moe-Counter has no ":" so draw one (on top, without a gap, for one-piece themes like capoo-2)
        float r = height * (t.framed ? 0.025f : 0.0425f), off = height * 0.07f + r;
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(t.framed ? 0xff333333 : 0xffffffff);
        edge.setColor(0x73000000);
        for (int s = -1; s <= 1; s += 2) {
            if (!t.framed) canvas.drawCircle(colonX, height / 2 + s * off, r + height * 0.01f, edge);
            canvas.drawCircle(colonX, height / 2 + s * off, r, dot);
        }
        return out;
    }

    /** Simple digits, until the themes are downloaded. */
    private static Bitmap plain(String time, float height) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(height * 0.8f);
        p.setColor(0xffffffff);
        p.setShadowLayer(height * 0.03f, 0, height * 0.01f, 0xb0000000);
        Bitmap out = Bitmap.createBitmap(Math.round(p.measureText(time) + height * 0.1f), Math.max(1, Math.round(height)), Bitmap.Config.ARGB_8888);
        new Canvas(out).drawText(time, height * 0.05f, height * 0.78f, p);
        return out;
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("themes", 0); }

    /** Theme of one widget; id 0 = the default for new widgets. */
    static int indexFor(Context c, int widgetId) {
        String name = prefs(c).getString("w" + widgetId, prefs(c).getString("w0", "moebooru"));
        List<Theme> all = all(c);
        int normal = 0;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).name.equals(name)) return i;
            if (all.get(i).name.equals("moebooru")) normal = i;
        }
        return normal; // the saved theme no longer exists
    }

    static void set(Context c, int widgetId, int index) {
        prefs(c).edit().putString("w" + widgetId, all(c).get(index).name).apply();
    }

    static void forget(Context c, int widgetId) { prefs(c).edit().remove("w" + widgetId).apply(); }
}
