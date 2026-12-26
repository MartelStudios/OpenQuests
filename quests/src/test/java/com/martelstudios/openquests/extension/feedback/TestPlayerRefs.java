package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import sun.reflect.ReflectionFactory;

import java.lang.reflect.Field;
import java.util.UUID;

/** Players built without their constructor, which asks a running server for its event bus. */
final class TestPlayerRefs {

    private TestPlayerRefs() {}

    static PlayerRef create() {
        try {
            PlayerRef player = (PlayerRef) ReflectionFactory.getReflectionFactory().newConstructorForSerialization(PlayerRef.class, Object.class.getDeclaredConstructor()).newInstance();
            Field uuid = PlayerRef.class.getDeclaredField("uuid");
            uuid.setAccessible(true);
            uuid.set(player, UUID.randomUUID());
            return player;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
