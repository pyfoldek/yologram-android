package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;
import org.telegram.ui.ActionBar.MaterialYou;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;

/**
 * Yologram settings as one JSON file, to move them to another phone. Holds look, behaviour and snippets; never PINs,
 * server tokens, account ids, deleted messages or the per-chat silent list.
 */
public class NullgramBackup {

    private static final String FORMAT = "yologram-settings";
    private static final int MAX_SIZE = 512 * 1024;
    private static final String[] FILES = {"nullgram_config", "nullgram_material_you", "nullgram_ghost"};

    private static SharedPreferences prefs(String name) {
        return ApplicationLoader.applicationContext.getSharedPreferences(name, 0);
    }

    public static void export(Activity activity) {
        Utilities.globalQueue.postRunnable(() -> {
            try {
                final JSONObject files = new JSONObject();
                for (String name : FILES) {
                    final JSONObject values = new JSONObject();
                    for (Map.Entry<String, ?> e : prefs(name).getAll().entrySet()) {
                        final Object v = e.getValue();
                        final String type = v instanceof Boolean ? "b" : v instanceof Integer ? "i" : v instanceof Float ? "f" : v instanceof String ? "s" : null;
                        if (type != null) { // sets hold chat ids and stay on this phone
                            values.put(e.getKey(), new JSONObject().put("t", type).put("v", v instanceof Float ? (double) (Float) v : v));
                        }
                    }
                    files.put(name, values);
                }
                final File dir = new File(ApplicationLoader.getFilesDirFixed("cache"), "export");
                dir.mkdirs();
                final File file = new File(dir, "yologram-settings.json");
                try (FileOutputStream out = new FileOutputStream(file)) {
                    out.write(new JSONObject().put("format", FORMAT).put("version", 1).put("files", files).toString(2).getBytes("UTF-8"));
                }
                AndroidUtilities.runOnUIThread(() -> ChatTools.shareFile(activity, file, "application/json", MaterialYou.s("Save settings", "Сохранить настройки")));
            } catch (Throwable t) {
                FileLog.e(t);
            }
        });
    }

    /** Reads the whole file before changing anything, so a broken one leaves the settings as they were. */
    public static boolean restore(Context context, Uri uri) {
        try {
            final java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            try (InputStream in = context.getContentResolver().openInputStream(uri)) {
                final byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > MAX_SIZE) {
                        return false;
                    }
                }
            }
            final JSONObject root = new JSONObject(bo.toString("UTF-8"));
            if (!FORMAT.equals(root.optString("format")) || root.optInt("version") != 1) {
                return false;
            }
            final JSONObject files = root.getJSONObject("files");
            final SharedPreferences.Editor[] editors = new SharedPreferences.Editor[FILES.length];
            for (int i = 0; i < FILES.length; i++) {
                final JSONObject values = files.optJSONObject(FILES[i]);
                if (values == null) {
                    continue;
                }
                final Map<String, ?> current = prefs(FILES[i]).getAll();
                editors[i] = prefs(FILES[i]).edit();
                for (Iterator<String> it = values.keys(); it.hasNext(); ) {
                    final String key = it.next();
                    final JSONObject v = values.getJSONObject(key);
                    final Object old = current.get(key);
                    switch (v.getString("t")) {
                        // a value of another type would crash the getter that reads it later
                        case "b": if (old == null || old instanceof Boolean) editors[i].putBoolean(key, v.getBoolean("v")); break;
                        case "i": if (old == null || old instanceof Integer) editors[i].putInt(key, v.getInt("v")); break;
                        case "f": if (old == null || old instanceof Float) editors[i].putFloat(key, (float) v.getDouble("v")); break;
                        case "s": if (old == null || old instanceof String) editors[i].putString(key, v.getString("v")); break;
                        default: return false;
                    }
                }
            }
            for (SharedPreferences.Editor e : editors) {
                if (e != null) {
                    e.commit();
                }
            }
            GhostMode.reload();
            return true;
        } catch (Throwable t) {
            FileLog.e(t);
            return false;
        }
    }
}
