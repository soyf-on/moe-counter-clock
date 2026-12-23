package moe.clock;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Fetches the pictures from Moe-Counter (they belong to their artists, so they are not inside this app).
 * It is one .tar.gz of a fixed version; every picture has to match the checksum in themes.json.
 */
final class Download {
    interface Listener { void changed(); }

    // only touched on the main thread
    static boolean running;
    static String error;
    static Listener listener;

    static void start(Context context) {
        if (running) return;
        Context c = context.getApplicationContext();
        running = true;
        error = null;
        tell();
        new Thread(() -> {
            String problem = null;
            try { fetch(c); }
            catch (Exception e) {
                android.util.Log.w("MoeClock", "download failed", e);
                problem = e instanceof BadFile ? "The download was damaged. Please try again." : "Couldn't download the themes. Check your internet connection and try again.";
            }
            String result = problem;
            new Handler(Looper.getMainLooper()).post(() -> {
                running = false;
                error = result;
                if (result == null) ClockWidget.updateAll(c);
                tell();
            });
        }).start();
    }

    private static void tell() { if (listener != null) listener.changed(); }

    private static final class BadFile extends IOException { BadFile(String m) { super(m); } }

    private static void fetch(Context c) throws Exception {
        Map<String, Themes.Part> wanted = new HashMap<>();
        for (Themes.Theme t : Themes.all(c)) for (Themes.Part p : t.parts.values()) wanted.put(p.file, p);
        File fresh = new File(c.getNoBackupFilesDir(), "themes.new");
        delete(fresh);

        HttpURLConnection http = (HttpURLConnection) new URL(Themes.source(c)).openConnection();
        http.setConnectTimeout(15000);
        http.setReadTimeout(30000);
        try {
            if (http.getResponseCode() != 200) throw new IOException("HTTP " + http.getResponseCode());
            try (InputStream in = new GZIPInputStream(new BufferedInputStream(http.getInputStream(), 1 << 16))) {
                byte[] head = new byte[512];
                while (!wanted.isEmpty()) {
                    readFully(in, head, 512);
                    if (head[0] == 0) break; // end of the archive
                    String name = text(head, 0, 100);
                    long size = Long.parseLong(text(head, 124, 12).trim(), 8), padded = (size + 511) / 512 * 512;
                    // "Moe-Counter-<version>/assets/theme/miku/0.png" -> "miku/0.png"
                    int at = name.indexOf("/assets/theme/");
                    Themes.Part p = at < 0 ? null : wanted.remove(name.substring(at + 14));
                    if (p == null) { skip(in, padded); continue; }
                    if (size > 5_000_000) throw new BadFile(name + " is too big");
                    byte[] data = new byte[(int) size];
                    readFully(in, data, data.length);
                    skip(in, padded - size);
                    if (!p.sha256.equals(hex(MessageDigest.getInstance("SHA-256").digest(data)))) throw new BadFile(name);
                    File out = new File(fresh, p.file); // the name comes from our own list, not from the archive
                    out.getParentFile().mkdirs();
                    try (FileOutputStream f = new FileOutputStream(out)) { f.write(data); }
                }
            }
        } finally { http.disconnect(); }
        if (!wanted.isEmpty()) throw new BadFile("missing: " + wanted.keySet());
        File dir = Themes.dir(c);
        delete(dir);
        if (!fresh.renameTo(dir)) throw new IOException("could not save the themes");
    }

    private static String text(byte[] b, int from, int length) {
        int n = 0;
        while (n < length && b[from + n] != 0) n++;
        return new String(b, from, n, StandardCharsets.UTF_8);
    }

    private static void readFully(InputStream in, byte[] b, int length) throws IOException {
        for (int at = 0, n; at < length; at += n) if ((n = in.read(b, at, length - at)) < 0) throw new EOFException();
    }

    private static void skip(InputStream in, long length) throws IOException {
        byte[] b = new byte[8192];
        for (int n; length > 0; length -= n) if ((n = in.read(b, 0, (int) Math.min(b.length, length))) < 0) throw new EOFException();
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x));
        return s.toString();
    }

    private static void delete(File f) {
        File[] inside = f.listFiles();
        if (inside != null) for (File x : inside) delete(x);
        f.delete();
    }
}
