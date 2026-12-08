package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.models.QuestScope;
import com.martelstudios.openquests.core.scopes.ScopeServices;
import com.martelstudios.openquests.core.scopes.team.TeamQuestScope;
import com.martelstudios.openquests.core.scopes.team.TeamQuestService;
import com.martelstudios.openquests.core.scopes.universe.UniverseQuestScope;
import com.martelstudios.openquests.core.scopes.universe.UniverseQuestService;
import com.martelstudios.openquests.core.scopes.world.WorldGroupIndex;
import com.martelstudios.openquests.core.scopes.world.WorldQuestScope;
import com.martelstudios.openquests.core.scopes.world.WorldQuestService;
import com.martelstudios.openquests.core.scopes.world.WorldsQuestScope;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.PlayerComponentTypes;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Builds each kind of holder and names it: a player, whose records travel with their own, or a
 * world, a group of worlds or the server, whose records live in the shared store and whose quests
 * are shared through the scope of that kind. A holder's key is the same as its index's.
 */
public final class AssignmentHolders {

    @Nonnull
    private final SharedAssignmentRecords records;

    @Nonnull
    private final QuestProgressionService progression;

    @Nonnull
    private final ScopeServices scopes;

    @Nonnull
    private final PlayerComponentTypes components;

    public AssignmentHolders(@Nonnull SharedAssignmentRecords records, @Nonnull QuestProgressionService progression, @Nonnull ScopeServices scopes, @Nonnull PlayerComponentTypes components) {
        this.records = records;
        this.progression = progression;
        this.scopes = scopes;
        this.components = components;
    }

    /**
     * @return {@code player:<uuid>}.
     */
    @Nonnull
    public static String playerKey(@Nonnull UUID playerId) {
        return PlayerAssignmentHolder.keyOf(playerId);
    }

    /**
     * @return {@code world:<uuid>}.
     */
    @Nonnull
    public static String worldKey(@Nonnull World world) {
        return WorldQuestService.indexKey(world);
    }

    /**
     * @return {@code worlds:<group>}.
     */
    @Nonnull
    public static String groupKey(@Nonnull String group) {
        return WorldGroupIndex.keyOf(group);
    }

    /**
     * @return {@code universe}.
     */
    @Nonnull
    public static String universeKey() {
        return UniverseQuestService.UNIVERSE_INDEX_KEY;
    }

    /**
     * @return {@code team:<uuid>}.
     */
    @Nonnull
    public static String teamKey(@Nonnull UUID teamId) {
        return TeamQuestService.key(teamId);
    }

    /**
     * @param player the player's components, written on the thread the occasion came on
     */
    @Nonnull
    public AssignmentHolder player(@Nonnull UUID playerId, @Nonnull EntityComponents player) {
        return new PlayerAssignmentHolder(progression, playerId, player.ensureAndGetComponent(components.questStore()));
    }

    /**
     * @param joining the player entering that world, handed what is created on their way in
     */
    @Nonnull
    public AssignmentHolder world(@Nonnull World world, @Nullable UUID joining) {
        return new SharedAssignmentHolder(progression, scopes, records, worldKey(world), new WorldQuestScope(List.of(world.getWorldConfig().getUuid())), joining);
    }

    /**
     * @param joining the player entering a world of the group, handed what is created on their way in
     */
    @Nonnull
    public AssignmentHolder group(@Nonnull String group, @Nullable UUID joining) {
        return new SharedAssignmentHolder(progression, scopes, records, groupKey(group), new WorldsQuestScope(group), joining);
    }

    /**
     * @param joining the player still connecting, handed what is created on their way in
     */
    @Nonnull
    public AssignmentHolder universe(@Nullable UUID joining) {
        return new SharedAssignmentHolder(progression, scopes, records, universeKey(), UniverseQuestScope.INSTANCE, joining);
    }

    /**
     * Keyed as the holder of that kind is, so a chain's follow-ups count with what its world,
     * group, server or team was handed.
     *
     * @param scope the reachable scope of the chain the follow-up continues
     * @return the holder sharing through it, {@code null} for a kind of scope no holder stands for.
     */
    @Nullable
    public AssignmentHolder chain(@Nonnull QuestScope scope) {
        String key = switch (scope) {
            case WorldsQuestScope group -> groupKey(group.getGroup());
            // The first world open, the same one as long as it is
            case WorldQuestScope world -> scopes.worlds().openWorlds(world.getWorlds()).stream()
                                                .min(Comparator.comparing(open -> open.getWorldConfig().getUuid()))
                                                .map(AssignmentHolders::worldKey).orElse(null);
            case UniverseQuestScope universe -> universeKey();
            case TeamQuestScope team -> teamKey(team.getTeamId());
            default -> null;
        };
        return key == null ? null : new SharedAssignmentHolder(progression, scopes, records, key, scope, null);
    }

    /**
     * @param joining the member still connecting, handed what is created on their way in
     */
    @Nonnull
    public AssignmentHolder team(@Nonnull UUID teamId, @Nullable UUID joining) {
        return new SharedAssignmentHolder(progression, scopes, records, teamKey(teamId), new TeamQuestScope(teamId), joining);
    }
}
