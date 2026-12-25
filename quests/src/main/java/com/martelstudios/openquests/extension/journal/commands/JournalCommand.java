package com.martelstudios.openquests.extension.journal.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.services.NavigationService;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.extension.journal.navigation.JournalRoutes;
import com.martelstudios.openquests.extension.journal.navigation.routes.QuestRoute;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Opens the quest journal. Extends {@link AbstractPlayerCommand} because opening a page touches
 * the entity store, which only answers on its world thread.
 * <p>
 * Resumes the journal's own navigation rather than opening a page, so the journal reopens where the
 * player left it. Only the first opening roots it, on the quests tab.
 */
public class JournalCommand extends AbstractPlayerCommand {

    /** The command's full name, which other mods cannot take over as they can an alias. */
    public static final String NAME = "ojournal";

    private final OptionalArg<UUID> questArg = withOptionalArg("quest", "openquests.commands.journal.quest.desc", ArgTypes.UUID);

    private final OpenQuestsServices services;

    public JournalCommand(@Nonnull OpenQuestsServices services) {
        super(NAME, "openquests.commands.journal.desc");
        this.services = services;
        this.addAliases("journal", "quests");
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        AbstractQuestProgression<?> quest = questArg.provided(context) ? held(playerRef.getUuid(), questArg.get(context)) : null;
        if (quest != null) {
            NavigationService.get().root(playerRef, JournalRoutes.ROUTER, JournalRoutes.journal(JournalRoutes.TAB_QUESTS));
            NavigationService.get().push(playerRef, JournalRoutes.ROUTER, new QuestRoute(quest.getId().toString(), quest.getTitle(), null));
            return;
        }

        open(playerRef);
    }

    /** Resumes the journal after the caller has checked command access. */
    public static void open(@Nonnull PlayerRef playerRef) {
        NavigationService.get().resume(playerRef, JournalRoutes.ROUTER, () -> JournalRoutes.journal(JournalRoutes.TAB_QUESTS));
    }

    /**
     * @return the quest if the player holds it and may see it, as anyone can type any id.
     */
    @Nullable
    private AbstractQuestProgression<?> held(@Nonnull UUID playerId, @Nonnull UUID questId) {
        QuestStoreComponent store = services.getQuestPlayerStateService().getQuestStore(playerId);
        if (store == null || !store.getQuestIds().contains(questId)) return null;

        AbstractQuestProgression<?> quest = services.getQuestProgressionService().getQuest(questId);
        return quest != null && quest.isListed() ? quest : null;
    }
}
