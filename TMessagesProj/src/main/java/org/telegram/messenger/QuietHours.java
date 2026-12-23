package org.telegram.messenger;

import java.util.Calendar;
import java.util.Locale;

/** Every day between two times notifications arrive without sound and vibration. Calls still ring. */
public class QuietHours {

    public static boolean isNow() {
        if (!NullgramConfig.quietHours()) {
            return false;
        }
        final Calendar c = Calendar.getInstance();
        return contains(NullgramConfig.quietFrom(), NullgramConfig.quietTo(), c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE));
    }

    /** Minutes of the day; a range may pass midnight. Equal ends mean the whole day. */
    static boolean contains(int from, int to, int now) {
        return from < to ? now >= from && now < to : now >= from || now < to;
    }

    public static String format(int minutes) {
        return String.format(Locale.US, "%02d:%02d", minutes / 60 % 24, minutes % 60);
    }

    public static String range() {
        return format(NullgramConfig.quietFrom()) + " – " + format(NullgramConfig.quietTo());
    }
}
