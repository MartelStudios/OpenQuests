package com.martelstudios.opensettings.themes;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.Component.Cards.Card;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThemeCardsTest {

    private static final Setting<String> JOURNAL = Setting.server("quests", "theme.journal", Codec.STRING, "Classic");
    private static final Setting<String> HUD = Setting.server("quests", "theme.hud", Codec.STRING, "Classic");
    private static final Setting<String> DISPLAY = Setting.server("dialogues", "display.default", Codec.STRING, "Page");
    private static final Setting<String> PERSONAL = Setting.player("menu", "theme", Codec.STRING, "Classic");
    private static final Map<String, String> DOCUMENTS = Map.of(SettingsDocuments.TITLE, "Pack/Title.ui");

    private final SettingsRegistry registry = new SettingsRegistry();
    private final List<SettingsTheme> themes = new ArrayList<>();
    private final ThemeCards cards = new ThemeCards(registry, () -> themes);

    @BeforeEach
    void declareMods() {
        Options<String> looks = Options.of(() -> List.of("Classic", "Gold", "Blue"), id -> null);
        registry.group("quests", "quests.name", 0, null).page("themes", "themes", 0, "admin").dropdown(JOURNAL, looks).dropdown(HUD, looks);
        registry.group("dialogues", "dialogues.name", 1, null).page("display", "display", 0, "admin")
                .entries(List::of, Options.of(() -> List.of("Page", "Gold"), id -> null), (key, choice) -> false, key -> false, (key, offset) -> false, DISPLAY);
        registry.group("menu", "menu.name", 2, null).page("themes", "themes", 0, "admin").dropdown(PERSONAL, looks);
        themes.add(theme("Gold", DOCUMENTS, "quests:theme.journal", "quests:theme.hud", "dialogues:display.default"));
        themes.add(theme("Blue", Map.of(), "quests:theme.hud"));
        themes.add(theme("Classic", Map.of()));
    }

    @Test
    void classicComesFirstWithTheDefaultOfEverySettingDressed() {
        assertEquals(List.of("Classic", "Blue", "Gold"), names());
        assertEquals(Map.of(HUD, "Classic", JOURNAL, "Classic", DISPLAY, "Page", SettingsThemes.THEME, "Classic"), values(card("Classic")));
    }

    @Test
    void namesTheModUnlessItHasSeveralSettings() {
        assertEquals(List.of("quests.settings.theme.journal", "quests.settings.theme.hud", "dialogues.name", "opensettings.settings.screen"), labels(card("Gold")));
        assertEquals(List.of("quests.name"), labels(card("Blue")));
    }

    @Test
    void aThemeWithDocumentsAloneDressesTheSettingsScreen() {
        themes.add(theme("Old", DOCUMENTS));

        assertEquals(Map.of(SettingsThemes.THEME, "Old"), values(card("Old")));
    }

    @Test
    void skipsWhatTheServerCannotApply() {
        // A mod not installed, a value its mod does not offer, a setting each player chooses
        themes.add(theme("Lost", Map.of(), "absent:theme", "quests:theme.hud", "menu:theme"));

        assertEquals(List.of("Classic", "Blue", "Gold"), names());
    }

    private List<String> names() {
        return cards.list().stream().map(card -> card.name().getRawText()).toList();
    }

    private Card card(String theme) {
        return cards.list().stream().filter(card -> theme.equals(card.name().getRawText())).findFirst().orElseThrow();
    }

    private static List<String> labels(Card card) {
        return card.checks().stream().map(check -> check.label().getMessageId()).toList();
    }

    private static Map<Setting<?>, Object> values(Card card) {
        Map<Setting<?>, Object> values = new LinkedHashMap<>();
        card.checks().forEach(check -> values.put(check.setting(), check.value()));
        return values;
    }

    private static SettingsTheme theme(String id, Map<String, String> documents, String... settings) {
        Map<String, String> applies = new LinkedHashMap<>();
        for (String setting : settings) applies.put(setting, id);
        return new SettingsTheme(id, documents, applies);
    }
}
