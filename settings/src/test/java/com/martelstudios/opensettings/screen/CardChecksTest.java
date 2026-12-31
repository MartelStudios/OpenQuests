package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.Component.Cards.Card;
import com.martelstudios.opensettings.api.Component.Cards.Check;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsChangedEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider.GROUP_ADVENTURER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardChecksTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Message LABEL = Message.raw("label");
    private static final Setting<String> LOOK = Setting.player("mod", "look", Codec.STRING, "plain").validatedBy(look -> !look.equals("banned"));
    private static final Setting<Boolean> HINTS = Setting.player("mod", "hints", Codec.BOOLEAN, true);
    private static final Check<String> PLAIN = Check.of(LABEL, LOOK, "plain");
    private static final Check<String> GOLD = Check.of(LABEL, LOOK, "gold");
    private static final Check<String> BLUE = Check.of(LABEL, LOOK, "blue");
    private static final Check<Boolean> TOGGLE = Check.toggle(LABEL, HINTS);

    private final MemoryStorage storage = new MemoryStorage();
    private final List<SettingsChangedEvent> events = new ArrayList<>();
    private final SettingsRegistry registry = new SettingsRegistry();
    private final OpenSettings settings = new OpenSettings(new SettingValues(storage), registry, events::add);
    private final CardChecks server = new CardChecks(settings, null);
    private final CardChecks player = new CardChecks(settings, PLAYER);

    @Test
    void checkingOneValueUnchecksTheOthers() {
        assertTrue(server.checked(PLAIN));
        server.apply(List.of(GOLD), true);
        assertFalse(server.checked(PLAIN));
        server.apply(List.of(BLUE), true);

        assertFalse(server.checked(GOLD));
        assertTrue(server.checked(BLUE));
    }

    @Test
    void followsAValueWrittenElsewhere() {
        settings.write(null, LOOK, "blue");

        assertTrue(server.checked(BLUE));
    }

    @Test
    void theDefaultValueCannotBeUnchecked() {
        assertTrue(server.locked(PLAIN));
        assertFalse(server.locked(GOLD));
        server.apply(List.of(GOLD), true);
        assertFalse(server.locked(PLAIN));
    }

    @Test
    void uncheckingOrCheckingTheDefaultClearsTheValue() {
        server.apply(List.of(GOLD), true);
        server.apply(List.of(GOLD), false);
        assertFalse(settings.isSet(null, LOOK));

        server.apply(List.of(GOLD), true);
        server.apply(List.of(PLAIN), true);
        assertFalse(settings.isSet(null, LOOK));
    }

    @Test
    void uncheckingLeavesAValueChosenSince() {
        settings.write(null, LOOK, "blue");
        server.apply(List.of(GOLD), false);

        assertEquals("blue", settings.readServer(LOOK));
    }

    @Test
    void aToggleSwitchesOffEvenWhenOnByDefault() {
        assertFalse(server.locked(TOGGLE));
        server.apply(List.of(TOGGLE), false);

        assertFalse(settings.readServer(HINTS));
    }

    @Test
    void aPlayerFallsBackToTheServerValue() {
        settings.write(null, LOOK, "gold");
        assertTrue(player.locked(GOLD));

        player.apply(List.of(PLAIN), true);
        assertEquals("plain", settings.read(PLAYER, LOOK));
        assertEquals("gold", settings.readServer(LOOK));

        player.apply(List.of(PLAIN), false);
        assertTrue(player.checked(GOLD));
        assertFalse(settings.isSet(PLAYER, LOOK));
    }

    @Test
    void allAppliesInOneChange() {
        List<Check<?>> all = List.of(GOLD, Check.of(LABEL, HINTS, false));
        assertNull(server.apply(all, true));

        assertTrue(server.checked(all));
        assertEquals(1, events.size());
    }

    @Test
    void aRefusedValueStoresNothing() {
        List<Check<?>> all = List.of(Check.of(LABEL, HINTS, false), Check.of(LABEL, LOOK, "banned"));
        assertEquals("opensettings.screen.refused", server.apply(all, true));
        assertTrue(settings.readServer(HINTS));

        storage.broken = true;
        assertEquals("opensettings.screen.failed", server.apply(List.of(GOLD), true));
    }

    @Test
    void resetClearsWhatTheCardsEdit() {
        var page = registry.group("mod", "mod", 0, null).page("looks", "looks", 0, GROUP_ADVENTURER)
                           .cards(viewer -> List.of(new Card(LABEL, null, List.of(PLAIN, TOGGLE), false), new Card(LABEL, null, List.of(GOLD), false)));

        assertFalse(SettingsScreenEvents.drafted(page));
        assertEquals(2, SettingsScreenEvents.settingsOf(page, PLAYER).size());
        assertFalse(SettingsScreenEvents.resettable(page, PLAYER, settings));
        player.apply(List.of(GOLD), true);
        assertTrue(SettingsScreenEvents.resettable(page, PLAYER, settings));
    }
}
