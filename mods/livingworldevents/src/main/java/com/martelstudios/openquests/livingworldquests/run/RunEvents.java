package com.martelstudios.openquests.livingworldquests.run;

/** Delivers run offers before objective credit and isolates failures per subscriber. */
public final class RunEvents {

    private final Subscribers<RunLifecycleListener> offers = new Subscribers<>();
    private final Subscribers<RunLifecycleListener> lifecycle = new Subscribers<>();
    private final Subscribers<PlayerActionListener> actions = new Subscribers<>();
    private final Subscribers<RewardListener> rewards = new Subscribers<>();
    private final Subscribers<ForecastListener> forecasts = new Subscribers<>();

    /** Lets assignments reach players before objectives credit the same run moment. */
    public void subscribeOffers(RunLifecycleListener listener) {
        offers.add(listener);
    }

    /** Lets lifecycle features react after assignment offers have been dispatched. */
    public void subscribe(RunLifecycleListener listener) {
        lifecycle.add(listener);
    }

    /** Gives actions subscribers an independent failure boundary. */
    public void subscribe(PlayerActionListener listener) {
        actions.add(listener);
    }

    /** Gives rewards subscribers an independent failure boundary. */
    public void subscribe(RewardListener listener) {
        rewards.add(listener);
    }

    /** Gives forecasts subscribers an independent failure boundary. */
    public void subscribe(ForecastListener listener) {
        forecasts.add(listener);
    }

    /** Keeps run started handling on the publishing thread. */
    public void started(RunSnapshot moment) {
        offers.each(listener -> listener.onStarted(moment));
        lifecycle.each(listener -> listener.onStarted(moment));
    }

    /** Keeps run joined handling on the publishing thread. */
    public void joined(RunJoin moment) {
        offers.each(listener -> listener.onJoined(moment));
        lifecycle.each(listener -> listener.onJoined(moment));
    }

    /** Keeps milestone handling on the publishing thread. */
    public void step(RunStepReached moment) {
        offers.each(listener -> listener.onStep(moment));
        lifecycle.each(listener -> listener.onStep(moment));
    }

    /** Keeps run end handling on the publishing thread; {@link RunEndSettlement} orders what follows. */
    public void ended(RunOutcome moment) {
        lifecycle.each(listener -> listener.onEnded(moment));
    }

    /** Keeps action handling on the publishing thread. */
    public void action(PlayerAction moment) {
        actions.each(listener -> listener.onAction(moment));
    }

    /** Keeps payout handling on the publishing thread. */
    public void rewarded(RewardShare moment) {
        rewards.each(listener -> listener.onReward(moment));
    }

    /** Keeps forecast handling on the publishing thread. */
    public void forecastChanged(ForecastChange moment) {
        forecasts.each(listener -> listener.onForecastChange(moment));
    }
}
