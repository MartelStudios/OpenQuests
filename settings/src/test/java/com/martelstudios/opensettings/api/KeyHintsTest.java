package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeyHintsTest {

    private final SettingsRegistry registry = new SettingsRegistry();
    private final OpenSettings settings = new OpenSettings(new SettingValues(new MemoryStorage()), registry, event -> {});

    @Test
    void showsWhatThePlayerMayUseUntilTurnedOff() throws ReflectiveOperationException {
        PlayerRef player = player(UUID.randomUUID());
        KeyHint menu = new KeyHint("Menu", "menu", viewer -> true);
        settings.control(new KeyHint("Menu", "old", viewer -> false));
        settings.control(new KeyHint("Admin", "admin", viewer -> false));
        settings.control(menu);
        assertEquals(List.of(menu), settings.keyHints(player));

        settings.write(null, OpenSettings.KEY_HINTS, false);
        assertTrue(settings.keyHints(player).isEmpty());

        settings.write(player.getUuid(), OpenSettings.KEY_HINTS, true);
        assertEquals(List.of(menu), settings.keyHints(player));

        KeyHint journal = new KeyHint("Journal", "journal", viewer -> true);
        settings.control(journal);
        settings.write(player.getUuid(), menu.setting(), false);
        assertEquals(List.of(journal), settings.keyHints(player));
    }

    @Test
    void theSwitchComesOnceAndOnlyWithAHint() {
        settings.control("Other_Dash");
        settings.control("Other_Dash");
        assertEquals(1, pages().size());

        settings.control(new KeyHint("Menu", "menu", viewer -> true));
        settings.control(new KeyHint("Journal", "journal", viewer -> true));

        assertEquals(List.of(false, true), pages().stream().map(SettingsPage::editsServerDefault).toList());
        for (SettingsPage page : pages()) {
            assertEquals(1, page.components().stream().filter(Component.Toggle.class::isInstance).count());
            assertEquals(List.of("Menu", "Journal"), page.components().stream()
                                                         .filter(component -> component instanceof Component.Binding binding && binding.hint() != null)
                                                         .map(component -> ((Component.Binding) component).actionId()).toList());
        }
    }

    private List<SettingsPage> pages() {
        return registry.visibleGroups(node -> true).getFirst().pagesFor(node -> true);
    }

    /** Built without its constructor, which asks a running server for its event bus. */
    private static PlayerRef player(UUID id) throws ReflectiveOperationException {
        var player = (PlayerRef) ReflectionFactory.getReflectionFactory().newConstructorForSerialization(PlayerRef.class, Object.class.getDeclaredConstructor()).newInstance();
        var uuid = PlayerRef.class.getDeclaredField("uuid");
        uuid.setAccessible(true);
        uuid.set(player, id);
        return player;
    }
}
