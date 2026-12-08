package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestGiver;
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

    /** A quest carrying on the chain of another, followed by that quest's id. */
    public static final String AFTER = "after:";

    /** Something asking for an on-demand assignment: an item used, an answer, a reward. */
    public static final String USE = "use";

    private static final String PUSHED_PREFIX = "event:";

    @Nullable
    private final UUID playerId;

    @Nullable
    private final EntityComponents player;

    @Nullable
    private final World world;

    /** The quest whose chain a hand-out carries on, {@code null} for one opening its own. */
    @Nullable
    private final AbstractQuestProgression<?> parent;

    /** Who hands a quest opening its own line out, {@code null} for nobody in particular. */
    @Nullable
    private final QuestGiver giver;

    /** What happened, kept with each hand-out: {@code connect}, {@code period:<start>}, {@code event:<key>}. */
    @Nonnull
    private final String identity;

    private Occasion(@Nullable UUID playerId, @Nullable EntityComponents player, @Nullable World world, @Nullable AbstractQuestProgression<?> parent, @Nullable QuestGiver giver, @Nonnull String identity) {
        this.playerId = playerId;
        this.player = player;
        this.world = world;
        this.parent = parent;
        this.giver = giver;
        this.identity = identity;
    }

    /** Names what happened, concerning nobody and nowhere until told otherwise. */
    @Nonnull
    public static Occasion of(@Nonnull String identity) {
        return new Occasion(null, null, null, null, null, identity);
    }

    /**
     * Something that player uses on demand, an item or an answer, in the world they stand in.
     *
     * @return {@code null} while the player is between stores and their components cannot be read.
     */
    @Nullable
    public static Occasion usedBy(@Nonnull PlayerRef player) {
        EntityComponents components = EntityComponents.of(player);
        if (components == null) return null;

        Occasion use = of(USE).concerning(player.getUuid(), components);
        Ref<EntityStore> ref = player.getReference();
        return ref == null || !ref.isValid() ? use : use.in(ref.getStore().getExternalData().getWorld());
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
        return new Occasion(playerId, player, world, parent, giver, identity);
    }

    /** Supplies the world for scopes that resolve holders from the occasion's location. */
    @Nonnull
    public Occasion in(@Nonnull World world) {
        return new Occasion(playerId, player, world, parent, giver, identity);
    }

    /**
     * Names who hands the quest out, an NPC answering. A follow-up keeps its chain's giver instead.
     */
    @Nonnull
    public Occasion givenBy(@Nullable QuestGiver giver) {
        return new Occasion(playerId, player, world, parent, giver, identity);
    }

    /**
     * Follows that quest: an assignment continuing a chain carries it on, once per quest followed
     * under {@code PerOccasion: Once}, whatever happened to bring the occasion.
     *
     * @return this occasion, its identity now {@code after:<parent quest id>}.
     */
    @Nonnull
    public Occasion continuing(@Nonnull AbstractQuestProgression<?> parent) {
        return new Occasion(playerId, player, world, parent, giver, AFTER + parent.getId());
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
     * @return the quest this occasion follows, {@code null} for one following none.
     */
    @Nullable
    public AbstractQuestProgression<?> getParent() {
        return parent;
    }

    /**
     * @return who hands a quest opening its own line out, {@code null} for nobody in particular.
     */
    @Nullable
    public QuestGiver getGiver() {
        return giver;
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
