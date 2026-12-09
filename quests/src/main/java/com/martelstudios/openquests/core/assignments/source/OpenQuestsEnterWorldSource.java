package com.martelstudios.openquests.core.assignments.source;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.utils.WorldNamePattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * As a player enters a world whose whole name matches the pattern, connecting into it included.
 * Without a pattern, every world counts.
 */
public class OpenQuestsEnterWorldSource extends AssignmentSource {

    public static final String TYPE = "EnterWorld";

    public static final BuilderCodec<OpenQuestsEnterWorldSource> CODEC = BuilderCodec.builder(OpenQuestsEnterWorldSource.class, OpenQuestsEnterWorldSource::new, AssignmentSource.BASE_CODEC)
                                                                            .append(new KeyedCodec<>("WorldNamePattern", WorldNamePattern.CODEC), (source, pattern) -> source.worldNamePattern = pattern, source -> source.worldNamePattern)
                                                                            .documentation("Regular expression matched against the entire world name, accepting any world when omitted.")
                                                                            .add()
                                                                            .documentation("Offers quests when a player enters a matching world.")
                                                                            .build();

    @Nullable
    protected WorldNamePattern worldNamePattern;

    public OpenQuestsEnterWorldSource() {}

    public OpenQuestsEnterWorldSource(@Nullable String worldNamePattern) {
        this.worldNamePattern = WorldNamePattern.ofNullable(worldNamePattern);
    }

    /**
     * @return whether entering a world of that name counts.
     */
    public boolean matches(@Nonnull String worldName) {
        return worldNamePattern == null || worldNamePattern.matches(worldName);
    }

    /** An entry is over once the player is in. */
    @Override
    public boolean instant() {
        return true;
    }

    /** The world entered is where the quest is shared. */
    @Override
    public boolean placed() {
        return true;
    }

    /** A scope naming no worlds gathers those this source matches. */
    @Override
    public boolean happensIn(@Nonnull World world) {
        return matches(world.getName());
    }

    /** Refuses a malformed pattern as the assignment loads. */
    @Nullable
    @Override
    public String findInconsistency() {
        return WorldNamePattern.findError(worldNamePattern);
    }
}
