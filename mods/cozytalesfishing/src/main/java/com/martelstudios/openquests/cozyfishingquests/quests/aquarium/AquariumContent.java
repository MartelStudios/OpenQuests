package com.martelstudios.openquests.cozyfishingquests.quests.aquarium;

/** What an aquarium quest counts going into an aquarium, offered as a drop-down in the asset editor. */
public enum AquariumContent {
    Any,
    Fish,
    Decoration;

    /** Whether an item of this nature counts. */
    public boolean accepts(boolean decoration) {
        return this == Any || (this == Decoration) == decoration;
    }
}
