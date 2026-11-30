package com.martelstudios.openquests.livingworldquests.run;

import javax.annotation.Nullable;

/** Distinguishes the lead boss step from a step for a named boss. */
public record RunStepReached(RunSnapshot run, RunStep step, @Nullable String bossId,
                             @Nullable String value, @Nullable String previous) {}
