package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Something that may hand a quest out, as a source saw it: what happened, who it concerns and
 * where. Only the identity is always there: a schedule concerns nobody yet, a connection happens
 * nowhere in particular. A player always comes with their components.
 */
public final class Occasion {

    /** A player connecting, the same occasion for every holder. */
    public static final String CONNECT = "connect";

    /** A player entering a world, told apart by world for a holder that moves. */
    public static final String ENTER = "enter";

    private static final String PUSHED_PREFIX = "event:";

    @Nullable
    private final UUID playerId;

    @Nullable
    private final EntityComponents player;

    @Nullable
    private final World world;

    /** What happened, kept with each hand-out: {@code connect}, {@code period:<start>}, {@code event:<key>}. */
    @Nonnull
    private final String identity;

    private Occasion(@Nullable UUID playerId, @Nullable EntityComponents player, @Nullable World world, @Nonnull String identity) {
        this.playerId = playerId;
        this.player = player;
        this.world = world;
        this.identity = identity;
    }

    /** Names what happened, concerning nobody and nowhere until told otherwise. */
    @Nonnull
    public static Occasion of(@Nonnull String identity) {
        return new Occasion(null, null, null, identity);
    }

    /** Gives a plugin event a stable identity across repeated delivery. */
    @Nonnull
    public static Occasion pushed(@Nonnull String key) {
        return of(PUSHED_PREFIX + key);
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
     * @return what happened, as saves hold it for a holder that does not move.
     */
    @Nonnull
    public String getIdentity() {
        return identity;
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
     * Tells this occasion's hand-outs apart for one holder. Only a holder that moves, a player,
     * tells the world entered apart: a world or a group is the place already.
     *
     * @return the identity, {@code enter@world:<uuid>} for a moving holder entering a world.
     */
    @Nonnull
    public String keyFor(boolean holderMoves) {
        return key(identity, world == null ? null : world.getWorldConfig().getUuid(), holderMoves);
    }

    /** Spells {@link #keyFor(boolean)} from plain values, which tests can give without a running world. */
    @Nonnull
    static String key(@Nonnull String identity, @Nullable UUID worldId, boolean holderMoves) {
        return holderMoves && worldId != null && ENTER.equals(identity) ? identity + "@world:" + worldId : identity;
    }
}
