package com.martelstudios.openevents.titles;

import com.hypixel.hytale.server.core.plugin.PluginClassLoader;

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
        return loader instanceof PluginClassLoader mod && !mod.isInServerClassPath() && mod != CallingMod.class.getClassLoader();
    }
}
