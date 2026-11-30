package com.martelstudios.openquests.livingworldquests.conditions;

import com.martelstudios.opendialogues.OpenDialoguesPlugin;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;

/** Gives OpenDialogues the Living World Events conditions. */
public final class ConditionsFeature {

    private final LweSource source;

    /** Takes the source the conditions read through their access point. */
    public ConditionsFeature(LweSource source) {
        this.source = source;
    }

    /** Registers during setup, after OpenDialogues and before dialogue assets load. */
    public void register() {
        LweConditionSource.install(source);
        var registry = OpenDialoguesPlugin.get().getRegistry();
        registry.registerCondition(LivingWorldQuestsRunActiveCondition.TYPE, LivingWorldQuestsRunActiveCondition.class,
            LivingWorldQuestsRunActiveCondition.CODEC);
        registry.registerCondition(LivingWorldQuestsForecastCondition.TYPE, LivingWorldQuestsForecastCondition.class,
            LivingWorldQuestsForecastCondition.CODEC);
        registry.registerCondition(LivingWorldQuestsEventEnabledCondition.TYPE, LivingWorldQuestsEventEnabledCondition.class,
            LivingWorldQuestsEventEnabledCondition.CODEC);
    }
}
