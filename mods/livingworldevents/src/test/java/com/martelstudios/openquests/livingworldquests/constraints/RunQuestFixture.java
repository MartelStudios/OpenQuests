package com.martelstudios.openquests.livingworldquests.constraints;

import com.hypixel.hytale.codec.ExtraInfo;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.models.AbstractCompositeQuestProgression;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestOrigin;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestStateVersion;
import com.martelstudios.openquests.livingworldquests.assignments.RunOccasion;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import org.bson.BsonDocument;

import java.util.List;
import java.util.Map;
import java.util.Optional;

final class RunQuestFixture {

    private RunQuestFixture() {}

    static QuestOrigin origin(RunIdentity run) {
        return new QuestOrigin("TestAssignment", "Quest", "event:" + RunOccasion.keyOf(run));
    }

    static TestQuest quest(boolean constrained, RunIdentity run) {
        return new TestAsset(constrained).builder().origin(run == null ? null : origin(run)).build();
    }

    static RunOutcome outcome(RunIdentity run, RunEnding ending) {
        return new RunOutcome(snapshot(run), Optional.of(ending), ending.name(), null, 0);
    }

    static RunSnapshot snapshot(RunIdentity run) {
        return new RunSnapshot(run.world(), "test", "Test", run.token(), "running", 0,
            null, List.of(), Map.of(), null);
    }

    static final class TestAsset extends OpenQuestAsset {
        TestAsset(boolean constrained) {
            id = "Quest";
            if (constrained) {
                constraints = new QuestConstraint[]{LivingWorldQuestsDuringRunConstraint.CODEC
                    .decode(new BsonDocument(), new ExtraInfo())};
            }
        }

        /** Builds without an asset store so the gate can be tested in isolation. */
        @Override
        public AbstractQuestProgression.Builder<TestQuest, ?> builder() {
            return AbstractQuestProgression.Builder.of(new TestQuest(this), getId());
        }
    }

    static final class TestQuest extends AbstractQuestProgression<TestQuest> {
        private final TestAsset asset;
        TestGroup parent;

        private TestQuest(TestAsset asset) {
            this.asset = asset;
        }

        /** Supplies constraints from a locally constructed asset. */
        @Override
        public TestAsset getAsset() {
            return asset;
        }

        /** Supplies the same parent relation the core uses to find the head. */
        @Override
        public TestGroup getParent() {
            return parent;
        }

        /** Leaves state transitions observable without a connected event bus. */
        @Override
        public void announce(QuestState previous, QuestStateVersion now, boolean madeHere) {}
    }

    static final class TestGroup extends AbstractCompositeQuestProgression<TestGroup> {
        private final TestAsset asset = new TestAsset(true);

        /** Lets the gate resolve the constraint from the enclosing composite. */
        @Override
        public TestAsset getAsset() {
            return asset;
        }
    }
}
