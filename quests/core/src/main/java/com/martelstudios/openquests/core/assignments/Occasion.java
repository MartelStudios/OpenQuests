package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Something that may hand a quest out, as a trigger saw it: who it concerns, where, and when. Each
 * part may be missing: a connection happens nowhere in particular, a schedule concerns nobody yet.
 * A player always comes with their components, which is what the factories guarantee.
 */
public final class Occasion {

    private static final String PERIOD_PREFIX = "period:";
    private static final String PUSHED_PREFIX = "event:";
    private static final String ONCE = "once";

    @Nullable
    private final UUID playerId;

    @Nullable
    private final EntityComponents player;

    @Nullable
    private final World world;

    /**
     * What happened, kept with each hand-out: {@code period:<start>} or {@code event:<key>}, spelled
     * as saves already hold it; {@code null} for an occasion with no identity of its own.
     */
    @Nullable
    private final String identity;

    private Occasion(@Nullable UUID playerId, @Nullable EntityComponents player, @Nullable World world, @Nullable String identity) {
        this.playerId = playerId;
        this.player = player;
        this.world = world;
        this.identity = identity;
    }

    /**
     * @param player the connecting player's holder: they are not online yet
     */
    @Nonnull
    public static Occasion connection(@Nonnull UUID playerId, @Nonnull EntityComponents player) {
        return new Occasion(playerId, player, null, null);
    }

    /**
     * @param player the entering player's holder: they are not in the world's store yet
     */
    @Nonnull
    public static Occasion entry(@Nonnull UUID playerId, @Nonnull EntityComponents player, @Nonnull World world) {
        return new Occasion(playerId, player, world, null);
    }

    /**
     * A period as it runs, concerning nobody in particular.
     *
     * @param start the start of the period, as an ISO instant
     */
    @Nonnull
    public static Occasion period(@Nonnull String start) {
        return new Occasion(null, null, null, PERIOD_PREFIX + start);
    }

    /**
     * @return the same occasion, belonging to the period starting then: a player connecting while
     * it runs.
     */
    @Nonnull
    public Occasion during(@Nonnull String start) {
        return new Occasion(playerId, player, world, PERIOD_PREFIX + start);
    }

    /** Gives a plugin event a stable identity across repeated delivery. */
    @Nonnull
    public static Occasion pushed(@Nonnull String key) {
        return new Occasion(null, null, null, PUSHED_PREFIX + key);
    }

    /**
     * Reads back what a plugin pushed from a saved occasion, such as a quest origin's, so the
     * plugin never depends on how the core spells it.
     *
     * @return the key given to {@link #pushed(String)}, empty for any other occasion.
     */
    @Nonnull
    public static Optional<String> pushedKey(@Nullable String occasionKey) {
        return occasionKey != null && occasionKey.startsWith(PUSHED_PREFIX)
            ? Optional.of(occasionKey.substring(PUSHED_PREFIX.length()))
            : Optional.empty();
    }

    /** Carries the player's components so a scope can reach that holder directly. */
    @Nonnull
    public Occasion concerning(@Nonnull UUID playerId, @Nonnull EntityComponents player) {
        return new Occasion(playerId, player, world, identity);
    }

    /** Supplies the world for scopes that resolve holders from the occasion's location. */
    @Nonnull
    public Occasion in(@Nonnull World world) {
        return new Occasion(playerId, player, world, identity);
    }

    /**
     * @return the player the occasion concerns, {@code null} for one concerning nobody yet.
     */
    @Nullable
    public UUID getPlayerId() {
        return playerId;
    }

    /**
     * @return that player's components, to be read and written on the thread the occasion came
     * on; {@code null} exactly when there is no player.
     */
    @Nullable
    public EntityComponents getPlayer() {
        return player;
    }

    /**
     * @return the world the occasion happens in, {@code null} for one happening nowhere in particular.
     */
    @Nullable
    public World getWorld() {
        return world;
    }

    /**
     * @return the start of the period the occasion belongs to, {@code null} for one that is not
     * part of a schedule.
     * @deprecated a period is one kind of identity; read {@link #keyFor(boolean)}. Removed in v6.
     */
    @Deprecated(forRemoval = true)
    @Nullable
    public String getPeriod() {
        return identity != null && identity.startsWith(PERIOD_PREFIX) ? identity.substring(PERIOD_PREFIX.length()) : null;
    }

    /**
     * @deprecated {@link #isTracked()} says the same; the name no longer fits pushed events. Removed in v6.
     */
    @Deprecated(forRemoval = true)
    public boolean isTimed() {
        return isTracked();
    }

    /** Lets each holder settle an occasion with an identity once: a scheduled period, a pushed event. */
    public boolean isTracked() {
        return identity != null;
    }

    /**
     * Tells this occasion's hand-outs apart for one holder. The occasion's identity wins; without
     * one, only a holder that moves, a player, tells the world entered apart: a world or a group is
     * the place already.
     *
     * @return the identity, {@code world:<uuid>} for a moving holder entering a world, or {@code once}.
     */
    @Nonnull
    public String keyFor(boolean holderMoves) {
        if (identity != null) return identity;
        return holderMoves && world != null ? "world:" + world.getWorldConfig().getUuid() : ONCE;
    }

    /**
     * @deprecated read {@link #keyFor(boolean)} with {@code false}. Removed in v6.
     */
    @Deprecated(forRemoval = true)
    @Nonnull
    public String timeKey() {
        return keyFor(false);
    }

    /**
     * @deprecated read {@link #keyFor(boolean)} with {@code true}. Removed in v6.
     */
    @Deprecated(forRemoval = true)
    @Nonnull
    public String placeKey() {
        return keyFor(true);
    }
}
