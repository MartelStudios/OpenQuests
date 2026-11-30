package com.martelstudios.openquests.livingworldquests.run;

/** Keeps actions separate from run lifecycle subscriptions. */
@FunctionalInterface
public interface PlayerActionListener {

    /** Reacts on the event thread while the translated data is current. */
    void onAction(PlayerAction moment);
}
