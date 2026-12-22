package org.telegram.messenger;

import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import org.telegram.ui.ActionBar.MaterialYou;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * "Undo sending": a text message waits a few seconds on the phone and can be taken back into the input field.
 * It leaves at once when another message is sent or the chat is left, so the order never changes and nothing is held back.
 * Everything here runs on the UI thread.
 */
public class UndoSend {

    private static final int DELAY_MS = 5000;

    private static final ArrayList<SendMessagesHelper.SendMessageParams> pending = new ArrayList<>();
    private static final Runnable COMMIT = UndoSend::flush;
    private static int account;
    private static CharSequence original;
    private static WeakReference<ChatActivity> chat = new WeakReference<>(null);
    private static boolean flushing;
    private static Bulletin bulletin;

    public static boolean isAvailable(ChatActivity fragment, int scheduleDate, long payStars, boolean forwarding) {
        return NullgramConfig.undoSend() && fragment != null && fragment.getParentActivity() != null
            && scheduleDate == 0 && payStars == 0 && !forwarding && fragment.getChatMode() == ChatActivity.MODE_DEFAULT;
    }

    /** Holds one part of a message; a long text arrives as several parts, the first of them with first = true. */
    public static void hold(ChatActivity fragment, int currentAccount, SendMessagesHelper.SendMessageParams params, CharSequence text, boolean first) {
        if (first) {
            flush();
            account = currentAccount;
            original = new SpannableStringBuilder(text);
            chat = new WeakReference<>(fragment);
        }
        params.sendAnimationData = null; // it describes the input field as it was when the button was pressed
        pending.add(params);
        if (first) {
            AndroidUtilities.runOnUIThread(COMMIT, DELAY_MS + 250);
            bulletin = BulletinFactory.of(fragment).createSimpleBulletin(R.raw.timer_3, MaterialYou.s("Sending in 5 seconds", "Отправится через 5 секунд"), MaterialYou.s("Undo", "Отменить"), Bulletin.DURATION_PROLONG, UndoSend::undo);
            bulletin.show();
        }
    }

    private static void undo() {
        AndroidUtilities.cancelRunOnUIThread(COMMIT);
        if (pending.isEmpty()) {
            return;
        }
        final MessageObject reply = pending.get(0).replyQuote == null ? pending.get(0).replyToMsg : null;
        final CharSequence text = original;
        final ChatActivity fragment = chat.get();
        clear();
        if (fragment == null || fragment.getChatActivityEnterView() == null) {
            return;
        }
        final CharSequence typed = fragment.getChatActivityEnterView().getFieldText();
        fragment.getChatActivityEnterView().setFieldText(TextUtils.isEmpty(typed) ? text : new SpannableStringBuilder(text).append("\n").append(typed));
        if (reply != null && !fragment.isThreadChat()) {
            fragment.showFieldPanelForReply(reply);
        }
    }

    private static void clear() {
        pending.clear();
        if (bulletin != null) {
            bulletin.hide();
            bulletin = null;
        }
        original = null;
        chat = new WeakReference<>(null);
    }

    /** Sends what is waiting. */
    public static void flush() {
        AndroidUtilities.cancelRunOnUIThread(COMMIT);
        if (pending.isEmpty()) {
            return;
        }
        final ArrayList<SendMessagesHelper.SendMessageParams> out = new ArrayList<>(pending);
        final int from = account;
        clear();
        flushing = true;
        try {
            for (SendMessagesHelper.SendMessageParams p : out) {
                SendMessagesHelper.getInstance(from).sendMessage(p);
            }
        } finally {
            flushing = false;
        }
    }

    /** Anything else being sent goes after the waiting text. */
    static void beforeOtherMessage() {
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            if (!flushing) {
                flush();
            }
        } else {
            AndroidUtilities.runOnUIThread(UndoSend::flush);
        }
    }
}
