package com.martelstudios.openquests.extension.journal;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The documents the Classic journal draws, by the key a theme replaces them under.
 */
public final class JournalDocuments {

    public static final String PAGE = "Page";
    public static final String TAB = "Tab";
    public static final String TAB_OWED = "TabOwed";
    public static final String CRUMB = "Crumb";
    public static final String CRUMB_MORE = "CrumbMore";
    public static final String CATEGORY = "Category";
    public static final String CHAPTER_GROUP = "ChapterGroup";
    public static final String CHAPTER = "Chapter";
    public static final String ROW = "Row";
    public static final String LINE_ROW = "LineRow";
    public static final String QUEST_LINE = "QuestLine";
    public static final String ITEM_LINE = "ItemLine";
    public static final String IMAGE_LINE = "ImageLine";
    public static final String CONDITION_LINE = "ConditionLine";
    public static final String FILTER_ENTRY = "FilterEntry";
    public static final String REQUIREMENT_LINE = "RequirementLine";
    public static final String COMMON = "Common";
    public static final String SEPARATOR = "Separator";
    public static final String GRAPH_NODE = "GraphNode";
    public static final String GRAPH_NODE_SECRET = "GraphNodeSecret";
    public static final String SECRET_LINES = "SecretLines";
    public static final String GRAPH_LINE = "GraphLine";
    public static final String GRAPH_ARROW = "GraphArrow";
    public static final String GRAPH_CELL = "GraphCell";
    public static final String CHOICE_PAGE = "ChoicePage";
    public static final String CHOICE_OPTION = "ChoiceOption";
    public static final String MAP_BUTTON = "MapButton";

    /**
     * Today's documents, which a server choosing no theme keeps drawing.
     */
    public static final Map<String, String> CLASSIC = Map.ofEntries(
            Map.entry(PAGE, "OpenQuests/Pages/QuestPage.ui"),
            Map.entry(TAB, "OpenQuests/Pages/QuestPageTab.ui"),
            Map.entry(TAB_OWED, "OpenQuests/Pages/QuestPageTabOwed.ui"),
            Map.entry(CRUMB, "OpenQuests/Pages/QuestPageCrumb.ui"),
            Map.entry(CRUMB_MORE, "OpenQuests/Pages/QuestPageCrumbMore.ui"),
            Map.entry(CATEGORY, "OpenQuests/Pages/QuestPageCategory.ui"),
            Map.entry(CHAPTER_GROUP, "OpenQuests/Pages/QuestPageChapterGroup.ui"),
            Map.entry(CHAPTER, "OpenQuests/Pages/QuestPageChapter.ui"),
            Map.entry(ROW, "OpenQuests/Pages/QuestPageRow.ui"),
            Map.entry(LINE_ROW, "OpenQuests/Pages/QuestPageLineRow.ui"),
            Map.entry(QUEST_LINE, "OpenQuests/Pages/QuestPageQuestLine.ui"),
            Map.entry(ITEM_LINE, "OpenQuests/Pages/QuestPageItemLine.ui"),
            Map.entry(IMAGE_LINE, "OpenQuests/Pages/QuestPageImageLine.ui"),
            Map.entry(CONDITION_LINE, "OpenQuests/Pages/QuestPageConditionLine.ui"),
            Map.entry(FILTER_ENTRY, "OpenQuests/Pages/QuestPageFilterEntry.ui"),
            Map.entry(REQUIREMENT_LINE, "OpenQuests/Pages/QuestPageRequirementLine.ui"),
            Map.entry(COMMON, "OpenQuests/Pages/QuestPageCommon.ui"),
            Map.entry(SEPARATOR, "OpenQuests/Pages/QuestPageSeparator.ui"),
            Map.entry(GRAPH_NODE, "OpenQuests/Pages/QuestPageGraphNode.ui"),
            Map.entry(GRAPH_NODE_SECRET, "OpenQuests/Pages/QuestPageGraphNodeSecret.ui"),
            Map.entry(SECRET_LINES, "OpenQuests/Pages/QuestPageSecretLines.ui"),
            Map.entry(GRAPH_LINE, "OpenQuests/Pages/QuestPageGraphLine.ui"),
            Map.entry(GRAPH_ARROW, "OpenQuests/Pages/QuestPageGraphArrow.ui"),
            Map.entry(GRAPH_CELL, "OpenQuests/Pages/QuestPageGraphCell.ui"),
            Map.entry(CHOICE_PAGE, "OpenQuests/Pages/ChoiceRewardPage.ui"),
            Map.entry(CHOICE_OPTION, "OpenQuests/Pages/ChoiceRewardOption.ui"),
            Map.entry(MAP_BUTTON, "OpenQuests/Pages/MapButton.ui"));

    /**
     * @return every named value the Classic journal reads from the {@link #COMMON} document. A theme
     * replacing {@code Common} defines each of them: the client cannot fall back on Classic for one name.
     */
    public static Set<String> commonNames() {
        Set<String> names = new HashSet<>(QuestPageRows.COMMON_NAMES);
        names.addAll(QuestRowDressing.COMMON_NAMES);
        names.addAll(ChapterGraphView.commonNames());
        names.addAll(QuestPage.COMMON_NAMES);
        return Set.copyOf(names);
    }

    private JournalDocuments() {}
}
