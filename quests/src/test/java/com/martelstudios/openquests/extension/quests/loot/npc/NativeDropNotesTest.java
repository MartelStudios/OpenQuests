package com.martelstudios.openquests.extension.quests.loot.npc;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

// Entities need a running world, so only the matching of a corpse and an item is checked
class NativeDropNotesTest {

    private static NativeDropNotes.Note corpseAt(Vector3d position) {
        return new NativeDropNotes.Note(null, null, position);
    }

    @Test
    void findsTheCorpseOneBlockBelowTheItem() {
        NativeDropNotes notes = new NativeDropNotes();
        NativeDropNotes.Note near = corpseAt(new Vector3d(10.3, 64.1, -5.7));
        notes.add(7, corpseAt(new Vector3d(11.3, 64.1, -5.7)));
        notes.add(7, near);

        assertSame(near, notes.find(7, new Vector3d(10.3, 64.1, -5.7).add(0, 1, 0)));
    }

    @Test
    void ignoresAnItemFromElsewhere() {
        NativeDropNotes notes = new NativeDropNotes();
        notes.add(7, corpseAt(new Vector3d(10.3, 64.1, -5.7)));

        assertNull(notes.find(7, new Vector3d(10.3, 65.2, -5.7)));
    }

    @Test
    void forgetsTheCorpsesOfAnEarlierTick() {
        NativeDropNotes notes = new NativeDropNotes();
        notes.add(7, corpseAt(new Vector3d(0, 64, 0)));

        assertNull(notes.find(8, new Vector3d(0, 65, 0)));
    }

    @Test
    void followsACorpseMovedAfterTheNote() {
        NativeDropNotes notes = new NativeDropNotes();
        Vector3d position = new Vector3d(0, 64, 0);
        NativeDropNotes.Note note = corpseAt(position);
        notes.add(7, note);
        position.set(3, 64, 0);

        assertSame(note, notes.find(7, new Vector3d(3, 65, 0)));
    }
}
