package com.martelstudios.openquests.extension.journal;

import com.martelstudios.openquests.core.chapters.OpenQuestsChapterQuest;
import com.martelstudios.openquests.core.chapters.OpenQuestChapter;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestSecret;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.rewards.grantquest.GrantedQuests;
import org.joml.Vector2i;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Function;

/**
 * One chapter as a graph for one player: its quests in cells of a grid, linked wherever one hands
 * out another. Built per draw, since every node says where this player stands.
 */
final class ChapterGraph {

    /**
     * What a quest wearing no icon of its own, in a chapter giving it none, is drawn as.
     */
    private static final String DEFAULT_ICON = "Icons/ResourceTypes/Books.png";

    /**
     * @param icon   the path under {@code Common/} the tile draws, always set.
     * @param secret what masks the quest, or {@code null} when the player may read it.
     */
    record Node(@Nonnull String assetId, @Nonnull OpenQuestAsset asset, @Nonnull String icon, int column, int row, @Nonnull QuestMark mark, @Nullable QuestSecret secret) {}

    /**
     * @return the chapter's icon for the quest, else the quest's own, else a book.
     */
    @Nonnull
    private static String iconOf(@Nonnull OpenQuestsChapterQuest entry, @Nonnull OpenQuestAsset asset) {
        if (entry.getIcon() != null) return entry.getIcon();
        return asset.getIcon() != null ? asset.getIcon() : DEFAULT_ICON;
    }

    /**
     * @param outcomes the outcomes of {@code from} that hand {@code to} out, one or several.
     */
    record Edge(@Nonnull Node from, @Nonnull Node to, @Nonnull Set<QuestState> outcomes) {

        /**
         * @return the outcome that led along this edge, or {@code null} while it is not taken.
         */
        @Nullable
        QuestState taken() {
            QuestState reached = from.mark().toState();
            return reached != null && outcomes.contains(reached) ? reached : null;
        }
    }

    private final List<Node> nodes;
    private final List<Edge> edges;

    private ChapterGraph(@Nonnull List<Node> nodes, @Nonnull List<Edge> edges) {
        this.nodes = nodes;
        this.edges = edges;
    }

    @Nonnull
    List<Node> nodes() {
        return nodes;
    }

    @Nonnull
    List<Edge> edges() {
        return edges;
    }

    /**
     * @param disclosures what the player may read, which also finds their runs.
     * @param everyQuest whether to draw the quests the player is not shown too, for an editor
     *                   laying the chapter out.
     */
    @Nonnull
    static ChapterGraph of(@Nonnull OpenQuestChapter chapter, @Nonnull QuestDisclosures disclosures, @Nonnull UUID viewer, boolean everyQuest) {
        return of(chapter, disclosures, viewer, everyQuest, OpenQuestAsset::getAsset);
    }

    @Nonnull
    static ChapterGraph of(@Nonnull OpenQuestChapter chapter, @Nonnull QuestDisclosures disclosures, @Nonnull UUID viewer, boolean everyQuest, @Nonnull Function<String, OpenQuestAsset> assets) {
        Map<String, OpenQuestAsset> all = new LinkedHashMap<>();
        Map<String, OpenQuestAsset> shown = new LinkedHashMap<>();
        Map<String, OpenQuestsChapterQuest> entries = new HashMap<>();
        Map<String, QuestMark> marks = new HashMap<>();
        Map<String, QuestSecret> secrets = new HashMap<>();

        for (OpenQuestsChapterQuest entry : chapter.getQuests()) {
            String assetId = entry.getQuest();
            AbstractQuestProgression<?> run = disclosures.run(assetId);
            OpenQuestAsset asset = assets.apply(assetId);
            if (asset == null || all.containsKey(assetId)) continue;

            all.put(assetId, asset);
            entries.put(assetId, entry);
            if (!everyQuest && disclosures.of(assetId) == QuestDisclosure.ABSENT) continue;

            shown.put(assetId, asset);
            QuestSecret secret = everyQuest ? null : disclosures.secretOf(assetId);
            if (secret != null) secrets.put(assetId, secret);
            marks.put(assetId, run == null || secret != null ? QuestMark.LOCKED : QuestMark.of(run.getStateFor(viewer)));
        }

        // Placed with the hidden ones, so the others never move nor borrow a cell when they appear
        Map<String, int[]> cells = place(entries, all.keySet(), grants(all));

        Map<String, Node> nodes = new LinkedHashMap<>();
        shown.forEach((assetId, asset) -> {
            int[] cell = cells.get(assetId);
            nodes.put(assetId, new Node(assetId, asset, iconOf(entries.get(assetId), asset), cell[0], cell[1], marks.get(assetId), secrets.get(assetId)));
        });

        List<Edge> edges = new ArrayList<>();
        grants(shown).forEach((from, targets) -> targets.forEach((to, outcomes) -> edges.add(new Edge(nodes.get(from), nodes.get(to), outcomes))));

        return new ChapterGraph(List.copyOf(nodes.values()), edges);
    }

    /**
     * @return for each of these quests, those among them it hands out and on which outcomes. A quest
     * handing itself out again (a retry) draws no edge: there is nowhere for it to go.
     */
    @Nonnull
    private static Map<String, Map<String, Set<QuestState>>> grants(@Nonnull Map<String, OpenQuestAsset> shown) {
        Map<String, Map<String, Set<QuestState>>> grants = new LinkedHashMap<>();

        shown.forEach((from, asset) -> {
            GrantedQuests.of(asset).forEach((to, outcomes) -> {
                if (to.equals(from) || !shown.containsKey(to)) return;

                grants.computeIfAbsent(from, key -> new LinkedHashMap<>()).put(to, outcomes);
            });
        });
        return grants;
    }

    /**
     * Cells for every quest, hidden ones included: the positions the chapter gives first, then the rest in chapter order, each
     * one column right of the furthest quest handing it out and in the first free row there.
     *
     * @return {column, row} by asset id.
     */
    @Nonnull
    private static Map<String, int[]> place(@Nonnull Map<String, OpenQuestsChapterQuest> entries, @Nonnull Set<String> shown, @Nonnull Map<String, Map<String, Set<QuestState>>> grants) {
        Map<String, int[]> cells = new HashMap<>();
        Set<Long> taken = new HashSet<>();

        for (String assetId : shown) {
            Vector2i position = entries.get(assetId).getPosition();
            if (position == null) continue;

            cells.put(assetId, new int[]{position.x, position.y});
            taken.add(key(position.x, position.y));
        }

        for (String assetId : shown) {
            if (cells.containsKey(assetId)) continue;

            int column = 0;
            for (var entry : grants.entrySet()) {
                int[] granter = cells.get(entry.getKey());
                if (granter != null && entry.getValue().containsKey(assetId)) column = Math.max(column, granter[0] + 1);
            }

            int row = 0;
            while (taken.contains(key(column, row))) row++;

            cells.put(assetId, new int[]{column, row});
            taken.add(key(column, row));
        }
        return cells;
    }

    private static long key(int column, int row) {
        return ((long) column << 32) | (row & 0xffffffffL);
    }
}
