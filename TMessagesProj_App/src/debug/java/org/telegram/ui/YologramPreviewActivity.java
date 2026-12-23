package org.telegram.ui;

import android.app.Activity;
import android.os.Bundle;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.MaterialYou;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatStatsSheet;
import org.telegram.ui.Components.ChatToolsSheet;
import org.telegram.ui.Components.HighlightsSheet;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.QuickTiles;
import org.telegram.ui.Components.RemindSheet;

import java.util.ArrayList;

/** Shows Yologram's own screens with made-up data, without an account. Not exported: only a rooted emulator can start it. */
public class YologramPreviewActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ApplicationLoader.postInitApplication();
        AndroidUtilities.checkDisplaySize(this, getResources().getConfiguration());
        Theme.createDialogsResources(this);
        final FrameLayout content = new FrameLayout(this);
        content.setBackgroundColor(MaterialYou.role(MaterialYou.R_SURFACE));
        setContentView(content);
        final String screen = String.valueOf(getIntent().getStringExtra("screen"));
        switch (screen) {
            case "tools":
                new ChatToolsSheet(this, "Book club", true, new ChatToolsSheet.Actions() {
                    @Override public void statistics() {}
                    @Override public void highlights() {}
                    @Override public void firstMessage() {}
                    @Override public void silentRead() {}
                    @Override public void snippets() {}
                    @Override public void export() {}
                }).show();
                break;
            case "stats": {
                final ChatStatsSheet.Stats s = new ChatStatsSheet.Stats();
                s.total = 12480;
                s.mine = 3911;
                s.media = 902;
                s.activeDays = 214;
                s.streak = 37;
                s.firstDate = 1735689600;
                s.scanned = 2000;
                for (int i = 0; i < 24; i++) s.hours[i] = (int) (400 + 380 * Math.sin((i - 9) / 24f * 2 * Math.PI));
                for (int i = 0; i < 7; i++) s.weekdays[i] = 900 + i * i * 40;
                s.authors.add(new ChatStatsSheet.Author("Anna", 812));
                s.authors.add(new ChatStatsSheet.Author("Someone with a remarkably long display name indeed", 640));
                s.authors.add(new ChatStatsSheet.Author("Max", 95));
                new ChatStatsSheet(this, "Book club", s).show();
                break;
            }
            case "highlights": {
                final ArrayList<HighlightsSheet.Entry> list = new ArrayList<>();
                for (int i = 0; i < 6; i++) {
                    final HighlightsSheet.Entry e = new HighlightsSheet.Entry();
                    e.id = i + 1;
                    e.date = 1766400000 - i * 90000;
                    e.reactions = 24 - 4 * i;
                    e.replies = i % 2 * 5;
                    e.author = i == 3 ? null : "Anna";
                    e.text = i % 2 == 0 ? "Meeting moved to Friday, seven in the evening. Bring the second volume and something for tea, there will be more people than last time, so come a little earlier." : "Photo";
                    list.add(e);
                }
                new HighlightsSheet(this, "Book club", list, id -> {}).show();
                break;
            }
            case "remind":
                new RemindSheet(this, "Meeting moved to Friday, seven in the evening", date -> {}, () -> {}).show();
                break;
            default:
                content.addView(new QuickTiles(this), LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, QuickTiles.HEIGHT_DP, android.view.Gravity.CENTER));
        }
    }
}
