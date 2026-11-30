package com.martelstudios.opendialogues.actions.impl.open;

import com.martelstudios.opendialogues.CodecJson;
import com.martelstudios.opendialogues.actions.impl.command.OpenDialoguesCommandAction;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class OpenDialoguesOpenActionTest {

    @Test
    void opensTheDialogueItNames() {
        OpenDialoguesTarget target = CodecJson.decode(OpenDialoguesOpenAction.CODEC, "{ \"Target\": { \"Dialogue\": \"Welcome\" } }").opens();

        assertNotNull(target);
        assertEquals("Welcome", target.getDialogue());
        assertNull(target.getRouter());
    }

    @Test
    void opensTheRouterItNames() {
        OpenDialoguesTarget target = CodecJson.decode(OpenDialoguesOpenAction.CODEC, "{ \"Target\": { \"Router\": \"Elder\" } }").opens();

        assertNotNull(target);
        assertNull(target.getDialogue());
        assertEquals("Elder", target.getRouter());
    }

    @Test
    void anActionOpeningNothingSaysSo() {
        assertNull(CodecJson.decode(OpenDialoguesCommandAction.CODEC, "{ \"Command\": \"tp top\" }").opens());
    }
}
