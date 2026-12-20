package com.martelstudios.opendialogues.actions.impl.effect;

import com.martelstudios.opendialogues.CodecJson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class OpenDialoguesApplyEffectActionTest {

    @Test
    void readsTheEffect() {
        OpenDialoguesApplyEffectAction action = CodecJson.decode(OpenDialoguesApplyEffectAction.CODEC, "{ \"Effect\": \"Food_Stamina_Boost_Medium\" }");

        assertNotNull(action);
        assertEquals("Food_Stamina_Boost_Medium", action.getEffect());
    }

    @Test
    void refusesAMissingEffect() {
        assertNull(CodecJson.decode(OpenDialoguesApplyEffectAction.CODEC, "{ }"));
    }
}
