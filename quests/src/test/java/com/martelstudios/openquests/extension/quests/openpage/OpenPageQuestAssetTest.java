package com.martelstudios.openquests.extension.quests.openpage;

import com.martelstudios.opennavigation.routers.RouterId;
import com.martelstudios.opennavigation.routes.Route;
import com.martelstudios.opennavigation.routes.StackRoute;
import com.martelstudios.openquests.core.persistence.CodecJson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenPageQuestAssetTest {

    private static final RouterId JOURNAL = new RouterId("openquests", "journal");

    @Test
    void aRouterPatternTakesEveryPlaceOfThatInterface() {
        OpenQuestsOpenPageAsset asset = decode("\"RouterPattern\": \"openquests:journal\"");

        assertTrue(asset.matches(JOURNAL, new StackRoute("openquests", "journal/chapters")));
        assertTrue(asset.matches(JOURNAL, new StackRoute("openquests", "quest:some-id")));
        assertFalse(asset.matches(new RouterId("opensettings", "settings"), new StackRoute("opensettings", "page:a:b")));
    }

    @Test
    void aRoutePatternReadsThePlaceAloneAndWhole() {
        OpenQuestsOpenPageAsset asset = decode("\"RoutePattern\": \"openquests:journal/chapters\"");
        Route root = new StackRoute("openquests", "journal/quests");
        Route tip = root.push(new StackRoute("openquests", "journal/chapters"));

        assertTrue(asset.matches(JOURNAL, tip));
        assertFalse(asset.matches(JOURNAL, root));
        assertFalse(decode("\"RoutePattern\": \"journal\"").matches(JOURNAL, tip));
    }

    @Test
    void bothPatternsMustMatch() {
        OpenQuestsOpenPageAsset asset = decode("\"RouterPattern\": \"openquests:journal\", \"RoutePattern\": \".*:journal/chapters\"");

        assertTrue(asset.matches(JOURNAL, new StackRoute("openquests", "journal/chapters")));
        assertFalse(asset.matches(JOURNAL, new StackRoute("openquests", "journal/quests")));
        assertFalse(asset.matches(new RouterId("other", "x"), new StackRoute("openquests", "journal/chapters")));
    }

    @Test
    void anAssetNeedsAPatternThatCompiles() {
        assertNotNull(decode("\"TitleKey\": \"x\"").findError());
        assertNotNull(decode("\"RoutePattern\": \"(\"").findError());
        assertNotNull(decode("\"RouterPattern\": \"(\"").findError());
        assertNull(decode("\"RouterPattern\": \".*\"").findError());
    }

    @Test
    void anInputActionIsNamedForTheTracker() {
        assertEquals("A_B", decode("\"RouterPattern\": \".*\", \"InputAction\": \"A_B\"").getInputAction());
        assertNull(decode("\"RouterPattern\": \".*\"").getInputAction());
    }

    private static OpenQuestsOpenPageAsset decode(String fields) {
        return CodecJson.decode(OpenQuestsOpenPageAsset.CODEC, "{ " + fields + " }", "quest");
    }
}
