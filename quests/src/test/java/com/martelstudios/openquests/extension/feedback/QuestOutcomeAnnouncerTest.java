package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.extension.themes.HudDisplay;
import com.martelstudios.openquests.extension.themes.Theme;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class QuestOutcomeAnnouncerTest {

    private final QuestBannerStage stage = new QuestBannerStage(new HudBannerScreen(), (task, delay) -> () -> {});

    private final HudDisplay display = new HudDisplay() {
        @Override public String getId() { return "Test"; }
        @Override public int getContract() { return 1; }
        @Override public Map<String, String> getDocuments() { return Map.of(); }
        @Override public boolean isDue(Player player) { return false; }
        @Override public boolean draw(Player player, PlayerRef playerRef, Supplier<List<AbstractQuestProgression<?>>> quests, Theme theme) { return true; }
    };

    @Test
    void noLookGivesTheNativeTitle() {
        assertInstanceOf(TitleAnnouncer.class, display.announcer(null, stage));
    }

    @Test
    void aLookGivesTheBanner() {
        assertInstanceOf(BannerAnnouncer.class, display.announcer(new QuestBannerLook("in.ui", "out.ui", 4, 300, 3000, 600), stage));
    }

    @Test
    void eachSaysHowLongItHoldsTheScreen() {
        assertEquals(5000, new TitleAnnouncer().durationMillis());
        assertEquals(3950, new BannerAnnouncer(stage, new QuestBannerLook("in.ui", "out.ui", 4, 350, 3000, 600)).durationMillis());
    }
}
