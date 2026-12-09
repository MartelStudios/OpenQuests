package com.martelstudios.opensettings.api;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsDraftTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Setting<Integer> TOP = Setting.player("openquests", "hud.top", Codec.INTEGER, 24).validatedBy(value -> value >= 0);
    private static final Setting<Boolean> VISIBLE = Setting.player("openquests", "hud.visible", Codec.BOOLEAN, true);
    private static final Setting<Boolean> DEATHS = Setting.player("opendialogues", "death-messages", Codec.BOOLEAN, true);

    private final MemoryStorage storage = new MemoryStorage();
    private final List<SettingsChangedEvent> events = new ArrayList<>();
    private final OpenSettings settings = new OpenSettings(new SettingValues(storage), new SettingsRegistry(), events::add);

    @Test
    void commitDispatchesOneEventPerNamespace() {
        settings.draft(PLAYER).set(TOP, 60).set(VISIBLE, false).set(DEATHS, false).commit();

        assertEquals(2, events.size());
        SettingsChangedEvent quests = events.stream().filter(event -> event.getNamespace().equals("openquests")).findFirst().orElseThrow();
        assertEquals(Set.of(TOP, VISIBLE), quests.getChanged());
        assertEquals(PLAYER, quests.getPlayer());
        assertEquals(60, settings.read(PLAYER, TOP));
    }

    @Test
    void emptyCommitDispatchesNothing() {
        SettingsDraft draft = settings.draft(PLAYER);

        assertTrue(draft.isEmpty());
        draft.commit();
        assertTrue(events.isEmpty());
    }

    @Test
    void discardWritesNothing() {
        SettingsDraft draft = settings.draft(PLAYER).set(TOP, 60);
        draft.discard();
        draft.commit();

        assertEquals(24, settings.read(PLAYER, TOP));
        assertTrue(events.isEmpty());
    }

    @Test
    void resetInDraftClears() {
        settings.write(PLAYER, TOP, 60);
        settings.draft(PLAYER).reset(TOP).commit();

        assertEquals(24, settings.read(PLAYER, TOP));
    }

    @Test
    void invalidValueAbortsWholeCommit() {
        SettingsDraft draft = settings.draft(PLAYER).set(VISIBLE, false).set(TOP, -1);

        assertThrows(IllegalArgumentException.class, draft::commit);
        assertEquals(true, settings.read(PLAYER, VISIBLE));
        assertTrue(events.isEmpty());
    }

    @Test
    void serverDraftWritesServerLayer() {
        settings.draft(null).set(TOP, 40).commit();

        assertEquals(40, settings.read(PLAYER, TOP));
        assertEquals(null, events.getFirst().getPlayer());
    }

    @Test
    void settingBackToTheShownValueLeavesNothingToSave() {
        SettingsDraft draft = settings.draft(PLAYER).set(TOP, 60).set(TOP, 24);

        assertTrue(draft.isEmpty());
    }
}
