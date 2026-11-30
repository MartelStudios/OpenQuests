package com.martelstudios.openquests.livingworldquests.run;

import javax.annotation.Nullable;
import java.util.Optional;

/** Preserves the end of a run even when its ending is new to the bridge. */
public record RunOutcome(RunSnapshot run, Optional<RunEnding> ending, String reason, @Nullable String result, int stage) {}
