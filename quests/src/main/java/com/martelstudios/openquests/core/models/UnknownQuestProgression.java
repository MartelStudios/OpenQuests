package com.martelstudios.openquests.core.models;

import com.hypixel.hytale.codec.builder.BuilderCodec;

/**
 * What a saved quest is read as when nothing registers its type, its mod being gone: enough to set
 * it aside, never registered as a type so that writing it over the real one throws.
 */
public final class UnknownQuestProgression extends AbstractQuestProgression<UnknownQuestProgression> {
    static final BuilderCodec<UnknownQuestProgression> CODEC = BuilderCodec.builder(UnknownQuestProgression.class, UnknownQuestProgression::new, BASE_CODEC)
                                                                           .documentation("Stands in for a quest whose type is not registered.")
                                                                           .build();

    private UnknownQuestProgression() {}
}
