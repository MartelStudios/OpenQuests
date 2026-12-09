package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestBannerTimelineTest {

    private final QuestBannerLook look = new QuestBannerLook("in.ui", "out.ui", 4, 300, 3000, 600);

    @Test
    void fadesInLevelByLevel() {
        List<Step> steps = QuestBannerTimeline.of(look);

        assertEquals(new Step("in.ui", 1, 0), steps.get(0));
        assertEquals(new Step("in.ui", 4, 225), steps.get(3));
    }

    @Test
    void holdsThenFadesOutWithTheOutDocument() {
        List<Step> steps = QuestBannerTimeline.of(look);

        assertEquals(new Step("out.ui", 4, 3300), steps.get(4));
        assertEquals(new Step("out.ui", 1, 3750), steps.get(7));
        assertEquals(new Step("out.ui", 0, 3900), steps.get(8));
        assertEquals(9, steps.size());
    }

    @Test
    void singleLevelHasNoFadeSteps() {
        List<Step> steps = QuestBannerTimeline.of(new QuestBannerLook("in.ui", "out.ui", 1, 300, 3000, 600));

        assertEquals(List.of(new Step("in.ui", 1, 0), new Step("out.ui", 1, 3300), new Step("out.ui", 0, 3900)), steps);
    }

    @Test
    void zeroFadeKeepsTimesOrdered() {
        List<Step> steps = QuestBannerTimeline.of(new QuestBannerLook("in.ui", "out.ui", 4, 0, 3000, 0));

        for (int i = 1; i < steps.size(); i++) assertTrue(steps.get(i).atMillis() >= steps.get(i - 1).atMillis());
    }

    @Test
    void onlyTheLastStepRemovesTheBanner() {
        List<Step> steps = QuestBannerTimeline.of(look);

        assertTrue(steps.getLast().isRemoval());
        assertTrue(steps.subList(0, steps.size() - 1).stream().noneMatch(Step::isRemoval));
    }
}
