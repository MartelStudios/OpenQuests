package com.martelstudios.openquests.extension.journal;

import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.themes.Theme;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.entity.entities.player.pages.PageManager;
import com.hypixel.hytale.server.core.ui.PatchStyle;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.routers.RouterId;
import com.martelstudios.opennavigation.routes.Route;
import com.martelstudios.opennavigation.routes.TabRoute;
import com.martelstudios.opennavigation.services.NavigationService;
import com.martelstudios.opensettings.api.PageBar;
import com.martelstudios.openquests.core.chapters.OpenQuestsChapterQuest;
import com.martelstudios.openquests.core.chapters.OpenQuestChapter;
import com.martelstudios.openquests.core.chapters.OpenQuestChapterGroup;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.OpenQuestCategory;
import com.martelstudios.openquests.core.models.QuestSecret;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.rewards.QuestReward;
import com.martelstudios.openquests.core.rewards.models.PendingRewards;
import com.martelstudios.openquests.core.rewards.services.QuestRewardService;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.visitors.PlayerSetStateVisitor;
import com.martelstudios.openquests.extension.journal.navigation.JournalRoutes;
import com.martelstudios.openquests.extension.journal.navigation.routes.JournalRoute;
import com.martelstudios.openquests.extension.journal.navigation.routes.LabelledRoute;
import com.martelstudios.openquests.extension.journal.navigation.routes.QuestRoute;
import com.martelstudios.openquests.extension.track.QuestTrackService;
import org.joml.Vector2i;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.text.Normalizer;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * The quest journal: what the player is running, what they finished, and what each one is worth.
 * Every row folds, and what unfolds is left to the quest own {@link QuestPageRenderer} and to each
 * reward own {@link QuestRewardRenderer}.
 */
public class QuestPage extends InteractiveCustomUIPage<QuestPage.QuestPageEventData> {
    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();


    private static final String TABS_CONTAINER = "#Tabs";
    private static final String BREADCRUMB_CONTAINER = "#Breadcrumb";
    private static final String CHAPTERS_CONTAINER = "#ChapterList";
    private static final String FILTER_BUTTON = "#QuestFilter";
    private static final String FILTER_LABEL = "#FilterLabel";
    private static final String FILTER_MENU = "#FilterMenu";
    private static final String FILTER_ENTRIES = "#FilterEntries";
    /** The named label style of the filter menu's entry standing chosen. */
    private static final String FILTER_SELECTED_STYLE = "FilterEntrySelectedStyle";
    private static final String SEARCH_FIELD = "#SearchInput";

    /** The actions that leave the filter menu as it stands: they open it, or only recolour the graph in place. */
    private static final Set<String> KEEPS_FILTER_MENU = Set.of(QuestPageEventData.ACTION_FILTER_MENU, QuestPageEventData.ACTION_HOVER,
                                                                QuestPageEventData.ACTION_UNHOVER);

    private static final String VIEW_LIST_ICON = "ViewListIcon";
    private static final String VIEW_GRAPH_ICON = "ViewGraphIcon";
    private static final String CHAPTER_OPEN_STYLE = "ChapterOpenStyle";
    private static final String CHAPTER_OPEN_LABEL_STYLE = "ChapterOpenLabelStyle";

    /** The named values of the theme's common document the page itself reads, beside its rows and graph. */
    static final Set<String> COMMON_NAMES = commonNames();

    /**
     * How many steps of the trail are named past the root. The root always shows, since going back
     * to the list is the one jump a player always wants; the rest is folded into a single mark,
     * because a trail as wide as the page stops being a way back and becomes something to read.
     */
    private static final int CRUMBS = 3;

    /**
     * An asset naming no reward for an outcome, rather than a null the callers would each guard.
     */
    private static final QuestReward[] NO_REWARDS = new QuestReward[0];

    /**
     * The finest unit a countdown shows is the second.
     */
    private static final long COUNTDOWN_INTERVAL_MS = 1_000;

    /**
     * Whether the graph shows its grid to lay the chapter out, for a player allowed to.
     */
    private boolean editMode;

    /** Whether the filter menu stands open. Any event but a hover, and any navigation, closes it. */
    private boolean filterMenuOpen;

    private final ChapterGraphView graph = new ChapterGraphView();

    private final QuestRowDressing dressing;

    /**
     * The tab the search field last showed, so its text is written back only on switching tab.
     */
    @Nullable
    private Tab searchShown;

    /**
     * What a route reaching the page without a journal shows, kept as long as the page.
     */
    private final ViewState orphanState = new ViewState();

    /**
     * The navigation this page draws, which every click moves.
     */
    @Nonnull
    private RouterId router;

    @Nonnull
    private Route route;

    private boolean returnsToMap;

    /**
     * The figures on screen that keep running, as the last draw left them.
     */
    @Nonnull
    private List<QuestPageContext.LiveValue> countdowns = List.of();

    private long lastCountdownMs;

    private final QuestProgressionService progression;
    private final QuestRewardService rewards;
    private final QuestTrackService tracks;

    /**
     * Kept for the page's whole life: every redraw lands in the root document it opened with.
     */
    private final Theme theme;
    private final JournalBar bar = new JournalBar();

    /**
     * Draws with the Classic documents.
     */
    public QuestPage(@Nonnull QuestProgressionService progression, @Nonnull QuestRewardService rewards, @Nonnull QuestTrackService tracks, @Nonnull PlayerRef playerRef, @Nonnull RouterId router, @Nonnull Route route) {
        this(progression, rewards, tracks, playerRef, router, route, QuestThemes.classicJournalTheme());
    }

    /**
     * Draws with the documents of that theme.
     */
    public QuestPage(@Nonnull QuestProgressionService progression, @Nonnull QuestRewardService rewards, @Nonnull QuestTrackService tracks, @Nonnull PlayerRef playerRef, @Nonnull RouterId router, @Nonnull Route route, @Nonnull Theme theme) {
        super(playerRef, CustomPageLifetime.CanDismiss, QuestPageEventData.CODEC);
        this.progression = progression;
        this.rewards = rewards;
        this.tracks = tracks;
        this.router = router;
        this.route = route;
        filterMenuOpen = false;
        this.theme = theme;
        this.dressing = new QuestRowDressing(theme);
    }

    /**
     * Gives the player back the map once this page closes, as it was opened over it.
     */
    void returnToMap() {
        returnsToMap = true;
    }

    /**
     * Deferred, as only then is it known whether another page took the screen.
     */
    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        bar.close();
        super.onDismiss(ref, store);
        if (!returnsToMap) return;

