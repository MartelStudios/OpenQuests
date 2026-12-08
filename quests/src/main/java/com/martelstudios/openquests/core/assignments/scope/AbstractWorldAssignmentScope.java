package com.martelstudios.openquests.core.assignments.scope;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.utils.WorldNamePattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A scope sharing quests in worlds, named by its own pattern or, without one, by where its source
 * happens.
 */
public abstract class AbstractWorldAssignmentScope extends AssignmentScope {

    /**
     * Serializes the pattern every world scope may name its worlds by; concrete codecs chain from
     * this.
     */
    public static final BuilderCodec<AbstractWorldAssignmentScope> BASE_CODEC = BuilderCodec.abstractBuilder(AbstractWorldAssignmentScope.class, AssignmentScope.BASE_CODEC)
                                                                                            .append(new KeyedCodec<>("WorldNamePattern", WorldNamePattern.CODEC), (scope, pattern) -> scope.worldNamePattern = pattern, scope -> scope.worldNamePattern)
                                                                                            .documentation("Regular expression selecting eligible world names, with worlds supplied by the source when omitted.")
                                                                                            .add()
                                                                                            .documentation("Defines world selection for assignments that share quests in worlds.")
                                                                                            .build();

    @Nullable
    protected WorldNamePattern worldNamePattern;

    protected AbstractWorldAssignmentScope() {}

    protected AbstractWorldAssignmentScope(@Nullable String worldNamePattern) {
        this.worldNamePattern = WorldNamePattern.ofNullable(worldNamePattern);
    }

    @Nullable
    @Override
    public String findInconsistency(@Nonnull AssignmentSource source) {
        String error = WorldNamePattern.findError(worldNamePattern);
        if (error != null) return error;
        if (worldNamePattern == null && !source.placed()) return "a scope sharing quests in worlds needs a WorldNamePattern under a source happening in no world";
        return null;
    }
}
