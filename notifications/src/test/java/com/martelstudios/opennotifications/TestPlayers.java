package com.martelstudios.opennotifications;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import sun.reflect.ReflectionFactory;

import javax.annotation.Nonnull;
import java.lang.reflect.Field;
import java.util.UUID;

/**
 * Players built without their constructor, which asks a running server for its event bus.
 */
public final class TestPlayers {

    private TestPlayers() {}

    /**
     * @return a player speaking English, out of any world.
     */
    @Nonnull
    public static PlayerRef player(@Nonnull UUID id) {
        return fill(PlayerRef.class, id);
    }

    /**
     * @return the same of a class of the test's own.
     */
    @Nonnull
    public static <T extends PlayerRef> T fill(@Nonnull Class<T> type, @Nonnull UUID id) {
        try {
            T player = type.cast(ReflectionFactory.getReflectionFactory().newConstructorForSerialization(type, Object.class.getDeclaredConstructor()).newInstance());
            set(player, "uuid", id);
            set(player, "username", "Tester");
            set(player, "language", "en-US");
            return player;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void set(@Nonnull PlayerRef player, @Nonnull String name, @Nonnull Object value) throws ReflectiveOperationException {
        Field field = PlayerRef.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(player, value);
    }
}
