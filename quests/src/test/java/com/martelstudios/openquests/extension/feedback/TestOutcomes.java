package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import java.util.List;
import java.util.UUID;

/** Outcomes writing what becomes of them in a log. */
final class TestOutcomes {

    private TestOutcomes() {}

    static QuestOutcome outcome(PlayerRef player, UUID questId, String name, long durationMillis, List<String> log) {
        QuestOutcomeAnnouncer announcer = new QuestOutcomeAnnouncer() {
            @Override
            public void announce(PlayerRef shownTo, QuestBanner banner) {
                log.add("show " + name);
            }

            @Override
            public long durationMillis() {
                return durationMillis;
            }

            @Override
            public void withdraw(PlayerRef shownTo) {
                log.add("hide " + name);
            }
        };
        QuestBanner banner = new QuestBanner(QuestBannerKind.SUCCESSFUL, Message.raw("Quest completed"), Message.raw(name), null);
        return new QuestOutcome(player, questId, announcer, banner, () -> log.add("sound " + name));
    }
}
