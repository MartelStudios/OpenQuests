package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

/** One navigation bar attached to a single player page on its world thread. */
public interface PageBar extends AutoCloseable {
    /** Host theme slot for the navigation bar. */
    String SLOT = "#OpenMenuBar";

    /** Value of Action for bar clicks. Target carries the opaque token for this draw. */
    String ACTION = "OpenMenuBar";

    /** REDRAW asks the host to replace only the bar's contents. */
    enum Result { IGNORED, REDRAW, HANDLED }

    /** Appends the bar to the empty slot and replaces its accepted click tokens. */
    void render(@Nonnull String slot, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events);

    /** Checks the token and calls mayLeave before any action that replaces the host. */
    @Nonnull
    Result handle(@Nullable String token, @Nonnull BooleanSupplier mayLeave);

    /** Invalidates this session and its tokens. */
    @Override
    void close();
}
