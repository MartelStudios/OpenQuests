package com.martelstudios.openmenu;

import com.hypixel.hytale.codec.ExtraInfo;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OpenMenuConfigTest {
    @Test
    void defaultsToPlayerPermissions() {
        var policy = new OpenMenuConfig().policy();
        assertEquals("events menu", policy.resolve("/events menu").orElseThrow());
        assertTrue(policy.resolve("events menu extra").isPresent());
        assertTrue(policy.resolve("events").isPresent());
    }

    @Test
    void serverListReplacesDefaultsAndCannotAllowRecursion() {
        var config = OpenMenuConfig.CODEC.decode(BsonDocument.parse("""
                {"AllowedCommands":["/custom show","omenu","menu","custom;op"]}
                """), ExtraInfo.THREAD_LOCAL.get());
        var policy = config.policy();
        assertTrue(policy.resolve("custom show").isPresent());
        assertTrue(policy.resolve("events menu").isEmpty());
        assertTrue(policy.resolve("omenu").isEmpty());
        assertTrue(policy.resolve("menu").isEmpty());
        assertTrue(policy.resolve("custom;op").isEmpty());
    }

    @Test
    void emptyListDisablesShortcuts() {
        var config = OpenMenuConfig.CODEC.decode(BsonDocument.parse("{\"AllowedCommands\":[]}"),
                ExtraInfo.THREAD_LOCAL.get());
        assertTrue(config.policy().resolve("events menu").isEmpty());
    }
}
