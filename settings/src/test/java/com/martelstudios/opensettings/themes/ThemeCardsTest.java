package com.martelstudios.opensettings.themes;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsChangedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeCardsTest {

    private static final Setting<String> JOURNAL = Setting.server("quests", "theme.journal", Codec.STRING, "Classic");
    private static final Setting<String> HUD = Setting.server("quests", "theme.hud", Codec.STRING, "Classic");
    private static final Setting<String> DISPLAY = Setting.server("dialogues", "display.default", Codec.STRING, "Page");
    private static final Setting<String> PERSONAL = Setting.player("menu", "theme", Codec.STRING, "Classic");

    private final List<SettingsChangedEvent> events = new ArrayList<>();
    private final SettingsRegistry registry = new SettingsRegistry();
    private final OpenSettings settings = new OpenSettings(new SettingValues(new MemoryStorage()), registry, events::add);
    private final List<SettingsTheme> themes = new ArrayList<>();
    private final ThemeCards cards = new ThemeCards(registry, settings, () -> themes);

    @BeforeEach
    void declareMods() {
        Options<String> looks = Options.of(() -> List.of("Classic", "Gold", "Blue"), id -> null);
        registry.group("quests", "quests.name", 0, null).page("themes", "themes", 0, "admin").dropdown(JOURNAL, looks).dropdown(HUD, looks);
        registry.group("dialogues", "dialogues.name", 1, null).page("display", "display", 0, "admin")
                .entries(List::of, Options.of(() -> List.of("Page", "Gold"), id -> null), (key, choice) -> false, key -> false, (key, offset) -> false, DISPLAY);
        registry.group("menu", "menu.name", 2, null).page("themes", "themes", 0, "admin").dropdown(PERSONAL, looks);
        themes.add(theme("Gold", "quests:theme.journal", "quests:theme.hud", "dialogues:display.default"));
        themes.add(theme("Blue", "quests:theme.hud"));
        themes.add(theme("Classic"));
    }

    @Test
    void classicComesFirstWithEverySettingThemesName() {
        assertEquals(List.of("Classic", "Blue", "Gold"), cards.list().stream().map(ThemeCard::theme).toList());
        assertEquals(Map.of(HUD, "Classic", JOURNAL, "Classic", DISPLAY, "Page"), values(card("Classic")));
        assertTrue(card("Classic").checked());
        assertTrue(card("Classic").locked());
    }

    @Test
    void namesTheModUnlessItHasSeveralSettings() {
        assertEquals(List.of("quests.settings.theme.journal", "quests.settings.theme.hud", "dialogues.name"), card("Gold").boxes().stream().map(ThemeCard.Box::labelKey).toList());
        assertEquals("quests.name", card("Blue").boxes().getFirst().labelKey());
    }

    @Test
    void skipsWhatTheServerCannotApply() {
        // A mod not installed, a value its mod does not offer, a setting each player chooses
        themes.add(theme("Lost", "absent:theme", "quests:theme.hud", "menu:theme"));

        assertEquals(List.of("Classic", "Blue", "Gold"), cards.list().stream().map(ThemeCard::theme).toList());
    }

    @Test
    void checkingOneThemeUnchecksTheOthers() {
        cards.apply(card("Gold").boxes(), true);
        assertTrue(card("Gold").checked());
        assertFalse(card("Classic").boxes().stream().anyMatch(ThemeCard.Box::checked));

        cards.apply(card("Blue").boxes(), true);
        assertEquals("Blue", settings.readServer(HUD));
        assertFalse(card("Gold").checked());
        assertEquals("Gold", settings.readServer(JOURNAL));
    }

    @Test
    void followsAValueWrittenElsewhere() {
        settings.write(null, HUD, "Blue");

        assertTrue(card("Blue").checked());
    }

    @Test
    void uncheckingGoesBackToTheDefault() {
        cards.apply(card("Gold").boxes(), true);
        cards.apply(card("Gold").boxes(), false);

        assertEquals("Page", settings.readServer(DISPLAY));
        assertFalse(settings.isSet(null, DISPLAY));
        assertTrue(card("Classic").checked());
    }

    @Test
    void uncheckingLeavesAThemeChosenSince() {
        List<ThemeCard.Box> drawn = card("Gold").boxes();
        settings.write(null, HUD, "Blue");
        cards.apply(drawn, false);

        assertEquals("Blue", settings.readServer(HUD));
    }

    @Test
    void classicClearsEverySetting() {
        cards.apply(card("Gold").boxes(), true);
        events.clear();
        cards.apply(card("Classic").boxes(), true);

        assertTrue(card("Classic").checked());
        assertFalse(settings.isSet(null, HUD));
        assertEquals(2, events.size());
    }

    private ThemeCard card(String theme) {
        return cards.list().stream().filter(card -> card.theme().equals(theme)).findFirst().orElseThrow();
    }

    private static Map<Setting<String>, String> values(ThemeCard card) {
        Map<Setting<String>, String> values = new LinkedHashMap<>();
        card.boxes().forEach(box -> values.put(box.setting(), box.value()));
        return values;
    }

    private static SettingsTheme theme(String id, String... settings) {
        Map<String, String> applies = new LinkedHashMap<>();
        for (String setting : settings) applies.put(setting, id);
        return new SettingsTheme(id, applies);
    }
}