        returnsToMap = false;
        store.getExternalData().getWorld().execute(() -> {
            Player player = ref.isValid() ? store.getComponent(ref, Player.getComponentType()) : null;
            if (player == null) return;

            PageManager pages = player.getPageManager();
            if (pages.getCustomPage() == null && pages.getActiveServersidePage() == null) pages.setPage(ref, store, Page.Map);
        });
    }

    /**
     * Draws where the player now stands. Redraws in place rather than opening again, so the client
     * keeps its scroll and the page manager is left alone.
     */
    public void navigatedTo(@Nonnull Ref<EntityStore> reference, @Nonnull RouterId router, @Nonnull Route route) {
        this.router = router;
        this.route = route;

        var commandBuilder = new UICommandBuilder();
        var eventBuilder = new UIEventBuilder();

        render(reference, commandBuilder, eventBuilder);
        sendUpdate(commandBuilder, eventBuilder, false);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        commandBuilder.append(theme.document(JournalDocuments.PAGE));
        bar.open(playerRef, theme, CommonAssetRegistry::hasCommonAsset, commandBuilder, eventBuilder);

        commandBuilder.set("#PageTitle.TextSpans", Message.translation("openquests.page.title"));

        render(ref, commandBuilder, eventBuilder);
    }

    /**
     * Moves the running figures on by a second, touching nothing else on the page. One that ran
     * out redraws the whole page instead: what it counted towards has changed what the page says.
     * Called every tick while the page is open, on the player's world thread.
     */
    void tickCountdowns(@Nonnull Ref<EntityStore> ref) {
        if (countdowns.isEmpty()) return;

        long nowMs = System.currentTimeMillis();
        if (nowMs - lastCountdownMs < COUNTDOWN_INTERVAL_MS) return;
        lastCountdownMs = nowMs;

        Instant now = Instant.now();
        var commandBuilder = new UICommandBuilder();

        if (countdowns.stream().anyMatch(value -> value.countdown().isOver(now))) {
            var eventBuilder = new UIEventBuilder();

            render(ref, commandBuilder, eventBuilder);
            sendUpdate(commandBuilder, eventBuilder, false);
            return;
        }

        for (QuestPageContext.LiveValue value : countdowns) {
            commandBuilder.set(value.selector(), value.countdown().format(now));
        }
        sendUpdate(commandBuilder, false);
    }

    /**
     * Rebuilds the list from scratch. Cheaper to reason about than patching rows in place, and the
     * page only redraws on a click, or when a countdown on it runs out.
     */
    private void render(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder) {
        var playerComponents = EntityComponents.of(ref);

        Tab tab = openTab();

        // Standing on a quest is reading that one quest; standing on the journal is reading a list
        boolean alone = route instanceof QuestRoute;
        boolean chapters = !alone && tab == Tab.CHAPTERS;
        boolean graphShown = chapters && state().graphMode;
        List<Entry> entries = alone ? opened(playerComponents, (QuestRoute) route) : graphShown ? List.of() : search(list(playerComponents, tab), tab);

        QuestShape shape = alone ? QuestShape.PAGE : QuestShape.CARD;

        // The frame's button is only reported, never acted on, so it is bound like any other
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CloseButton", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_CLOSE), false);

        renderBreadcrumb(commandBuilder, eventBuilder, playerComponents);
        renderTabs(commandBuilder, eventBuilder, tab, owedCount(playerComponents));
        renderSearch(commandBuilder, eventBuilder, alone ? null : tab);
        renderFilter(commandBuilder, eventBuilder, alone || graphShown || tab == Tab.PENDING ? null : filterOf(tab));
        renderViewTools(commandBuilder, eventBuilder, chapters, graphShown);
        renderChapters(commandBuilder, eventBuilder, playerComponents, chapters);
        commandBuilder.clear(QuestPageContext.ROOT_CONTAINER);

        var context = new QuestPageContext(commandBuilder, eventBuilder, lookup(playerComponents), playerRef.getUuid(), theme);
        for (Entry entry : entries) {
            renderEntry(context, entry, shape);
        }

        countdowns = List.copyOf(context.getCountdowns());

        int count = graphShown ? renderGraph(commandBuilder, eventBuilder, playerComponents) : entries.size();

        commandBuilder.set("#Empty.Visible", count == 0)
                      .set("#Empty.TextSpans", Message.translation("openquests.page.empty"))
                      .set(bar.countsLabel() + ".TextSpans", Message.translation("openquests.page.counts")
                                                       .param("count", count));
    }

    /**
     * The chapters tab's switch between list and graph. The graph shows every quest of the
     * chapter, so the search field is hidden there.
     */
    private void renderViewTools(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, boolean chapters, boolean graphShown) {
        commandBuilder.set("#SearchBox.Visible", !graphShown)
                      .set(QuestPageContext.ROOT_CONTAINER + ".Visible", !graphShown)
                      .set("#GraphScroll.Visible", graphShown)
                      .set("#ViewToggle.Visible", chapters);

        boolean editable = graphShown && canEdit();
        commandBuilder.set("#EditToggle.Visible", editable);
        if (!editable) editMode = false;

        if (!chapters) return;

        commandBuilder.set("#ViewIcon.Background", QuestPageRows.common(theme, graphShown ? VIEW_LIST_ICON : VIEW_GRAPH_ICON))
                      .set("#ViewToggle.TooltipTextSpans", Message.translation(graphShown ? "openquests.page.view.list" : "openquests.page.view.graph"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ViewToggle", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_VIEW), false);

        if (!editable) return;

        commandBuilder.set("#EditToggle.Text", Message.translation(editMode ? "openquests.page.edit.stop" : "openquests.page.edit.start"));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#EditToggle", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_EDIT), false);
    }

    /**
     * @return whether this player may lay chapters out. Asked again on every edit rather than
     * trusted from the button being shown: a click is whatever the client chose to send.
     */
    private boolean canEdit() {
        return playerRef.hasPermission(JournalFeature.EDIT_PERMISSION);
    }

    /**
     * @return how many quests the open chapter's graph holds, drawn or out of its window.
     */
    private int renderGraph(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull EntityComponents playerComponents) {
        OpenQuestChapter chapter = openChapter(playerComponents);
        if (chapter == null) {
            commandBuilder.clear(ChapterGraphView.CONTAINER);
            return 0;
        }

        ChapterGraph chapterGraph = ChapterGraph.of(chapter, disclosures(playerComponents), playerRef.getUuid(), editMode);
        graph.render(commandBuilder, eventBuilder, chapterGraph, editMode, theme);
        return chapterGraph.nodes().size();
    }

    /**
     * Puts the quest picked up in edit mode into the cell clicked, on screen at once, then writes the
     * chapter's file off the world thread: saving reloads the asset, which takes the asset lock.
     */
    private void moveQuest(@Nonnull Ref<EntityStore> ref, @Nullable String target) {
        if (!editMode || !canEdit()) return;

        OpenQuestChapter chapter = openChapter(EntityComponents.of(ref));
        Map<String, Vector2i> positions = graph.move(target);
        if (chapter == null || positions == null) return;

        chapter.place(positions);

        CompletableFuture.runAsync(() -> {
            try {
                ChapterLayoutWriter.save(chapter);
            } catch (Exception e) {
                LOGGER.at(Level.WARNING).withCause(e).log("Could not save the layout of chapter %s", chapter.getId());
                playerRef.sendMessage(Message.translation("openquests.page.edit.unsaved"));
            }
        });
    }

    /**
     * @return the journal this history hangs from, or {@code null} for a route that reached the page
     * without one. Nothing builds such a route today, and a missing journal reads as a fresh one.
     */
    @Nullable
    private JournalRoute journal() {
        return route.getRoot() instanceof JournalRoute journal ? journal : null;
    }

    /**
     * @return what the player chose to see, kept on the journal's route so that reopening the
     * journal finds it again. A route without a journal gets the page's own, as a fresh one would.
     */
    @Nonnull
    private ViewState state() {
        JournalRoute journal = journal();
        if (journal == null) return orphanState;

        ViewState state = journal.getContext(ViewState.class);
        if (state == null) {
            state = new ViewState();
            journal.setContext(state);
        }
        return state;
    }

    @Nonnull
    private Tab openTab() {
        JournalRoute journal = journal();
        return Tab.ofTab(journal == null ? JournalRoutes.TAB_QUESTS : journal.getOpenTabName());
    }

    /**
     * @return the state filter of that tab. Each list keeps its own, since they default differently.
     */
    @Nonnull
    private Filter filterOf(@Nonnull Tab tab) {
        return tab == Tab.CHAPTERS ? state().chaptersFilter : state().questsFilter;
    }

    private void setFilter(@Nullable String value) {
        Tab tab = openTab();
        Filter filter = Filter.parse(value, filterOf(tab));

        if (tab == Tab.CHAPTERS) {
            state().chaptersFilter = filter;
        } else {
            state().questsFilter = filter;
        }
    }

    /**
     * The one quest the player opened, unfolded: they asked for it by name, so folding it shut
     * again would answer with a title they already had.
     */
    @Nonnull
    private List<Entry> opened(@Nonnull EntityComponents playerComponents, @Nonnull QuestRoute route) {
        Entry entry = resolve(playerComponents, route.getTarget(), route.getMark());
        if (entry == null) return List.of();

        state().unfolded.add(entry.id());
        return List.of(entry);
    }

    /**
     * What the journal has to show about one quest, named by its id or by the asset it was built
     * from. Read live wherever it still can be, so a page reopened from the trail says where the
     * quest stands now rather than where it stood when the link was drawn.
     *
     * <p>A quest need not be held: the point of a link is that following it teaches something, and
     * an asset alone already says what a quest asks for and what it pays. One the player may not
     * know of answers nothing, however it was named, and a secret one only what it lets through.
     *
     * @param inherited what the line that led here said became of the quest, used only once nothing
     *                  else can say: a step that ended and kept no record of its own is known to no one else, and
     *                  a chain given up gave up every step under it.
     */
    @Nullable
    private Entry resolve(@Nonnull EntityComponents playerComponents, @Nonnull String target, @Nullable QuestMark inherited) {
        QuestDisclosures disclosures = disclosures(playerComponents);
        QuestDisclosure disclosure = disclosures.of(target);
        if (disclosure == QuestDisclosure.ABSENT) return null;

        AbstractQuestProgression<?> run = disclosures.run(target);
        QuestSecret secret = disclosures.secretOf(target);
        if (secret != null) return Entry.masked(run != null ? run.getAsset() : OpenQuestAsset.getAsset(target), secret);

        AbstractQuestProgression<?> quest = inherited == QuestMark.LOCKED ? null : run;
        if (quest != null) return Entry.held(quest, playerRef.getUuid(), isOwed(playerComponents, quest.getId()));

        // Only an asset id gets this far: a quest id the player never held names nothing at all
        OpenQuestAsset asset = OpenQuestAsset.getAsset(target);
        return asset == null ? null : Entry.preview(asset, inherited);
    }

    /**
     * What the journal is able to answer about a quest a renderer only has the name of. Built per
     * draw, since every answer is about one player and about the moment they are looking.
     */
    @Nonnull
    private QuestLookup lookup(@Nonnull EntityComponents playerComponents) {
        QuestDisclosures disclosures = disclosures(playerComponents);

        return new QuestLookup() {

            @Override
            public boolean canOpen(@Nonnull String target) {
                return resolve(playerComponents, target, null) != null;
            }

            @Override
            public QuestMark markOf(@Nonnull String target) {
                AbstractQuestProgression<?> quest = held(playerComponents, target);

                // Not LOCKED: the journal knowing nothing is not the same as the quest being out
                // of reach, and the line above this one may well know better
                return quest == null ? null : QuestMark.of(quest.getStateFor(playerRef.getUuid()));
            }

            @Override
            public String grantedFrom(@Nonnull String sourceQuestId, @Nonnull String assetId) {
                AbstractQuestProgression<?> quest = QuestPage.this.grantedFrom(playerComponents, sourceQuestId, assetId);

                return quest == null ? null : quest.getId().toString();
            }

            @Nonnull
            @Override
            public QuestDisclosure disclosureOf(@Nonnull String target) {
                return disclosures.of(target);
            }

            @Override
            public QuestSecret secretOf(@Nonnull String target) {
                return disclosures.secretOf(target);
            }
        };
    }

    /**
     * What the open tab lists. The rewards tab reads what the player is still owed rather than the
     * quests they hold: a quest told to keep no trace of itself is gone with its debt still standing.
     */
    @Nonnull
    private List<Entry> list(@Nonnull EntityComponents playerComponents, @Nonnull Tab tab) {
        return switch (tab) {
            case CHAPTERS -> collectChapter(playerComponents);
            case QUESTS -> collect(playerComponents, state().questsFilter);
            case PENDING -> collectOwed(playerComponents);
        };
    }

    /**
     * The open chapter's quests in the order it lists them, each as the player's own run where they
     * hold one and as its asset otherwise. A quest hidden until reached stays hidden here too.
     */
    @Nonnull
    private List<Entry> collectChapter(@Nonnull EntityComponents playerComponents) {
        OpenQuestChapter chapter = openChapter(playerComponents);
        if (chapter == null) return List.of();

        List<Entry> entries = new ArrayList<>();
        for (OpenQuestsChapterQuest chapterQuest : chapter.getQuests()) {
            String assetId = chapterQuest.getQuest();
            Entry entry = resolve(playerComponents, assetId, null);
            if (entry == null) continue;

            if (state().chaptersFilter.accepts(entry.mark())) entries.add(entry);
        }
        return entries;
    }

    /**
     * @return the chapters of that group the player is shown, in reading order. A group none of
     * whose chapters shows is not shown either.
     */
    @Nonnull
    private List<OpenQuestChapter> visibleChapters(@Nonnull EntityComponents playerComponents, @Nonnull OpenQuestChapterGroup group) {
        QuestDisclosures disclosures = disclosures(playerComponents);
        return OpenQuestChapter.getChaptersOf(group.getId())
                               .stream()
                               .filter(chapter -> isShown(chapter, disclosures))
                               .toList();
    }

    /**
     * @return whether that chapter shows: once one of its quests does, be it as a secret.
     */
    private static boolean isShown(@Nonnull OpenQuestChapter chapter, @Nonnull QuestDisclosures disclosures) {
        for (OpenQuestsChapterQuest chapterQuest : chapter.getQuests()) {
            if (disclosures.of(chapterQuest.getQuest()) != QuestDisclosure.ABSENT) return true;
        }
        return false;
    }

    /**
     * @return what this player may read of any quest, as of now.
     */
    @Nonnull
    private QuestDisclosures disclosures(@Nonnull EntityComponents playerComponents) {
        return QuestDisclosures.of(progression, playerComponents.getComponent(QuestStoreComponent.getComponentType()));
    }

    /**
     * @return the chapter the player picked while it still shows, or else the first one shown,
     * whose group is then unfolded so the list shows where the quests on the right come from.
     */
    @Nullable
    private OpenQuestChapter openChapter(@Nonnull EntityComponents playerComponents) {
        OpenQuestChapter chapter = state().openChapter == null ? null : OpenQuestChapter.getChapter(state().openChapter);
        if (chapter != null && isShown(chapter, disclosures(playerComponents))) return chapter;

        for (OpenQuestChapterGroup group : OpenQuestChapterGroup.getSorted()) {
            List<OpenQuestChapter> chapters = visibleChapters(playerComponents, group);
            if (chapters.isEmpty()) continue;

            state().openChapter = chapters.getFirst().getId();
            state().unfoldedGroups.add(group.getId());
            return chapters.getFirst();
        }
        return null;
    }

    /**
     * One row per debt, named after the quest that owes it wherever that quest can still be found.
     * The rewards shown are what is left to hand over rather than what the outcome was worth, so a
     * row that pays out in part is honest about what is still on it.
     */
    @Nonnull
    private List<Entry> collectOwed(@Nonnull EntityComponents playerComponents) {
        UUID viewer = playerRef.getUuid();
        List<Entry> entries = new ArrayList<>();

        for (PendingRewards owed : rewards.getPending(playerComponents).getAll()) {
            entries.add(Entry.owed(owed, progression.getQuest(owed.getQuestId()), viewer));
        }
        return entries;
    }

    /**
     * The player's quest answering to {@code target}, running or finished, steps of a chain
     * included: a quest that ends is set aside rather than deleted, so one pass over what they
     * hold answers for the whole journal.
     *
     * <p>An asset run more than once resolves to the run still going, or failing that to the one
     * that ended last: a name cannot say which run it meant, and that is the one the player means.
     */
    @Nullable
    private AbstractQuestProgression<?> held(@Nonnull EntityComponents playerComponents, @Nonnull String target) {
        return disclosures(playerComponents).run(target);
    }

    /**
     * The quest one completion handed the player from an asset, found by the mark the grant left
     * on it rather than by the asset alone. A player who ran a chain twice holds two quests under
     * the same asset, and {@link #held} would answer with the later one whichever run is asking.
     *
     * @return {@code null} when that completion handed them nothing, as for a quest that never reached
     * the outcome paying for it, or one whose grant is still owed.
     */
    @Nullable
    private AbstractQuestProgression<?> grantedFrom(@Nonnull EntityComponents playerComponents, @Nonnull String sourceQuestId, @Nonnull String assetId) {
        var questStore = playerComponents.getComponent(QuestStoreComponent.getComponentType());
        if (questStore == null) return null;

        for (UUID questId : questStore.getQuestIds()) {
            AbstractQuestProgression<?> quest = progression.getQuest(questId);
            if (quest == null || !assetId.equals(quest.getAssetId())) continue;

            UUID grantedBy = quest.getGrantedBy();
            if (grantedBy != null && sourceQuestId.equals(grantedBy.toString())) return quest;
        }
        return null;
    }

    /**
     * @return whether that completion still has something waiting for this player to collect,
     * which is what puts a claim button on its row.
     */
    private boolean isOwed(@Nonnull EntityComponents playerComponents, @Nonnull UUID questId) {
        return rewards.isOwed(questId, playerComponents);
    }

    /**
     * @return whether anything at all is waiting to be collected, which is what puts the rewards
     * tab in gold. Read off the debts rather than off the quests: one that kept no trace of itself
     * still owes, and that is the case the tab exists for.
     */
    private int owedCount(@Nonnull EntityComponents playerComponents) {
        return rewards.getPending(playerComponents).getAll().size();
    }

    /**
     * The way back, the journal first and the open page last. Only the last {@link #CRUMBS} are
     * named; anything before them becomes a single mark, which says the trail goes on without
     * offering a jump nobody could aim.
     */
    private void renderBreadcrumb(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull EntityComponents playerComponents) {
        commandBuilder.clear(BREADCRUMB_CONTAINER);

        List<Route> trail = trail();
        if (trail.size() < 2) {
            commandBuilder.set(BREADCRUMB_CONTAINER + ".Visible", false);
            return;
        }

        // The root, then the last few, then a mark for whatever the two ends left out
        int from = Math.max(1, trail.size() - CRUMBS);
        int index = 0;

        index = appendStep(commandBuilder, eventBuilder, playerComponents, index, trail.get(0));

        // Its own document, and narrow: the mark stands for names rather than carrying one
        if (from > 1) {
            commandBuilder.append(BREADCRUMB_CONTAINER, theme.document(JournalDocuments.CRUMB_MORE));
            index++;
        }

        for (Route step : trail.subList(from, trail.size())) {
            index = appendStep(commandBuilder, eventBuilder, playerComponents, index, step);
        }

        commandBuilder.set(BREADCRUMB_CONTAINER + ".Visible", true);
    }

    /**
     * One named step. The page the player is already on is named too, but leads nowhere: it is
     * where the trail ends rather than somewhere to go.
     */
    private int appendStep(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull EntityComponents playerComponents, int index, @Nonnull Route step) {
        Message label = labelOf(playerComponents, step);
        boolean here = step == route;

        appendCrumb(commandBuilder, index, label, here ? null : step);
        if (!here) bindCrumb(eventBuilder, index, step);

        return index + 1;
    }

    /**
     * A quest goes by the title the player may read now, since a secret may have been revealed, or
     * kept again, after the step was taken. One no longer readable keeps the title it had.
     */
    @Nonnull
    private Message labelOf(@Nonnull EntityComponents playerComponents, @Nonnull Route step) {
        Entry entry = step instanceof QuestRoute quest ? resolve(playerComponents, quest.getTarget(), quest.getMark()) : null;
        if (entry != null) return entry.title();

        return step instanceof LabelledRoute labelled ? labelled.getLabel() : Message.raw(step.getName());
    }

    private void appendCrumb(@Nonnull UICommandBuilder commandBuilder, int index, @Nonnull Message label, @Nullable Route target) {
        String crumbSelector = BREADCRUMB_CONTAINER + "[" + index + "] ";

        commandBuilder.append(BREADCRUMB_CONTAINER, theme.document(JournalDocuments.CRUMB))
                      .set(crumbSelector + "#Separator.Visible", index > 0)
                      .set(crumbSelector + "#Link.Visible", target != null)
                      .set(crumbSelector + "#Here.Visible", target == null);

        if (target != null) {
            commandBuilder.set(crumbSelector + "#Link.Text", label);
        } else {
            commandBuilder.set(crumbSelector + "#Here.TextSpans", label);
        }
    }

    private static void bindCrumb(@Nonnull UIEventBuilder eventBuilder, int index, @Nonnull Route target) {
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, BREADCRUMB_CONTAINER + "[" + index + "] #Link", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_CRUMB)
                                                                                                                                   .append(QuestPageEventData.KEY_TARGET, target.getName()), false);
    }

    /**
     * The way back, from the list the open tab stands on down to where the player is. The group of
     * tabs itself is left out: it is not a place anyone stands, and the trail leads to the tab's own
     * list, which is what going back to the root means with a history per tab.
     */
    @Nonnull
    private List<Route> trail() {
        List<Route> trail = new ArrayList<>();

        for (Route step = route; step != null; step = step.getPrevious()) {
            if (step instanceof TabRoute) continue;

            trail.add(step);
        }

        Collections.reverse(trail);
        return trail;
    }

    /**
     * Rebuilt with the list, since the tab standing open is part of what the page is showing. The
     * open one is disabled: that is what marks it, and it stops a click that would redraw the same
     * thing.
     *
     * <p>The rewards tab goes gold while something is waiting on it, so a debt is visible from
     * whichever tab the player is standing on, with how many rewards wait.
     */
    private void renderTabs(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Tab open, int owed) {
        commandBuilder.clear(TABS_CONTAINER);

        int index = 0;
        for (Tab tab : Tab.values()) {
            String tabSelector = TABS_CONTAINER + "[" + index++ + "]";

            boolean gold = tab == Tab.PENDING && owed > 0;

            commandBuilder.append(TABS_CONTAINER, theme.document(gold ? JournalDocuments.TAB_OWED : JournalDocuments.TAB))
                          .set(tabSelector + ".Disabled", open == tab);

            // The owed tab is a button holding its word and the count, which a text button cannot
            if (gold) commandBuilder.set(tabSelector + " #Label.TextSpans", tab.label()).set(tabSelector + " #Count.Text", String.valueOf(owed));
            else commandBuilder.set(tabSelector + ".Text", tab.label());

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, tabSelector, EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_TAB)
                                                                                                    .append(QuestPageEventData.KEY_TARGET, tab.tabName()), false);
        }
    }

    /**
     * The open list's choice of quest states. A menu of its own rather than the client's dropdown,
     * whose entries cannot carry the gem of their state; the theme places it.
     *
     * @param filter the open list's filter, or {@code null} where the page shows no such list.
     */
    private void renderFilter(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nullable Filter filter) {
        boolean menuOpen = filter != null && filterMenuOpen;

        commandBuilder.set(FILTER_BUTTON + ".Visible", filter != null)
                      .set(FILTER_MENU + ".Visible", menuOpen)
                      .clear(FILTER_ENTRIES);
        if (filter == null) return;

        commandBuilder.set(FILTER_LABEL + ".TextSpans", Message.translation(filter.labelKey));
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, FILTER_BUTTON, EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_FILTER_MENU), false);
        if (!menuOpen) return;

        int index = 0;
        for (Filter choice : Filter.values()) {
            String entrySelector = FILTER_ENTRIES + "[" + index++ + "]";

            commandBuilder.append(FILTER_ENTRIES, theme.document(JournalDocuments.FILTER_ENTRY))
                          .set(entrySelector + " #Label.TextSpans", Message.translation(choice.labelKey))
                          .set(entrySelector + " #Gem.Background", QuestPageRows.common(theme, choice.iconName()));
            if (choice == filter) commandBuilder.set(entrySelector + " #Label.Style", QuestPageRows.common(theme, FILTER_SELECTED_STYLE));

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, entrySelector, EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_FILTER)
                                                                                                         .append(QuestPageEventData.KEY_TARGET, choice.name()), false);
        }
    }

    /**
     * The search field of the open list. Its text is written only when the tab changed: written on
     * every redraw, it would fight the player typing in it.
     *
     * @param tab the open tab, or {@code null} where the page shows a single quest.
     */
    private void renderSearch(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nullable Tab tab) {
        commandBuilder.set("#ListTools.Visible", tab != null);
        if (tab == null) return;

        if (tab != searchShown) {
            commandBuilder.set(SEARCH_FIELD + ".Value", state().searches.getOrDefault(tab, ""));
            searchShown = tab;
        }

        eventBuilder.addEventBinding(CustomUIEventBindingType.ValueChanged, SEARCH_FIELD, EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_SEARCH)
                                                                                                   .append(QuestPageEventData.KEY_VALUE, SEARCH_FIELD + ".Value"), false);
    }

    private void setSearch(@Nullable String value) {
        Tab tab = openTab();
        String raw = value == null ? "" : value;

        state().searches.put(tab, raw);
    }

    /**
     * @return the entries whose title holds what the player searched in that tab, all of them
     * when they searched nothing.
     */
    @Nonnull
    private List<Entry> search(@Nonnull List<Entry> entries, @Nonnull Tab tab) {
        String query = normalise(state().searches.getOrDefault(tab, ""));
        if (query.isEmpty()) return entries;

        String language = playerRef.getLanguage();
        return entries.stream().filter(entry -> normalise(PlainTexts.of(entry.title(), language)).contains(query)).toList();
    }

    /**
     * Lower case and without accents, so "eclair" finds "Éclair".
     */
    @Nonnull
    private static String normalise(@Nonnull String text) {
        return Normalizer.normalize(text.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static void setIcon(@Nonnull UICommandBuilder commandBuilder, @Nonnull String selector, @Nullable String icon) {
        if (icon == null) return;

        commandBuilder.set(selector + " #Icon.AssetPath", icon)
                      .set(selector + " #Icon.Visible", true);
    }

    /**
     * The chapters tab's table of contents, groups and chapters appended flat into one list. A
     * group without a chapter shown is left out, having nothing to unfold onto.
     */
    private void renderChapters(@Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull EntityComponents playerComponents, boolean shown) {
        commandBuilder.clear(CHAPTERS_CONTAINER)
                      .set(CHAPTERS_CONTAINER + ".Visible", shown);
        if (!shown) return;

        // Settled before drawing, so a chapter picked by default is drawn as the open one
        OpenQuestChapter open = openChapter(playerComponents);
        int index = 0;

        for (OpenQuestChapterGroup group : OpenQuestChapterGroup.getSorted()) {
            List<OpenQuestChapter> chapters = visibleChapters(playerComponents, group);
            if (chapters.isEmpty()) continue;

            boolean unfoldedGroup = state().unfoldedGroups.contains(group.getId());
            String groupSelector = CHAPTERS_CONTAINER + "[" + index++ + "]";

            commandBuilder.append(CHAPTERS_CONTAINER, theme.document(JournalDocuments.CHAPTER_GROUP))
                          .set(groupSelector + " #Fold.Text", unfoldedGroup ? "-" : "+")
                          .set(groupSelector + " #Name.TextSpans", Message.translation(group.getNameKey()));
            setIcon(commandBuilder, groupSelector, group.getIcon());

            eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, groupSelector, EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_GROUP)
                                                                                                      .append(QuestPageEventData.KEY_TARGET, group.getId()), false);

            if (!unfoldedGroup) continue;

            for (OpenQuestChapter chapter : chapters) {
                String chapterSelector = CHAPTERS_CONTAINER + "[" + index++ + "]";

                commandBuilder.append(CHAPTERS_CONTAINER, theme.document(JournalDocuments.CHAPTER))
                              .set(chapterSelector + " #Name.TextSpans", Message.translation(chapter.getNameKey()));
                setIcon(commandBuilder, chapterSelector, chapter.getIcon());

                if (chapter == open) {
                    commandBuilder.set(chapterSelector + ".Style", QuestPageRows.common(theme, CHAPTER_OPEN_STYLE))
                                  .set(chapterSelector + " #Name.Style", QuestPageRows.common(theme, CHAPTER_OPEN_LABEL_STYLE));
                }

                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, chapterSelector, EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_CHAPTER)
                                                                                                            .append(QuestPageEventData.KEY_TARGET, chapter.getId()), false);
            }
        }
    }

    /**
     * Tracked first, then whatever was picked up last. Both halves answer the same question (what
     * is the player on right now), so tracking a quest is also how they pull it to the top of the
     * list. A quest with no start recorded sorts last rather than first: an unknown date is no
     * claim to being recent.
     */
    private Comparator<AbstractQuestProgression<?>> byTrackedThenRecent(@Nonnull UUID viewer) {
        return Comparator.comparing((AbstractQuestProgression<?> quest) -> tracks.isTracked(quest, viewer), Comparator.reverseOrder())
                         .thenComparing(AbstractQuestProgression.MOST_RECENT_FIRST);
    }

    /**
     * What ended last, first. A finished quest is read for what became of it rather than for what
     * the player is on, so the date that orders it is the one it ended on and not the one it
     * started on. A quest whose end went unrecorded sorts last, the same as an unrecorded start.
     */
    private static final Comparator<AbstractQuestProgression<?>> BY_RECENTLY_COMPLETED =
        Comparator.comparing(AbstractQuestProgression::getCompletedAt, Comparator.nullsLast(Comparator.reverseOrder()));

    /**
     * The running quests first, then what the history kept. Every quest gets a row, the steps of a
     * chain included: a step carries a description, rewards and a rule of its own that a line
     * inside its parent cannot hold. What links them is the objective lines, which lead here.
     */
    @Nonnull
    private List<Entry> collect(@Nonnull EntityComponents playerComponents, @Nonnull Filter filter) {
        var questStore = playerComponents.getComponent(QuestStoreComponent.getComponentType());
        if (questStore == null) return List.of();

        UUID viewer = playerRef.getUuid();
        List<Entry> entries = new ArrayList<>();

        List<AbstractQuestProgression<?>> held = topLevel(questStore.getQuestIds());
        held.sort(filter.isEnded() ? BY_RECENTLY_COMPLETED : byTrackedThenRecent(viewer));

        // One pass over everything the player holds: a quest that ended is set aside rather than
        // deleted, so the finished half of the journal is read the same way as the running half
        for (AbstractQuestProgression<?> quest : held) {
            if (!quest.isListed()) continue;
            if (!filter.accepts(QuestMark.of(quest.getStateFor(viewer)))) continue;

            entries.add(Entry.held(quest, viewer, isOwed(playerComponents, quest.getId())));
        }
        return entries;
    }

    /**
     * The quests nothing else lists. A step of a chain is reached by opening that chain, so listing
     * it here too would put the same quest on the page twice under two different names.
     */
    @Nonnull
    private List<AbstractQuestProgression<?>> topLevel(@Nonnull Set<UUID> questIds) {
        List<AbstractQuestProgression<?>> topLevel = new ArrayList<>();

        for (UUID questId : questIds) {
            AbstractQuestProgression<?> quest = progression.getQuest(questId);
            if (quest == null || drawnByItsGroup(quest)) continue;

            topLevel.add(quest);
        }
        return topLevel;
    }

    /**
     * @return whether the group this quest is a step of is still there to draw it. A step that
     * outlived its group (one kept by {@code PersistChildrenHistory} under a chain that kept
     * nothing of itself) is listed on its own rather than hidden behind something gone, since
     * there is no longer anywhere to open it from.
     */
    private static boolean drawnByItsGroup(@Nonnull AbstractQuestProgression<?> quest) {
        return quest.getParent() != null;
    }

    @Nonnull
    private static Set<String> commonNames() {
        Set<String> names = new HashSet<>(Set.of(VIEW_LIST_ICON, VIEW_GRAPH_ICON, CHAPTER_OPEN_STYLE, CHAPTER_OPEN_LABEL_STYLE, FILTER_SELECTED_STYLE));
        for (Filter filter : Filter.values()) names.add(filter.iconName());
        return Set.copyOf(names);
    }

    private void renderEntry(@Nonnull QuestPageContext context, @Nonnull Entry entry, @Nonnull QuestShape shape) {
        QuestSecret secret = entry.secret();
        String document = secret != null ? theme.document(JournalDocuments.ROW) : QuestPageRows.documentFor(shape, entry.quest(), entry.asset(), theme.document(JournalDocuments.ROW));

        String rowSelector = context.appendRow(document);
        boolean open = state().unfolded.contains(entry.id());

        boolean summarised = !isBlank(entry.summary());
        boolean untold = !entry.shows(QuestSecret.Part.DESCRIPTION) && entry.asset().getDescriptionKey() != null;
        boolean described = untold || !isBlank(entry.description());

        context.getBuilder()
               .set(rowSelector + "#Title.TextSpans", entry.title())
               .set(rowSelector + "#Status.TextSpans", entry.status())
               .set(rowSelector + "#Toggle.Text", open ? "-" : "+")
               .set(rowSelector + "#Summary.Visible", summarised)
               .set(rowSelector + "#Lore.Visible", open && described);

        if (summarised) context.getBuilder().set(rowSelector + "#Summary.TextSpans", entry.summary());

        // A tracked quest is picked out by the row's frame and bar, folded or not
        boolean tracked = entry.quest() != null && tracks.isTracked(entry.quest(), playerRef.getUuid());

        QuestPageRows.setIcon(context, rowSelector + "#Icon", entry.mark());
        if (secret == null) renderCategories(context, rowSelector, entry.asset());

        if (tracked) QuestPageRows.setTracked(context, rowSelector);
        dressing.dress(context.getBuilder(), rowSelector, document, entry.mark(), open, tracked);

        // Drawn whether the row is open or not: a counter beside the title is most of what a folded
        // row is worth. What it appends lands inside #Details, which is what the fold hides.
        int objectives = renderObjectives(context, rowSelector, entry, shape);

        context.getEventBuilder()
               .addEventBinding(CustomUIEventBindingType.Activating, rowSelector + "#Header", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_TOGGLE)
                                                                                                       .append(QuestPageEventData.KEY_TARGET, entry.id()), false);

        if (!open) return;

        if (untold) {
            context.getBuilder().set(rowSelector + "#Description.Visible", false);
            renderRunes(context, rowSelector + "#Lore");
        } else if (described) {
            context.getBuilder().set(rowSelector + "#Description.TextSpans", withMarkup(entry.description()));
        }

        int lines = objectives + renderConditions(context, rowSelector, entry) + renderRewards(context, rowSelector, entry);
        boolean acted = renderActions(context, rowSelector, entry);

        // An unfolded row with nothing under it would open onto a gap. A finished quest that kept
        // no record beyond its name is the case that reaches here.
        context.getBuilder().set(rowSelector + "#Details.Visible", lines > 0 || acted);
    }

    /**
     * The categories the quest is filed under, after its title and drawn folded or not: telling
     * quests apart is what a list is read for. A category no pack declares any more is skipped.
     */
    private static void renderCategories(@Nonnull QuestPageContext context, @Nonnull String rowSelector, @Nullable OpenQuestAsset asset) {
        if (asset == null) return;

        // Appended after the title, which the document declares as the line's first child
        String container = rowSelector + "#TitleLine";
        int index = 1;

        for (String categoryId : asset.getCategories()) {
            OpenQuestCategory category = OpenQuestCategory.getCategory(categoryId);
            if (category == null) continue;

            String chip = container + "[" + index++ + "]";

            context.getBuilder()
                   .append(container, context.document(JournalDocuments.CATEGORY))
                   .set(chip + " #Name.TextSpans", Message.translation(category.getNameKey()))
                   .set(chip + " #Name.Style.TextColor", category.getTextColor())
                   .setObject(chip + ".Background", new PatchStyle().setColor(Value.of(category.getBackgroundColor())));
        }
    }

    /**
     * Only types made of parts draw here: a quest asking for one thing named it in its title. So
     * the heading follows what was actually written rather than the other way round.
     *
     * <p>A quest read from its asset alone hands its own outcome down to whatever it is made of: a
     * chain the player finished is a chain whose every step they finished, and one still locked is
     * locked all the way down. A type that can tell better says so itself.
     */
    private int renderObjectives(@Nonnull QuestPageContext context, @Nonnull String rowSelector, @Nonnull Entry entry, @Nonnull QuestShape shape) {
        if (!entry.shows(QuestSecret.Part.OBJECTIVES)) {
            context.getBuilder().set(rowSelector + "#ObjectivesHeader.Visible", true);
            return renderRunes(context, rowSelector + "#Objectives");
        }

        int lines = context.into(rowSelector + "#Objectives", () -> {
            AbstractQuestProgression<?> quest = entry.quest();

            if (quest != null) {
                QuestPageRows.render(context, shape, rowSelector, quest, entry.asset());
            } else if (entry.asset() != null) {
                Runnable body = () -> context.marking(entry.mark(), () -> QuestPageRows.render(context, shape, rowSelector, null, entry.asset()));
                if (entry.secret() != null) context.lockingMarks(body);
                else body.run();
            }
        });
        if (lines == 0) return 0;

        context.getBuilder()
               .set(rowSelector + "#ObjectivesHeader.Visible", true);

        return lines;
    }

    /**
     * Draws what a secret hides in that section, always as much whatever is hidden.
     */
    private static int renderRunes(@Nonnull QuestPageContext context, @Nonnull String container) {
        return context.into(container, () -> context.appendRow(context.document(JournalDocuments.SECRET_LINES)));
    }

    /**
     * The rules the asset lays on the quest, one line each: its time, its world, how often it can
     * be taken. A rule with nothing left to say (the time left on a quest that is over) draws
     * nothing, and no heading is left behind when none has anything to say.
     */
    private int renderConditions(@Nonnull QuestPageContext context, @Nonnull String rowSelector, @Nonnull Entry entry) {
        OpenQuestAsset asset = entry.asset();
        if (asset == null || asset.getConstraints().length == 0) return 0;
        if (!entry.shows(QuestSecret.Part.CONDITIONS)) {
            context.getBuilder().set(rowSelector + "#ConditionsSection.Visible", true);
            return renderRunes(context, rowSelector + "#Conditions");
        }

        int lines = context.into(rowSelector + "#Conditions", () -> {
            for (QuestConstraint constraint : asset.getConstraints()) {
                QuestPageRows.renderConstraint(context, constraint, asset, entry.quest());
            }
        });
        if (lines == 0) return 0;

        context.getBuilder()
               .set(rowSelector + "#ConditionsSection.Visible", true);

        return lines;
    }

    /**
     * A running quest previews what success would pay; an archived one shows what is still owed,
     * which is what the claim button hands over. A reward that draws nothing (a command, whose
     * workings are none of the player's business) leaves no heading behind either.
     */
    private int renderRewards(@Nonnull QuestPageContext context, @Nonnull String rowSelector, @Nonnull Entry entry) {
        QuestReward[] rewards = entry.rewards();
        if (rewards == null || rewards.length == 0) return 0;
        if (!entry.shows(QuestSecret.Part.REWARDS)) {
            context.getBuilder().set(rowSelector + "#RewardsHeader.Visible", true);
            return renderRunes(context, rowSelector + "#Rewards");
        }

        AbstractQuestProgression<?> paying = entry.quest();

        int lines = context.into(rowSelector + "#Rewards", () ->
            context.paying(paying == null ? null : paying.getId().toString(), () -> {
                for (QuestReward reward : rewards) {
                    QuestPageRows.renderReward(context, reward);
                }
            }));
        if (lines == 0) return 0;

        context.getBuilder()
               .set(rowSelector + "#RewardsHeader.Visible", true);

        return lines;
    }

    /**
     * @return whether the row got a button, so an entry offering nothing to do does not open onto
     * an empty strip.
     */
    private boolean renderActions(@Nonnull QuestPageContext context, @Nonnull String rowSelector, @Nonnull Entry entry) {
        if (entry.claimable()) {
            context.getBuilder()
                   .set(rowSelector + "#Claim.Visible", true)
                   .set(rowSelector + "#Claim.Text", Message.translation("openquests.page.claim"));

            context.getEventBuilder()
                   .addEventBinding(CustomUIEventBindingType.Activating, rowSelector + "#Claim", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_CLAIM)
                                                                                                          .append(QuestPageEventData.KEY_TARGET, entry.id()
                                                                                                                                                      .toString()));
        }

        if (entry.quest() == null || entry.mark() != QuestMark.IN_PROGRESS) return entry.claimable();

        // Offered on every running quest, abandonable or not: what the tracker shows is the
        // player's to decide even where staying on the quest is not
        boolean tracked = tracks.isTracked(entry.quest(), playerRef.getUuid());

        context.getBuilder()
               .set(rowSelector + "#Track.Visible", true)
               .set(rowSelector + "#Track.Text", Message.translation(tracked ? "openquests.page.untrack" : "openquests.page.track"));

        context.getEventBuilder()
               .addEventBinding(CustomUIEventBindingType.Activating, rowSelector + "#Track", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_TRACK)
                                                                                                     .append(QuestPageEventData.KEY_TARGET, entry.id()));

        if (!entry.quest().canBeAbandoned()) return true;

        context.getBuilder()
               .set(rowSelector + "#Abandon.Visible", true)
               .set(rowSelector + "#Abandon.Text", Message.translation("openquests.page.abandon"));

        context.getEventBuilder()
               .addEventBinding(CustomUIEventBindingType.Activating, rowSelector + "#Abandon", EventData.of(QuestPageEventData.KEY_ACTION, QuestPageEventData.ACTION_ABANDON)
                                                                                                        .append(QuestPageEventData.KEY_TARGET, entry.id()));

        return true;
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull QuestPageEventData data) {
        String action = data.getAction();
        if (action == null) return;
        if (PageBar.ACTION.equals(action)) {
            if (!ref.equals(playerRef.getReference())) return;
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player == null || player.getPageManager().getCustomPage() != this) return;
            var ui = new UICommandBuilder();
            var events = new UIEventBuilder();
            if (bar.redraw(data.getTarget(), ui, events)) sendUpdate(ui, events, false);
            return;
        }

        // Anything redrawing the page closes the filter menu; a hover only recolours in place
        if (!KEEPS_FILTER_MENU.contains(action)) filterMenuOpen = false;

        switch (action) {
            case QuestPageEventData.ACTION_TOGGLE -> toggle(data.getTarget());
            case QuestPageEventData.ACTION_CLAIM -> claim(ref, data.getTarget());
            case QuestPageEventData.ACTION_ABANDON -> abandon(ref, data.getTarget());
            case QuestPageEventData.ACTION_TRACK -> track(ref, data.getTarget());
            case QuestPageEventData.ACTION_FILTER -> setFilter(data.getTarget());
            case QuestPageEventData.ACTION_FILTER_MENU -> filterMenuOpen = !filterMenuOpen;
            case QuestPageEventData.ACTION_SEARCH -> setSearch(data.getValue());
            case QuestPageEventData.ACTION_GROUP -> toggleGroup(data.getTarget());
            case QuestPageEventData.ACTION_CHAPTER -> {
                if (data.getTarget() != null) state().openChapter = data.getTarget();
            }
            case QuestPageEventData.ACTION_VIEW -> state().graphMode = !state().graphMode;
            case QuestPageEventData.ACTION_EDIT -> editMode = !editMode && canEdit();
            case QuestPageEventData.ACTION_MOVE -> moveQuest(ref, data.getTarget());

            // Tints the tile picked up in place, like a hover
            case QuestPageEventData.ACTION_SELECT -> {
                if (!editMode) return;

                var commandBuilder = new UICommandBuilder();
                graph.select(commandBuilder, data.getTarget());
                sendUpdate(commandBuilder, false);
                return;
            }

            // Both recolour the lines in place: a redraw would replace the node under the mouse
            case QuestPageEventData.ACTION_HOVER, QuestPageEventData.ACTION_UNHOVER -> {
                var commandBuilder = new UICommandBuilder();
                if (action.equals(QuestPageEventData.ACTION_HOVER)) {
                    graph.hover(commandBuilder, data.getTarget());
                } else {
                    graph.unhover(commandBuilder, data.getTarget());
                }
                sendUpdate(commandBuilder, false);
                return;
            }

            // These three move the player, and the redraw comes back through RouteChangedEvent.
            // Redrawing here as well would draw the page they are leaving.
            case QuestPageEventData.ACTION_OPEN -> {
                open(ref, data.getTarget(), data.getMark());
                return;
            }
            case QuestPageEventData.ACTION_TAB -> {
                select(data.getTarget());
                return;
            }
            case QuestPageEventData.ACTION_CRUMB -> {
                back(data.getTarget());
                return;
            }
            case QuestPageEventData.ACTION_CLOSE -> {
                close(ref, store);
                return;
            }
            default -> {
                return;
            }
        }

        // A claim can open a page of its own (a choice of rewards): the journal is gone from the screen
        var player = EntityComponents.of(ref).getComponent(Player.getComponentType());
        if (player == null || player.getPageManager().getCustomPage() != this) return;

        var commandBuilder = new UICommandBuilder();
        var eventBuilder = new UIEventBuilder();

        render(ref, commandBuilder, eventBuilder);
        sendUpdate(commandBuilder, eventBuilder, false);
    }

    /**
     * Esc dismisses the page by itself, but the frame's own button is only reported to the server,
     * so closing on it is ours to do.
     */
    private void close(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        var player = EntityComponents.of(ref).getComponent(Player.getComponentType());
        if (player == null) return;

        if (player.getPageManager().getCustomPage() != this) return;
        player.getPageManager().setPage(ref, store, Page.None);
    }

    /**
     * Opens a tab, which puts the player back wherever they had got to in it. Each tab is a history
     * of its own; emptying one on the way in would make the three of them one.
     */
    private void select(String target) {
        JournalRoute journal = journal();
        if (journal == null || target == null) return;

        for (Route tab : journal.getTabs()) {
            if (!tab.getName().equals(target)) continue;

            NavigationService.get().setActiveTab(playerRef, router, journal, tab);
            return;
        }
    }

    /**
     * Goes back to a step of the trail. Named rather than held, so the click carries what the page
     * drew and the history is asked again for the route that answers to it.
     */
    private void back(String target) {
        if (target == null) return;

        for (Route step = route; step != null; step = step.getPrevious()) {
            if (!step.getName().equals(target)) continue;

            NavigationService.get().navigate(playerRef, router, step);
            return;
        }
    }

    /**
     * Goes to the quest a link named, whether the player holds it or not. The label is taken here
     * rather than looked up later, since a quest that ends leaves the store and would stop being
     * nameable halfway up the trail.
     *
     * <p>The route is named after what was clicked rather than after what it resolved to: a quest
     * still to come is only ever nameable by its asset, and standing on it has to survive it being
     * handed out while the player reads it.
     */
    private void open(@Nonnull Ref<EntityStore> ref, String target, @Nullable QuestMark inherited) {
        if (target == null) return;

        Entry entry = resolve(EntityComponents.of(ref), target, inherited);
        if (entry == null) return;

        // A secret wears the locked mark, which would outlive its reveal on the route
        NavigationService.get().push(playerRef, router, new QuestRoute(target, entry.title(), entry.secret() != null ? null : inherited));
    }

    private void toggle(String target) {
        if (target == null) return;

        if (!state().unfolded.remove(target)) state().unfolded.add(target);
    }

    private void toggleGroup(String target) {
        if (target == null) return;

        if (!state().unfoldedGroups.remove(target)) state().unfoldedGroups.add(target);
    }

    private void claim(@Nonnull Ref<EntityStore> ref, String target) {
        UUID id = parse(target);
        if (id == null) return;

        rewards.claim(id, EntityComponents.of(ref));
    }

    private void abandon(@Nonnull Ref<EntityStore> ref, String target) {
        UUID id = parse(target);
        if (id == null) return;

        var questStore = EntityComponents.of(ref).getComponent(QuestStoreComponent.getComponentType());
        if (questStore == null) return;

        progression.progress(new PlayerSetStateVisitor(playerRef.getUuid(), id.toString(), QuestState.ABANDONED), questStore.getQuestIds());
    }

    /**
     * Puts a quest on this player's tracker or takes it off, leaving everyone else holding it alone.
     */
    private void track(@Nonnull Ref<EntityStore> ref, String target) {
        UUID id = parse(target);
        if (id == null) return;

        var questStore = EntityComponents.of(ref).getComponent(QuestStoreComponent.getComponentType());
        if (questStore == null || !questStore.getQuestIds().contains(id)) return;

        AbstractQuestProgression<?> quest = progression.getQuest(id);
        if (quest == null) return;

        tracks.toggle(quest, playerRef.getUuid());
    }

    /**
     * A quest naming no description falls back to an empty message rather than to a stand-in, so
     * this is what tells an unwritten description from a written one.
     */
    private static boolean isBlank(@Nonnull Message message) {
        if (message.getMessageId() != null) return false;

        String raw = message.getRawText();
        return raw == null || raw.isEmpty();
    }

    /**
     * Lets a description lay itself out the way vanilla item descriptions do: line breaks, <i>, <b>
     * and <color is="#rrggbb">. Written on the message itself, since {@code Message} has no setter.
     */
    @Nonnull
    private static Message withMarkup(@Nonnull Message message) {
        message.getFormattedMessage().markupEnabled = true;
        return message;
    }

    private static UUID parse(String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * One line of the journal, whether it still has a progression behind it, only a record, or
     * nothing but the asset a quest would be built from.
     *
     * @param id   what a click on this row names: the quest's own id where there is one, and the
     *             asset id for a quest that was never handed out. Doubles as the key the folded rows are kept
     *             under, which is why it is a string rather than a {@link UUID}.
     * @param mark what the row is worth, which is always something: a quest the journal cannot
     *             place at all is one the player was never given, and saying so is the point of showing it.
     */
    private record Entry(@Nonnull String id, String assetId, OpenQuestAsset asset, @Nonnull Message title,
                         @Nonnull Message summary, @Nonnull Message description, @Nonnull Message status, @Nonnull QuestMark mark,
                         AbstractQuestProgression<?> quest, QuestReward[] rewards, boolean claimable, @Nullable QuestSecret secret) {

        /**
         * @return whether that part may be read, as all may of a quest that is no secret.
         */
        boolean shows(@Nonnull QuestSecret.Part part) {
            return secret == null || secret.shows(part);
        }

        /**
         * A quest still a secret, read from its asset alone even when held: a counter or a button
         * would say it is running.
         */
        @Nonnull
        static Entry masked(@Nonnull OpenQuestAsset asset, @Nonnull QuestSecret secret) {
            return new Entry(asset.getId(), asset.getId(), asset, SecretTexts.title(asset, secret), SecretTexts.summary(asset, secret), SecretTexts.description(asset, secret),
                Message.translation(SecretTexts.STATUS_KEY), QuestMark.LOCKED, null, rewardsOf(asset, QuestMark.LOCKED), false, secret);
        }

        /**
         * A quest the player holds, running or finished. One shape for both: a quest that ends is
         * set aside rather than projected down to a record, so its counter, its steps and how far
         * it got are all still there to be drawn.
         */
        @Nonnull
        static Entry held(@Nonnull AbstractQuestProgression<?> quest, @Nonnull UUID viewer, boolean owed) {
            OpenQuestAsset asset = quest.getAsset();

            // What it came to for this player: one who walked away from a quest the others finished
            // reads it as given up, which is what it was for them
            QuestMark mark = QuestMark.of(quest.getStateFor(viewer));

            return of(quest.getId()
                           .toString(), quest.getAssetId(), asset, quest.getTitle(), quest.getShortDescription(), quest.getDescription(), mark, quest, rewardsOf(asset, mark), owed);
        }

        /**
         * A debt, for the tab that lists them. Named after the quest wherever it can still be found
         * and left unnamed where it cannot: a quest that kept no trace of itself leaves an id, and
         * an id is not a name. Always claimable, since a settled debt is not kept.
         */
        @Nonnull
        static Entry owed(@Nonnull PendingRewards owed, @Nullable AbstractQuestProgression<?> quest, @Nonnull UUID viewer) {
            if (quest == null) {
                return of(owed.getQuestId().toString(), null, null, Message.translation("openquests.page.reward.unknown"), Message.raw(""), Message.raw(""), QuestMark.LOST, null, owed.getRewards(), true);
            }

            // Over, yet still a secret: one failed that only success reveals, say
            if (quest.isSecret()) {
                return new Entry(owed.getQuestId().toString(), null, null, SecretTexts.unknown(), Message.raw(""), Message.raw(""), Message.translation(SecretTexts.STATUS_KEY), QuestMark.LOCKED, null, owed.getRewards(), true, null);
            }

            return of(quest.getId().toString(), quest.getAssetId(), quest.getAsset(), quest.getTitle(), quest.getShortDescription(), quest.getDescription(), QuestMark.of(quest.getStateFor(viewer)), quest, owed.getRewards(), true);
        }

        /**
         * A quest read from its asset alone, for one the journal cannot place: never handed out, or
         * ended and kept no record, like a step of a chain, which by default keeps none.
         *
         * <p>Nothing here can be claimed or given up.
         *
         * @param inherited what the quest above it says became of it, or {@code null} when nothing
         *                  says anything, which is what being locked means.
         */
        @Nonnull
        static Entry preview(@Nonnull OpenQuestAsset asset, @Nullable QuestMark inherited) {
            QuestMark mark = inherited == null ? QuestMark.LOCKED : inherited;

            return of(asset.getId(), asset.getId(), asset, AbstractQuestProgression.titleOf(asset), AbstractQuestProgression.shortDescriptionOf(asset), AbstractQuestProgression.descriptionOf(asset), mark, null, rewardsOf(asset, mark), false);
        }

        /**
         * What the row shows under REWARDS: what reaching this outcome pays, and what succeeding
         * pays when that outcome pays nothing.
         *
         * <p>A quest is opened to learn what it is worth, and most quests pay on success alone, so
         * a chain the player gave up, or one they have yet to be given, would answer with an empty
         * list where it could say what is on the table. What the outcome did pay still wins where
         * there is anything, since that is the one thing the row can state as fact.
         */
        @Nonnull
        private static QuestReward[] rewardsOf(OpenQuestAsset asset, @Nonnull QuestMark mark) {
            if (asset == null) return null;

            QuestState reached = mark.toState();
            QuestReward[] paid = reached == null ? NO_REWARDS : asset.getRewards(reached);

            return paid.length > 0 ? paid : asset.getRewards(QuestState.SUCCESSFUL);
        }

        /**
         * The status word follows the mark rather than being chosen beside it, so the two agree.
         */
        @Nonnull
        private static Entry of(@Nonnull String id, String assetId, OpenQuestAsset asset, @Nonnull Message title, @Nonnull Message summary, @Nonnull Message description, @Nonnull QuestMark mark, AbstractQuestProgression<?> quest, QuestReward[] rewards, boolean claimable) {
            return new Entry(id, assetId, asset, title, summary, description, Message.translation(mark.getStatusKey()), mark, quest, rewards, claimable, null);
        }
    }

    /**
     * What the player chose to see in the journal, as opposed to where they stand in it. Held by the
     * journal's route rather than the page, so it outlives the page closing.
     */
    private static final class ViewState {

        /**
         * Rows the player unfolded, by the id their row answers to: a quest id, or the asset id of a
         * quest they were never given. Kept here, since folding is a redraw rather than a client toggle.
         */
        private final Set<String> unfolded = new HashSet<>();

        /**
         * Chapter groups the player unfolded in the chapters tab, by id.
         */
        private final Set<String> unfoldedGroups = new HashSet<>();

        /**
         * The chapter whose quests the chapters tab shows, {@code null} until one is picked or defaulted.
         */
        @Nullable
        private String openChapter;

        @Nonnull
        private Filter questsFilter = Filter.ACTIVE;

        /**
         * Every state by default: a chapter is read as a whole, locked quests included.
         */
        @Nonnull
        private Filter chaptersFilter = Filter.ALL;

        /**
         * Whether the chapters tab shows the open chapter as a graph rather than as a list.
         */
        private boolean graphMode = true;

        /**
         * What the player typed in each tab's search field, as typed.
         */
        private final Map<Tab, String> searches = new EnumMap<>(Tab.class);
    }

    /**
     * Which tab of the journal is on screen. The page holds it, so a click redraws rather than
     * hiding rows the client already has.
     */
    private enum Tab {
        CHAPTERS(JournalRoutes.TAB_CHAPTERS, "openquests.page.tab.chapters"), QUESTS(JournalRoutes.TAB_QUESTS, "openquests.page.tab.quests"), PENDING(JournalRoutes.TAB_PENDING, "openquests.page.tab.rewards");

        private final String tabName;

        private final String labelKey;

        Tab(String tabName, String labelKey) {
            this.tabName = tabName;
            this.labelKey = labelKey;
        }

        /**
         * @return the route this tab is, which is what the history holds and what a click names.
         */
        @Nonnull
        String tabName() {
            return tabName;
        }

        /**
         * @return the tab of that route, falling back to the quests for a name this page no
         * longer offers: a history written by an older version rather than something to refuse.
         */
        @Nonnull
        static Tab ofTab(@Nonnull String tabName) {
            for (Tab tab : values()) {
                if (tab.tabName.equals(tabName)) return tab;
            }
            return QUESTS;
        }

        @Nonnull
        Message label() {
            return Message.translation(labelKey);
        }
    }

    /**
     * Which quests a list shows, by what became of them. Declaration order is the dropdown's.
     */
    private enum Filter {
        ALL("openquests.page.filter.all"),
        ACTIVE("openquests.page.filter.active"),
        DONE("openquests.page.filter.done"),
        SUCCESSFUL("openquests.page.filter.successful"),
        FAILED("openquests.page.filter.failed"),
        ABANDONED("openquests.page.filter.abandoned"),
        LOCKED("openquests.page.filter.locked");

        private final String labelKey;

        Filter(String labelKey) {
            this.labelKey = labelKey;
        }

        /**
         * @return whether a quest marked so belongs on this list. A quest whose record was lost
         * still ended, so it counts as done without matching any one outcome.
         */
        boolean accepts(@Nonnull QuestMark mark) {
            return switch (this) {
                case ALL -> true;
                case ACTIVE -> mark == QuestMark.IN_PROGRESS;
                case DONE -> mark != QuestMark.IN_PROGRESS && mark != QuestMark.LOCKED;
                case SUCCESSFUL -> mark == QuestMark.SUCCESSFUL;
                case FAILED -> mark == QuestMark.FAILED;
                case ABANDONED -> mark == QuestMark.ABANDONED;
                case LOCKED -> mark == QuestMark.LOCKED;
            };
        }

        /**
         * @return whether this list only holds quests that ended, which are read latest first.
         */
        boolean isEnded() {
            return this == DONE || this == SUCCESSFUL || this == FAILED || this == ABANDONED;
        }

        /**
         * @return the named value of the theme's common document drawn as this entry's gem, such as {@code FilterIconAll}.
         */
        String iconName() {
            return QuestPageRows.valueName("FilterIcon", this);
        }

        /**
         * @return the filter the dropdown sent, or {@code fallback} for a value it never offered.
         */
        @Nonnull
        static Filter parse(@Nullable String value, @Nonnull Filter fallback) {
            for (Filter filter : values()) {
                if (filter.name().equals(value)) return filter;
            }
            return fallback;
        }
    }

    public static class QuestPageEventData {
        static final String KEY_ACTION = "Action";
        static final String KEY_TARGET = "Target";
        static final String KEY_MARK = "Mark";

        /** Read off the element on the client: the {@code @} asks for its value rather than a constant. */
        static final String KEY_VALUE = "@Value";

        static final String ACTION_TOGGLE = "toggle";
        static final String ACTION_OPEN = "open";
        static final String ACTION_CLAIM = "claim";
        static final String ACTION_ABANDON = "abandon";
        static final String ACTION_TRACK = "track";
        static final String ACTION_TAB = "tab";
        static final String ACTION_FILTER = "filter";
        static final String ACTION_FILTER_MENU = "filter-menu";
        static final String ACTION_SEARCH = "search";
        static final String ACTION_GROUP = "group";
        static final String ACTION_CHAPTER = "chapter";
        static final String ACTION_VIEW = "view";
        static final String ACTION_UNHOVER = "unhover";
        static final String ACTION_EDIT = "edit";
        static final String ACTION_SELECT = "select";
        static final String ACTION_MOVE = "move";
        static final String ACTION_HOVER = "hover";
        static final String ACTION_CRUMB = "crumb";
        static final String ACTION_CLOSE = "close";

        public static final BuilderCodec<QuestPageEventData> CODEC = BuilderCodec.builder(QuestPageEventData.class, QuestPageEventData::new)
                                                                                 .append(new KeyedCodec<>(KEY_ACTION, Codec.STRING), (data, value) -> data.action = value, data -> data.action)
                                                                                 .documentation("Action requested by the journal control.")
                                                                                 .add()
                                                                                 .append(new KeyedCodec<>(KEY_TARGET, Codec.STRING), (data, value) -> data.target = value, data -> data.target)
                                                                                 .documentation("Identifier of the item the action applies to, when applicable.")
                                                                                 .add()
                                                                                 .append(new KeyedCodec<>(KEY_MARK, Codec.STRING), (data, value) -> data.mark = value, data -> data.mark)
                                                                                 .documentation("Additional marker supplied by the journal control, when applicable.")
                                                                                 .add()
                                                                                 .append(new KeyedCodec<>(KEY_VALUE, Codec.STRING), (data, value) -> data.value = value, data -> data.value)
                                                                                 .documentation("Value supplied by the journal control, when applicable.")
                                                                                 .add()
                                                                                 .documentation("Carries an interaction from the quest journal.")
                                                                                 .build();

        private String action;
        private String target;
        private String value;

        /**
         * What the line that was clicked said the quest was worth, for one nothing else can tell.
         * Held as written rather than as a {@link QuestMark}: an event binding sends an enum by its
         * own name, which is not the spelling an {@code EnumCodec} would read back.
         */
        private String mark;

        public String getAction() {
            return action;
        }

        public String getTarget() {
            return target;
        }

        /**
         * @return what the element that sent the event held, such as the entry a dropdown now shows.
         */
        public String getValue() {
            return value;
        }

        /**
         * @return the mark the click carried, or {@code null} when it carried none, and for a
         * name no version of this page ever wrote, which is a stale client rather than a fault.
         */
        @Nullable
        public QuestMark getMark() {
            return QuestMark.parse(mark);
        }
    }
}
