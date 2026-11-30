package com.martelstudios.openquests.livingworldquests.run;

/** Keeps rewards separate from run lifecycle subscriptions. */
@FunctionalInterface
public interface RewardListener {

    /** Reacts on the event thread while the translated data is current. */
    void onReward(RewardShare moment);
}
