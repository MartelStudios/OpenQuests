package com.martelstudios.openquests.extension.quests.playertick;

import com.hypixel.hytale.builtin.mounts.MountedComponent;
import com.hypixel.hytale.builtin.mounts.vehicle.BoatComponent;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Where a player sits in a boat. Chairs, minecarts and animals are not boats.
 */
public enum BoatSeat {
    NONE,
    DRIVER,
    PASSENGER;

    /**
     * @param mounted what the player rides, {@code null} while on foot.
     * @return the player's seat, {@link #NONE} unless what they ride is a boat.
     */
    @Nonnull
    public static BoatSeat of(@Nullable MountedComponent mounted, @Nonnull ComponentAccessor<EntityStore> accessor) {
        if (mounted == null) return NONE;

        var boat = mounted.getMountedToEntity();
        if (boat == null || !boat.isValid()) return NONE;
        if (accessor.getComponent(boat, BoatComponent.getComponentType()) == null) return NONE;

        return mounted.isPassenger() ? PASSENGER : DRIVER;
    }
}
