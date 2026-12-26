package com.martelstudios.opennotifications.titles;

import com.hypixel.hytale.common.plugin.PluginManifest;
import com.hypixel.hytale.server.core.plugin.PluginClassLoader;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Names the mod whose code the current thread is running.
 */
public final class CallingMod implements Supplier<String> {

    private static final StackWalker STACK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /**
     * @return the mod closest to this call, or {@code null} when only the game is running.
     */
    @Nullable
    @Override
    public String get() {
        return STACK.walk(frames -> frames.map(frame -> frame.getDeclaringClass().getClassLoader())
                                          .filter(CallingMod::isOtherMod)
                                          .map(ClassLoader::getName)
                                          .findFirst()
                                          .orElse(null));
    }

    private static boolean isOtherMod(@Nullable ClassLoader loader) {
        return loader instanceof PluginClassLoader mod && !isGame(mod) && mod != CallingMod.class.getClassLoader();
    }

    /** A mod run from its project is on the server class path too: only its group tells it from the game. */
    private static boolean isGame(@Nonnull PluginClassLoader loader) {
        String name = loader.getName();
        return loader.isInServerClassPath() && (!name.contains("(") || name.contains("(" + PluginManifest.CORE_GROUP + ":"));
    }
}
