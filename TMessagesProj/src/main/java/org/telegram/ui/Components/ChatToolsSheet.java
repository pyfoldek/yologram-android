package org.telegram.ui.Components;

import android.content.Context;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.MaterialYou;

/** Yologram's tools for the open chat, gathered from the chat menu into one place. */
public class ChatToolsSheet extends YologramSheet {

    public interface Actions {
        void statistics();
        void highlights();
        void firstMessage();
        void silentRead();
        void snippets();
        void export();
    }

    public ChatToolsSheet(Context context, String chat, boolean silent, Actions a) {
        super(context, MaterialYou.s("Chat tools", "Инструменты чата"), chat);
        grid(
            tile(R.drawable.msg_reactions, 0xFFF45255, MaterialYou.s("Highlights", "Главное"), MaterialYou.s("Messages people reacted to", "Что обсуждали и чем делились"), false, a::highlights),
            tile(R.drawable.msg_stats, 0xFF1CA5ED, MaterialYou.s("Statistics", "Статистика"), MaterialYou.s("Who writes and when", "Кто пишет и когда"), false, a::statistics),
            tile(R.drawable.msg_go_up, 0xFF55CA47, MaterialYou.s("First message", "К началу"), MaterialYou.s("Where the chat began", "Самое первое сообщение"), false, a::firstMessage),
            tile(R.drawable.msg_seen, 0xFFB659FF, MaterialYou.s("Silent read", "Тихое чтение"), silent ? MaterialYou.s("On: they don't see you read", "Включено: прочтение скрыто") : MaterialYou.s("Off", "Выключено"), silent, a::silentRead),
            tile(R.drawable.msg_message, 0xFFF38B31, MaterialYou.s("Snippets", "Шаблоны"), MaterialYou.s("Ready-made replies", "Готовые ответы"), false, a::snippets),
            tile(R.drawable.msg_download, 0xFF16B5B0, MaterialYou.s("Export", "Экспорт"), MaterialYou.s("Save as text", "Сохранить текстом"), false, a::export)
        );
    }
}
