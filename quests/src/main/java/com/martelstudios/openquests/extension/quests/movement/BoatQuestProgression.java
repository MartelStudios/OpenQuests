package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.protocol.MovementStates;
import com.martelstudios.openquests.extension.quests.playertick.BoatSeat;

import javax.annotation.Nonnull;

/**
 * Runtime state shared by the quests counted aboard a boat. Subtypes only say from which seat.
 *
 * @param <Q> the concrete quest type extending this class
 */
public abstract class BoatQuestProgression<Q extends BoatQuestProgression<Q>> extends TravelQuestProgression<Q> {

    /**
     * @return whether a player in this seat moves the quest forward.
     */
    protected abstract boolean countsFrom(@Nonnull BoatSeat seat);

    /**
     * The seat alone decides: nobody aboard a boat moves at a pace of their own.
     */
    @Override
    protected boolean isAtPace(@Nonnull MovementStates states) {
        return false;
    }

    @Override
    protected double advance(@Nonnull MovementStates states, double metres, double seconds, @Nonnull BoatSeat seat) {
        return countsFrom(seat) ? getAsset().getMeasure().of(metres, seconds) : 0;
    }
}
