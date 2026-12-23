package org.telegram.messenger;

import android.os.SystemClock;

/** Pauses whatever is playing after a while. Lives as long as the process, like the playback itself. */
public class SleepTimer {

    private static long endsAt;
    private static final Runnable FIRE = () -> {
        endsAt = 0;
        final MediaController controller = MediaController.getInstance();
        final MessageObject playing = controller.getPlayingMessageObject();
        if (playing != null && !controller.isMessagePaused()) {
            controller.pauseMessage(playing);
        }
    };

    public static void start(int minutes) {
        AndroidUtilities.cancelRunOnUIThread(FIRE);
        endsAt = SystemClock.elapsedRealtime() + minutes * 60_000L;
        AndroidUtilities.runOnUIThread(FIRE, minutes * 60_000L);
    }

    public static void cancel() {
        AndroidUtilities.cancelRunOnUIThread(FIRE);
        endsAt = 0;
    }

    /** Minutes left, rounded up; 0 when the timer is off. */
    public static int minutesLeft() {
        return endsAt == 0 ? 0 : (int) Math.max(1, (endsAt - SystemClock.elapsedRealtime() + 59_999L) / 60_000L);
    }
}
