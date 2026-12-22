package org.telegram.messenger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Which Telegram users run Yologram. The server is never asked about a person: the app sends the first three hex digits
 * of the id's SHA-256, gets every Yologram user in that bucket and looks for the full hash on the phone.
 */
public class NullgramUsers {

    private static final long ASK_AGAIN_MS = 10 * 60 * 1000L;
    private static final int PREFIX = 3;

    private static class Bucket {
        long time;
        final HashSet<String> badge = new HashSet<>();
        final HashSet<String> profile = new HashSet<>();
    }

    private static final HashSet<Long> yes = new HashSet<>();
    private static final HashMap<Long, Long> asked = new HashMap<>();
    private static final HashMap<String, Bucket> buckets = new HashMap<>();

    public static boolean has(long userId) {
        synchronized (yes) {
            return yes.contains(userId);
        }
    }

    /** Looks the user up in the background; onChange runs on the UI thread if the answer changed anything. */
    public static void ensure(final long userId, final Runnable onChange) {
        if (NullgramSync.BASE.isEmpty() || userId <= 0) {
            return;
        }
        final long now = System.currentTimeMillis();
        synchronized (asked) {
            final Long last = asked.get(userId);
            if (last != null && now - last < ASK_AGAIN_MS) {
                return;
            }
            asked.put(userId, now);
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                final String hash = hash(userId);
                final boolean badge = bucket(hash).badge.contains(hash);
                final boolean changed;
                synchronized (yes) {
                    changed = badge ? yes.add(userId) : yes.remove(userId);
                }
                if (changed && onChange != null) {
                    AndroidUtilities.runOnUIThread(onChange);
                }
            } catch (Throwable ignore) {
            }
        });
    }

    /** True when the user shares a banner or a thought. Blocks on the network: call it on globalQueue. */
    static boolean hasProfile(long userId) throws Exception {
        final String hash = hash(userId);
        return bucket(hash).profile.contains(hash);
    }

    /** Only touched from globalQueue, so the cache needs no lock. */
    private static Bucket bucket(String hash) throws Exception {
        final String prefix = hash.substring(0, PREFIX);
        final Bucket cached = buckets.get(prefix);
        if (cached != null && System.currentTimeMillis() - cached.time < ASK_AGAIN_MS) {
            return cached;
        }
        final HttpURLConnection c = (HttpURLConnection) new URL(NullgramSync.BASE + "/bucket/" + prefix).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        try {
            if (c.getResponseCode() != 200) {
                throw new Exception("HTTP " + c.getResponseCode());
            }
            final Bucket b = new Bucket();
            b.time = System.currentTimeMillis();
            final JSONArray users = new JSONObject(new String(NullgramSync.readAll(c.getInputStream()), "UTF-8")).getJSONArray("users");
            for (int i = 0; i < users.length(); i++) {
                final JSONObject u = users.getJSONObject(i);
                if (u.optBoolean("b")) {
                    b.badge.add(u.getString("h"));
                }
                if (u.optBoolean("p")) {
                    b.profile.add(u.getString("h"));
                }
            }
            buckets.put(prefix, b);
            return b;
        } finally {
            c.disconnect();
        }
    }

    private static String hash(long userId) throws Exception {
        final StringBuilder sb = new StringBuilder();
        for (byte x : MessageDigest.getInstance("SHA-256").digest(Long.toString(userId).getBytes("UTF-8"))) {
            sb.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
        }
        return sb.toString();
    }
}
