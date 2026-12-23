package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.MaterialYou;

import java.util.ArrayList;
import java.util.HashMap;

/** The messages of a chat that got the most reactions, replies and forwards, picked on the phone from what is stored there. */
public class HighlightsSheet extends YologramSheet {

    private static final int SCAN = 2000, SHOW = 20;

    public static class Entry {
        public int id, date, reactions, replies, score;
        public String author, text;
    }

    public static void show(Context context, int account, long dialogId, String chat, Utilities.Callback<Integer> open) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final ArrayList<Entry> list = load(storage, dialogId);
            AndroidUtilities.runOnUIThread(() -> {
                if (context instanceof android.app.Activity && ((android.app.Activity) context).isFinishing()) {
                    return;
                }
                new HighlightsSheet(context, chat, list, open).show();
            });
        });
    }

    static String name(MessagesStorage storage, long id) {
        if (id > 0) {
            final TLRPC.User user = storage.getUser(id);
            return user == null ? null : UserObject.getUserName(user);
        }
        final TLRPC.Chat chat = id == 0 ? null : storage.getChat(-id);
        return chat == null ? null : chat.title;
    }

    private static String excerpt(TLRPC.Message m) {
        if (!TextUtils.isEmpty(m.message)) {
            final String t = m.message.replace('\n', ' ').trim();
            return t.length() > 200 ? t.substring(0, 200) + "…" : t;
        }
        if (m.media instanceof TLRPC.TL_messageMediaPhoto) return MaterialYou.s("Photo", "Фото");
        if (m.media instanceof TLRPC.TL_messageMediaPoll) return MaterialYou.s("Poll", "Опрос");
        if (m.media instanceof TLRPC.TL_messageMediaDocument) {
            return MessageObject.isVoiceMessage(m) ? MaterialYou.s("Voice message", "Голосовое") : MessageObject.isVideoMessage(m) ? MaterialYou.s("Video", "Видео") : MessageObject.isStickerMessage(m) ? MaterialYou.s("Sticker", "Стикер") : MaterialYou.s("File", "Файл");
        }
        return null;
    }

    private static ArrayList<Entry> load(MessagesStorage storage, long dialogId) {
        final ArrayList<Entry> list = new ArrayList<>();
        final HashMap<Entry, Long> authors = new HashMap<>();
        SQLiteCursor cursor = null;
        try {
            cursor = storage.getDatabase().queryFinalized("SELECT data FROM messages_v2 WHERE uid = " + dialogId + " AND mid > 0 ORDER BY date DESC LIMIT " + SCAN);
            while (cursor.next()) {
                final NativeByteBuffer data = cursor.byteBufferValue(0);
                if (data == null) {
                    continue;
                }
                final TLRPC.Message m = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);
                data.reuse();
                if (m == null || m.action != null && !(m.action instanceof TLRPC.TL_messageActionEmpty)) {
                    continue;
                }
                final Entry e = new Entry();
                if (m.reactions != null && m.reactions.results != null) {
                    for (TLRPC.ReactionCount r : m.reactions.results) {
                        e.reactions += r.count;
                    }
                }
                e.replies = m.replies == null ? 0 : m.replies.replies;
                e.score = e.reactions * 2 + e.replies * 3 + m.forwards * 2;
                e.text = e.score > 0 ? excerpt(m) : null;
                if (e.text == null) {
                    continue;
                }
                e.id = m.id;
                e.date = m.date;
                authors.put(e, MessageObject.getFromChatId(m));
                list.add(e);
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            if (cursor != null) {
                cursor.dispose();
            }
        }
        list.sort((a, b) -> a.score != b.score ? Integer.compare(b.score, a.score) : Integer.compare(b.date, a.date));
        final ArrayList<Entry> top = new ArrayList<>(list.subList(0, Math.min(SHOW, list.size())));
        for (Entry e : top) {
            e.author = name(storage, authors.get(e));
        }
        return top;
    }

    public HighlightsSheet(Context context, String chat, ArrayList<Entry> list, Utilities.Callback<Integer> open) {
        super(context, MaterialYou.s("Highlights", "Главное в чате"), chat);
        final int ink = MaterialYou.role(MaterialYou.R_ON_SURFACE), variant = MaterialYou.role(MaterialYou.R_ON_SURFACE_VARIANT);
        if (list.isEmpty()) {
            root.addView(text(context, MaterialYou.s("Nothing stands out yet: no stored message has reactions, replies or forwards. Scroll the chat up to load more.", "Пока ничего не выделяется: у сохранённых сообщений нет реакций, ответов и пересылок. Пролистай чат вверх, чтобы загрузить больше."), 15, variant, false));
            return;
        }
        for (Entry e : list) {
            final LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            row.setBackground(shape(MaterialYou.role(MaterialYou.R_SURFACE_HIGHEST), 20));
            final TextView head = text(context, (e.author == null ? "" : e.author + " · ") + LocaleController.formatDateChat(e.date), 13, MaterialYou.role(MaterialYou.R_PRIMARY), true);
            head.setSingleLine(true);
            head.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            row.addView(head);
            final TextView body = text(context, e.text, 15, ink, false);
            body.setMaxLines(3);
            body.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(body, wide(2, 0));
            final StringBuilder counts = new StringBuilder();
            if (e.reactions > 0) counts.append(MaterialYou.s("Reactions: ", "Реакции: ")).append(e.reactions);
            if (e.replies > 0) counts.append(counts.length() > 0 ? "  ·  " : "").append(MaterialYou.s("Replies: ", "Ответы: ")).append(e.replies);
            if (counts.length() > 0) {
                row.addView(text(context, counts, 13, variant, false), wide(4, 0));
            }
            Springs.pressable(row).setOnClickListener((View v) -> {
                dismiss();
                open.run(e.id);
            });
            root.addView(row, wide(0, 6));
        }
    }
}
