package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.trigger.AssignmentTrigger;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;
import com.martelstudios.openquests.livingworldquests.spec.EventSpec;
import com.martelstudios.openquests.livingworldquests.spec.StepSpec;

import javax.annotation.Nullable;

/** Offers an assignment for a run at its start or when the selected milestone holds. */
public final class LivingWorldQuestsRunStartedTrigger extends AssignmentTrigger {

    public static final BuilderCodec<LivingWorldQuestsRunStartedTrigger> CODEC =
        BuilderCodec.builder(LivingWorldQuestsRunStartedTrigger.class, LivingWorldQuestsRunStartedTrigger::new,
                AssignmentTrigger.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING), (trigger, event) -> trigger.event = event, trigger -> trigger.event)
            .metadata(DataSets.EVENT_DROPDOWN)
            .documentation("ID of the event that offers the assignment, defaulting to ALL.")
            .add()
            .append(new KeyedCodec<>("Step", new EnumCodec<>(RunStep.class)), (trigger, step) -> trigger.step = step, trigger -> trigger.step)
            .documentation("Milestone that must hold before the assignment is offered, defaulting to the run start.")
            .add()
            .append(new KeyedCodec<>("Boss", Codec.STRING), (trigger, boss) -> trigger.boss = boss, trigger -> trigger.boss)
            .metadata(DataSets.BOSS_AUTOCOMPLETE)
            .documentation("Boss ID for BossMade or BossDead, with ALL accepting any named boss and omission meaning the first boss.")
            .add()
            .append(new KeyedCodec<>("MinValue", Codec.INTEGER), (trigger, min) -> trigger.minValue = min, trigger -> trigger.minValue)
            .documentation("Inclusive minimum value for a numeric milestone, unset by default.")
            .add()
            .documentation("Offers quests to participants of a matching Living World Events run.")
            .build();

    private String event = AnyValue.ALL;
    @Nullable
    private RunStep step;
    @Nullable
    private String boss;
    @Nullable
    private Integer minValue;

    /** Makes the authored event ID available to reference validation. */
    public String getEvent() {
        return event;
    }

    /** Preserves eligibility for late participants using the current run state. */
    public boolean matches(RunSnapshot run) {
        if (!new EventSpec(event).test(run)) return false;
        return step == null || new StepSpec(step, boss, minValue, null).heldBy(run);
    }

    /** Uses the specific milestone callback so an unrelated change does not trigger the offer. */
    public boolean matches(RunStepReached reached) {
        return step != null && new EventSpec(event).test(reached.run())
            && new StepSpec(step, boss, minValue, null).test(reached);
    }

    /** Lets a world scope use the event's world as its holder. */
    @Override
    public boolean hasPlace() {
        return true;
    }

    /** Lets a world group include any world where the event can run. */
    @Override
    public boolean happensIn(World world) {
        return true;
    }

    /** Catches filters that need a milestone to mean anything. */
    @Nullable
    @Override
    public String findInconsistency() {
        if (minValue != null && step == null) return "MinValue requires a Step for a Living World Events run trigger.";
        if (boss != null && step != RunStep.BOSS_MADE && step != RunStep.BOSS_DEAD) {
            return "Boss requires BossMade or BossDead for a Living World Events run trigger.";
        }
        return null;
    }
}
