package com.martelstudios.openquests.core.assignments.scope;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.AssignmentTargets;
import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One quest shared by every world the assignment gathers, the group named after the assignment:
 * the worlds the pattern names, or those its source happens in. Each world takes the group's
 * running quests up as it is entered, whatever the source.
 */
public class OpenQuestsWorldsAssignmentScope extends AbstractWorldAssignmentScope {

    public static final String TYPE = "Worlds";

    public static final BuilderCodec<OpenQuestsWorldsAssignmentScope> CODEC = BuilderCodec.builder(OpenQuestsWorldsAssignmentScope.class, OpenQuestsWorldsAssignmentScope::new, AbstractWorldAssignmentScope.BASE_CODEC)
                                                                                .documentation("Shares one quest instance among players across a group of eligible worlds.")
                                                                                .build();

    public OpenQuestsWorldsAssignmentScope() {}

    public OpenQuestsWorldsAssignmentScope(@Nullable String worldNamePattern) {
        super(worldNamePattern);
    }

    /**
     * @return whether that world belongs to the group the assignment gathers.
     */
    public boolean gathers(@Nonnull OpenQuestAssignment assignment, @Nonnull World world) {
        return worldNamePattern != null ? worldNamePattern.matches(world.getName()) : assignment.getSource().happensIn(world);
    }

    /**
     * The group is one holder wherever the occasion happens, so only its time tells hand-outs
     * apart: entering a second world of the group joins the quest the first one started.
     */
    @Override
    public void reach(@Nonnull OpenQuestAssignment assignment, @Nonnull Occasion occasion, @Nonnull AssignmentTargets targets) {
        boolean entersGroup = occasion.getWorld() != null && gathers(assignment, occasion.getWorld());
        targets.group(assignment.getId(), entersGroup ? occasion.getPlayerId() : null);
    }

    /**
     * The group is named after the assignment gathering it.
     */
    @Nullable
    @Override
    public String groupOf(@Nonnull OpenQuestAssignment assignment, @Nonnull World world) {
        return gathers(assignment, world) ? assignment.getId() : null;
    }
}
