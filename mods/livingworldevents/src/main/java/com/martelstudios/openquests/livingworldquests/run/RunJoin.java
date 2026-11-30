package com.martelstudios.openquests.livingworldquests.run;

import java.util.UUID;

/** Identifies the new participant for objectives that count joining. */
public record RunJoin(RunSnapshot run, UUID player) {}
