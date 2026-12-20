package com.martelstudios.opendialogues.characters.traits;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class CharacterPromptTest {

    @Test
    void theHolderIsNeverAnEntity() {
        // StateSupport.update skips invalid references and drops every valid one that is not a player
        assertFalse(CharacterPrompt.HOLDER.isValid());
    }
}
