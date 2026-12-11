package com.martelstudios.openquests.extension.journal;

import com.martelstudios.openquests.core.TestQuestAsset;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestSecret;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestVisibility;
import com.martelstudios.openquests.core.persistence.TestQuestProgression;
import com.martelstudios.openquests.extension.quests.composite.CompositeScene;
import com.martelstudios.openquests.extension.quests.composite.OpenQuestsCompositeAsset;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * What a player may read of a quest, whatever names it.
 */
class QuestDisclosuresTest {

    private final Map<String, OpenQuestAsset> assets = new HashMap<>();
    private final Map<String, Set<String>> grants = new HashMap<>();
    private final List<AbstractQuestProgression<?>> held = new ArrayList<>();

    @Test
    void withoutASecretVisibilityAloneDecides() {
        declare("Later", QuestVisibility.WHEN_COMPLETED, null);
        declare("Open", QuestVisibility.ALWAYS, null);

        assertEquals(QuestDisclosure.ABSENT, of("Later"));
        assertEquals(QuestDisclosure.REVEALED, of("Open"));
        assertEquals(QuestDisclosure.ABSENT, of("Unknown"));
    }

    @Test
    void aSecretUntilStartedIsRevealedOnceHeld() {
        declare("Story", QuestVisibility.ALWAYS, QuestVisibility.WHEN_STARTED);

        assertEquals(QuestDisclosure.MASKED, of("Story"));
        assertNotNull(disclosures().secretOf("Story"));

        hold("Story");

        assertEquals(QuestDisclosure.REVEALED, of("Story"));
        assertNull(disclosures().secretOf("Story"));
    }

    @Test
    void aRunningAchievementIsMaskedByItsIdAndByItsAsset() {
        declare("Feat", QuestVisibility.ALWAYS, QuestVisibility.WHEN_COMPLETED);
        TestQuestProgression run = hold("Feat");

        assertEquals(QuestDisclosure.MASKED, of("Feat"));
        assertEquals(QuestDisclosure.MASKED, of(run.getId().toString()));

        run.end(QuestState.SUCCESSFUL);

        assertEquals(QuestDisclosure.REVEALED, of("Feat"));
    }

    @Test
    void aSecretUntilNeverStaysOne() {
        declare("Enigma", QuestVisibility.ALWAYS, QuestVisibility.NEVER);
        hold("Enigma").end(QuestState.SUCCESSFUL);

        assertEquals(QuestDisclosure.MASKED, of("Enigma"));
    }

    @Test
    void fogClearsOneQuestAhead() {
        declare("First", QuestVisibility.ALWAYS, null);
        declare("Second", QuestVisibility.WHEN_NEXT, QuestVisibility.WHEN_STARTED);
        declare("Third", QuestVisibility.WHEN_NEXT, QuestVisibility.WHEN_STARTED);
        grants.put("First", Set.of("Second"));
        grants.put("Second", Set.of("Third"));

        assertEquals(QuestDisclosure.ABSENT, of("Second"));

        TestQuestProgression first = hold("First");
        assertEquals(QuestDisclosure.MASKED, of("Second"));
        assertEquals(QuestDisclosure.ABSENT, of("Third"));

        first.end(QuestState.FAILED);
        assertEquals(QuestDisclosure.MASKED, of("Second"));

        hold("Second");
        assertEquals(QuestDisclosure.REVEALED, of("Second"));
        assertEquals(QuestDisclosure.MASKED, of("Third"));
    }

    @Test
    void aSecretMayLastUntilTheQuestIsNext() {
        declare("First", QuestVisibility.ALWAYS, null);
        declare("Second", QuestVisibility.ALWAYS, QuestVisibility.WHEN_NEXT);
        grants.put("First", Set.of("Second"));

        assertEquals(QuestDisclosure.MASKED, of("Second"));
        hold("First");
        assertEquals(QuestDisclosure.REVEALED, of("Second"));
    }

    @Test
    void aNeverHeldQuestStaysMaskedWhateverLedToIt() {
        declare("Done", QuestVisibility.ALWAYS, null);
        declare("Story", QuestVisibility.ALWAYS, QuestVisibility.WHEN_STARTED);
        hold("Done").end(QuestState.SUCCESSFUL);

        assertEquals(QuestDisclosure.MASKED, of("Story"));
    }

    @Test
    void aStepGoneFromTheStoreStaysRevealed() {
        CompositeScene scene = new CompositeScene(OpenQuestsCompositeAsset.Operator.AND, QuestVisibility.ALWAYS)
            .goneSecret(QuestVisibility.WHEN_STARTED, QuestState.SUCCESSFUL);

        QuestDisclosures disclosures = new QuestDisclosures(List.of(scene.group()), scene::quest, scene::asset, asset -> Set.of());

        assertEquals(QuestDisclosure.REVEALED, disclosures.of("step0"));
    }

    private QuestDisclosure of(String target) {
        return disclosures().of(target);
    }

    private QuestDisclosures disclosures() {
        return new QuestDisclosures(held, id -> null, assets::get, asset -> grants.getOrDefault(asset.getId(), Set.of()));
    }

    private void declare(String id, QuestVisibility visibility, QuestVisibility until) {
        TestQuestAsset asset = new TestQuestAsset().named(id).seen(visibility);
        if (until != null) asset.secret(new QuestSecret(until, null));
        assets.put(id, asset);
    }

    private TestQuestProgression hold(String id) {
        TestQuestProgression run = new TestQuestProgression() {
            @Override
            public String getAssetId() {
                return id;
            }
        }.withAsset(assets.get(id));
        held.add(run);
        return run;
    }
}
