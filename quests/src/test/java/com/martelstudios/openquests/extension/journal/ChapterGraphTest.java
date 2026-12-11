package com.martelstudios.openquests.extension.journal;

import com.martelstudios.openquests.core.TestQuestAsset;
import com.martelstudios.openquests.core.chapters.OpenQuestChapter;
import com.martelstudios.openquests.core.chapters.OpenQuestsChapterQuest;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestVisibility;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Where a chapter's graph puts the quests it was given no position for.
 */
class ChapterGraphTest {

    @Test
    void aHiddenQuestKeepsItsCell() {
        Map<String, OpenQuestAsset> assets = new LinkedHashMap<>();
        assets.put("First", new TestQuestAsset().named("First").seen(QuestVisibility.ALWAYS));
        assets.put("Hidden", new TestQuestAsset().named("Hidden").seen(QuestVisibility.WHEN_NEXT));
        assets.put("Last", new TestQuestAsset().named("Last").seen(QuestVisibility.ALWAYS));
        QuestDisclosures disclosures = new QuestDisclosures(List.of(), id -> null, assets::get, asset -> Set.of());

        ChapterGraph graph = ChapterGraph.of(new Chapter("First", "Hidden", "Last"), disclosures, UUID.randomUUID(), false, assets::get);

        assertEquals(List.of("First 0,0", "Last 0,2"), graph.nodes().stream().map(node -> node.assetId() + " " + node.column() + "," + node.row()).toList());
    }

    private static final class Chapter extends OpenQuestChapter {

        private Chapter(String... questIds) {
            quests = Arrays.stream(questIds).map(Entry::new).toArray(OpenQuestsChapterQuest[]::new);
        }
    }

    private static final class Entry extends OpenQuestsChapterQuest {

        private final String id;

        private Entry(String id) {
            this.id = id;
        }

        @Override
        public String getQuest() {
            return id;
        }
    }
}
