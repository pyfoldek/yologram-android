package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.MaterialYou;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.TreeSet;

/** Statistics of one chat, counted on the phone from the messages already stored there. Nothing is requested or sent. */
public class ChatStatsSheet extends YologramSheet {

    public static class Author {
        public final String name;
        public final int count;

        public Author(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    public static class Stats {
        public int total, mine, media, activeDays, streak, firstDate, scanned;
        public final ArrayList<Author> authors = new ArrayList<>();
        public final int[] hours = new int[24];
        public final int[] weekdays = new int[7]; // from Monday
    }

    public static void show(Context context, int account, long dialogId, String title) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final Stats s = load(storage, dialogId);
            AndroidUtilities.runOnUIThread(() -> {
                if (context instanceof android.app.Activity && ((android.app.Activity) context).isFinishing()) {
                    return;
                }
                new ChatStatsSheet(context, title, s).show();
            });
        });
    }

    private static Stats load(MessagesStorage storage, long dialogId) {
        final Stats s = new Stats();
        final TreeSet<Long> days = new TreeSet<>();
        final Calendar c = Calendar.getInstance();
        SQLiteCursor cursor = null;
        try {
            cursor = storage.getDatabase().queryFinalized("SELECT date, out, media FROM messages_v2 WHERE uid = " + dialogId + " AND mid != 0");
            while (cursor.next()) {
                final int date = cursor.intValue(0);
                if (date <= 0) {
                    continue;
                }
                s.total++;
                if (cursor.intValue(1) != 0) s.mine++;
                if (cursor.intValue(2) >= 0) s.media++;
                if (s.firstDate == 0 || date < s.firstDate) s.firstDate = date;
                c.setTimeInMillis(date * 1000L);
                s.hours[c.get(Calendar.HOUR_OF_DAY)]++;
                s.weekdays[(c.get(Calendar.DAY_OF_WEEK) + 5) % 7]++;
                days.add((date * 1000L + c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)) / 86_400_000L);
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (cursor != null) {
                cursor.dispose();
            }
        }
        if (dialogId < 0) {
            loadAuthors(storage, dialogId, s);
        }
        s.activeDays = days.size();
        long previous = Long.MIN_VALUE;
        int run = 0;
        for (long d : days) {
            run = d == previous + 1 ? run + 1 : 1;
            previous = d;
            s.streak = Math.max(s.streak, run);
        }
        return s;
    }

    private static void loadAuthors(MessagesStorage storage, long dialogId, Stats s) {
        final HashMap<Long, Integer> counts = new HashMap<>();
        SQLiteCursor cursor = null;
        try {
            cursor = storage.getDatabase().queryFinalized("SELECT data FROM messages_v2 WHERE uid = " + dialogId + " AND mid > 0 ORDER BY date DESC LIMIT 2000");
            while (cursor.next()) {
                final NativeByteBuffer data = cursor.byteBufferValue(0);
                if (data == null) {
                    continue;
                }
                final TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                data.reuse();
                if (m != null && m.from_id != null) {
                    s.scanned++;
                    counts.merge(MessageObject.getPeerId(m.from_id), 1, Integer::sum);
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (cursor != null) {
                cursor.dispose();
            }
        }
        final ArrayList<Long> ids = new ArrayList<>(counts.keySet());
        ids.sort((a, b) -> Integer.compare(counts.get(b), counts.get(a)));
        for (int i = 0; i < ids.size() && s.authors.size() < 5; i++) {
            final String name = HighlightsSheet.name(storage, ids.get(i));
            if (name != null) {
                s.authors.add(new Author(name, counts.get(ids.get(i))));
            }
        }
        if (s.authors.size() < 2) {
            s.authors.clear(); // a channel writes everything itself
        }
    }

    private static String number(int n) {
        return LocaleController.formatNumber(n, ' ');
    }

    private View card(Context context, String value, String label, boolean accent) {
        final LinearLayout l = new LinearLayout(context);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        final GradientDrawable bg = new GradientDrawable();
        bg.setColor(MaterialYou.role(accent ? MaterialYou.R_PRIMARY_CONTAINER : MaterialYou.R_SURFACE_HIGHEST));
        bg.setCornerRadius(MaterialYou.radius(20));
        l.setBackground(bg);
        final int ink = MaterialYou.role(accent ? MaterialYou.R_ON_PRIMARY_CONTAINER : MaterialYou.R_ON_SURFACE);
        l.addView(text(context, value, 22, ink, true));
        final TextView sub = text(context, label, 13, ink, false);
        sub.setAlpha(0.8f);
        l.addView(sub);
        return l;
    }

    private void pair(LinearLayout root, View a, View b) {
        final LinearLayout row = new LinearLayout(root.getContext());
        row.addView(a, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, 0, 0, 4, 0));
        row.addView(b, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, 4, 0, 0, 0));
        root.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
    }

    public ChatStatsSheet(Context context, String name, Stats s) {
        super(context, MaterialYou.s("Chat statistics", "Статистика чата"), name);
        final int onSurface = MaterialYou.role(MaterialYou.R_ON_SURFACE), variant = MaterialYou.role(MaterialYou.R_ON_SURFACE_VARIANT);

        if (s.total == 0) {
            root.addView(text(context, MaterialYou.s("No messages of this chat are stored on the phone yet.", "На телефоне пока нет сообщений этого чата."), 15, variant, false));
        } else {
            pair(root, card(context, number(s.total), MaterialYou.s("messages", "сообщений"), true),
                card(context, Math.round(100f * s.mine / s.total) + "%", MaterialYou.s("written by you", "написано тобой"), true));
            pair(root, card(context, number(s.activeDays), MaterialYou.s("active days", "активных дней"), false),
                card(context, number(s.streak), MaterialYou.s("days in a row, best", "дней подряд, рекорд"), false));
            pair(root, card(context, number(Math.round(s.total / (float) Math.max(1, s.activeDays))), MaterialYou.s("per active day", "в активный день"), false),
                card(context, number(s.media), MaterialYou.s("with media or links", "с медиа и ссылками"), false));

            if (!s.authors.isEmpty()) {
                root.addView(text(context, MaterialYou.s("Who writes most", "Кто пишет чаще"), 15, onSurface, true), wide(12, 6));
                for (Author a : s.authors) {
                    root.addView(new AuthorRow(context, a, s.authors.get(0).count), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40, 0, 0, 0, 6));
                }
                root.addView(text(context, MaterialYou.s("Among the last ", "Среди последних ") + number(s.scanned) + MaterialYou.s(" messages", " сообщений"), 13, variant, false));
            }
            root.addView(text(context, MaterialYou.s("By hour", "По часам"), 15, onSurface, true), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 6));
            root.addView(new Bars(context, s.hours, new String[]{"0", null, null, null, null, null, "6", null, null, null, null, null, "12", null, null, null, null, null, "18", null, null, null, null, "23"}), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 104));
            root.addView(text(context, MaterialYou.s("By day of the week", "По дням недели"), 15, onSurface, true), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 14, 0, 6));
            final String[] week = MaterialYou.s("Mon,Tue,Wed,Thu,Fri,Sat,Sun", "Пн,Вт,Ср,Чт,Пт,Сб,Вс").split(",");
            root.addView(new Bars(context, s.weekdays, week), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 104));
            root.addView(text(context, MaterialYou.s("Counted from messages stored on this phone, since ", "Посчитано по сообщениям, сохранённым на этом телефоне, с ") + LocaleController.formatDateChat(s.firstDate) + ".", 13, variant, false),
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 14, 0, 0));
        }
    }

    /** A name on a bar whose length is the share of the most active author. */
    private static class AuthorRow extends View {
        private final Author author;
        private final float share;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint text = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Springs.Value grow = new Springs.Value(this, 90f, 0.85f);

        AuthorRow(Context context, Author author, int max) {
            super(context);
            this.author = author;
            share = author.count / (float) Math.max(1, max);
            text.setTextSize(dp(15));
            setContentDescription(author.name + ", " + author.count);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            grow.set(0f);
            post(() -> grow.to(1f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float r = Math.min(getHeight() / 2f, MaterialYou.radius(14));
            rect.set(0, 0, getWidth(), getHeight());
            paint.setColor(MaterialYou.role(MaterialYou.R_SURFACE_HIGHEST));
            canvas.drawRoundRect(rect, r, r, paint);
            rect.right = Math.max(2 * r, Math.min(getWidth(), getWidth() * share * grow.get()));
            paint.setColor(MaterialYou.role(MaterialYou.R_SECONDARY_CONTAINER));
            canvas.drawRoundRect(rect, r, r, paint);
            text.setColor(MaterialYou.role(MaterialYou.R_ON_SURFACE));
            final String count = number(author.count);
            final float y = getHeight() / 2f - (text.ascent() + text.descent()) / 2f, countWidth = text.measureText(count);
            canvas.drawText(count, getWidth() - dp(14) - countWidth, y, text);
            canvas.drawText(android.text.TextUtils.ellipsize(author.name, text, getWidth() - countWidth - dp(42), android.text.TextUtils.TruncateAt.END).toString(), dp(14), y, text);
        }
    }

    /** Bars that rise one after another; the tallest is filled with the accent colour. */
    private static class Bars extends View {
        private final int[] values;
        private final String[] labels;
        private int max = 1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Springs.Value rise = new Springs.Value(this, 60f, 1f);

        Bars(Context context, int[] values, String[] labels) {
            super(context);
            this.values = values;
            this.labels = labels;
            for (int v : values) max = Math.max(max, v);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTextSize(dp(11));
            text.setColor(MaterialYou.role(MaterialYou.R_ON_SURFACE_VARIANT));
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            rise.set(0f);
            post(() -> rise.to(1f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final int n = values.length;
            final float cell = getWidth() / (float) n, gap = n > 12 ? dp(2) : dp(5);
            final float bottom = getHeight() - dp(20), full = bottom - dp(4);
            for (int i = 0; i < n; i++) {
                final float t = Math.max(0f, Math.min(1f, rise.get() * 1.6f - 0.6f * i / n));
                final float eased = 1f - (1f - t) * (1f - t) * (1f - t);
                final float h = Math.max(dp(4), full * values[i] / max * eased);
                paint.setColor(MaterialYou.role(values[i] == max ? MaterialYou.R_PRIMARY : MaterialYou.R_SECONDARY_CONTAINER));
                rect.set(i * cell + gap / 2f, bottom - h, (i + 1) * cell - gap / 2f, bottom);
                final float r = Math.min(rect.width() / 2f, dp(8));
                canvas.drawRoundRect(rect, r, r, paint);
                if (labels[i] != null) {
                    canvas.drawText(labels[i], rect.centerX(), getHeight() - dp(4), text);
                }
            }
        }
    }
}
