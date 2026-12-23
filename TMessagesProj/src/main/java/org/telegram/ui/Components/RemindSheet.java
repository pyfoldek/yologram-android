package org.telegram.ui.Components;

import android.content.Context;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.MaterialYou;

import java.util.ArrayList;
import java.util.Calendar;

/** "Remind me about this message": a copy is scheduled in Saved Messages, so Telegram itself sends the reminder to every device. */
public class RemindSheet extends YologramSheet {

    /** picked gets unix time; custom opens a date picker. */
    public RemindSheet(Context context, CharSequence message, Utilities.Callback<Integer> picked, Runnable custom) {
        super(context, MaterialYou.s("Remind me", "Напомнить"), message);
        final Calendar now = Calendar.getInstance();
        final Calendar hour = (Calendar) now.clone();
        hour.add(Calendar.HOUR_OF_DAY, 1);
        final boolean today = now.get(Calendar.HOUR_OF_DAY) < 18;
        final Calendar evening = at(now, today ? 0 : 1, 19);
        final Calendar morning = at(now, 1, 9);
        final Calendar week = at(now, 7, 9);
        grid(
            option(R.drawable.msg_recent, 0xFF1CA5ED, MaterialYou.s("In an hour", "Через час"), hour, picked),
            option(R.drawable.msg_mute_1h, 0xFFB659FF, today ? MaterialYou.s("This evening", "Сегодня вечером") : MaterialYou.s("Tomorrow evening", "Завтра вечером"), evening, picked),
            option(R.drawable.msg_notifications, 0xFFF38B31, MaterialYou.s("Tomorrow morning", "Завтра утром"), morning, picked),
            option(R.drawable.msg_calendar, 0xFF55CA47, MaterialYou.s("In a week", "Через неделю"), week, picked),
            tile(R.drawable.msg_calendar2, 0xFFF45255, MaterialYou.s("Another time", "Другое время"), MaterialYou.s("Pick a date and time", "Выбрать дату и время"), false, custom)
        );
        root.addView(text(context, MaterialYou.s("The message comes to Saved Messages at that time, on all your devices.", "В это время сообщение придёт в «Избранное» на всех твоих устройствах."), 13, MaterialYou.role(MaterialYou.R_ON_SURFACE_VARIANT), false), wide(6, 0));
    }

    private static Calendar at(Calendar now, int days, int hour) {
        final Calendar c = (Calendar) now.clone();
        c.add(Calendar.DAY_OF_YEAR, days);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        return c;
    }

    private android.view.View option(int icon, int tint, String title, Calendar time, Utilities.Callback<Integer> picked) {
        final int date = (int) (time.getTimeInMillis() / 1000);
        return tile(icon, tint, title, LocaleController.formatDateTime(date, true), false, () -> picked.run(date));
    }

    /** Returns false when the message could not be scheduled. */
    public static boolean schedule(int account, MessageObject message, int date) {
        final ArrayList<MessageObject> list = new ArrayList<>();
        list.add(message);
        return SendMessagesHelper.getInstance(account).sendMessage(list, UserConfig.getInstance(account).getClientUserId(), false, false, true, date, null, -1, 0) == 0;
    }
}
