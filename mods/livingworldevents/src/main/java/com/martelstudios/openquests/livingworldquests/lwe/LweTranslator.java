package com.martelstudios.openquests.livingworldquests.lwe;

import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastChange;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import com.martelstudios.openquests.livingworldquests.run.PlayerAction;
import com.martelstudios.openquests.livingworldquests.run.PlayerActionKind;
import com.martelstudios.openquests.livingworldquests.run.RewardItem;
import com.martelstudios.openquests.livingworldquests.run.RewardShare;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunJoin;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot.StepKey;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import dev.noeking.livingworld.api.LweEventInfo;
import dev.noeking.livingworld.api.LweForecast;
import dev.noeking.livingworld.api.LweForecastChangedEvent;
import dev.noeking.livingworld.api.LwePlayerActionEvent;
import dev.noeking.livingworld.api.LweRewardsPaidEvent;
import dev.noeking.livingworld.api.LweRun;
import dev.noeking.livingworld.api.LweRunEndedEvent;
import dev.noeking.livingworld.api.LweRunJoinedEvent;
import dev.noeking.livingworld.api.LweRunStepEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** Keeps the external API vocabulary and data lifetimes inside the bridge boundary. */
public final class LweTranslator {

    private static final Map<String, RunStep> STEPS_BY_NAME = Map.ofEntries(
        Map.entry("site.placed", RunStep.SITE_PLACED),
        Map.entry("site.opened", RunStep.SITE_OPENED),
        Map.entry("quarry.spotted", RunStep.QUARRY_SPOTTED),
        Map.entry("wave", RunStep.WAVE),
        Map.entry("wave.survived", RunStep.WAVE_SURVIVED),
        Map.entry("waves.cleared", RunStep.WAVES_CLEARED),
        Map.entry("stage", RunStep.STAGE),
        Map.entry("captain", RunStep.CAPTAIN),
        Map.entry("cleared", RunStep.CLEARED),
        Map.entry("followers.found", RunStep.FOLLOWERS_FOUND),
        Map.entry("followers.home", RunStep.FOLLOWERS_HOME),
        Map.entry("followers.lost", RunStep.FOLLOWERS_LOST),
        Map.entry("boss.called", RunStep.BOSS_CALLED),
        Map.entry("boss.made", RunStep.BOSS_MADE),
        Map.entry("boss.dead", RunStep.BOSS_DEAD),
        Map.entry("boss.left", RunStep.BOSS_LEFT),
        Map.entry("boss.phase", RunStep.BOSS_PHASE),
        Map.entry("objective.jammed", RunStep.OBJECTIVE_JAMMED),
        Map.entry("objective.dead", RunStep.OBJECTIVE_DEAD),
        Map.entry("result", RunStep.RESULT)
    );

    private static final Map<String, RunEnding> ENDINGS_BY_NAME = Map.of(
        "SUCCESS", RunEnding.SUCCESS,
        "FAILED", RunEnding.FAILED,
        "IGNORED", RunEnding.IGNORED,
        "DAWN", RunEnding.DAWN,
        "STOPPED", RunEnding.STOPPED,
        "BROKEN", RunEnding.BROKEN
    );

    private static final Map<String, ForecastKind> FORECASTS_BY_NAME = Map.ofEntries(
        Map.entry("chance", ForecastKind.CHANCE),
        Map.entry("called", ForecastKind.CALLED),
        Map.entry("overdue", ForecastKind.OVERDUE),
        Map.entry("running", ForecastKind.RUNNING),
        Map.entry("roll", ForecastKind.ROLL),
        Map.entry("calm", ForecastKind.CALM),
        Map.entry("own_gap", ForecastKind.OWN_GAP),
        Map.entry("world_rests", ForecastKind.WORLD_RESTS),
        Map.entry("crowded", ForecastKind.CROWDED),
        Map.entry("not_by_itself", ForecastKind.NOT_BY_ITSELF),
        Map.entry("off", ForecastKind.OFF)
    );

    private static final Map<String, PlayerActionKind> ACTIONS_BY_NAME = Map.of(
        "supply.taken", PlayerActionKind.SUPPLY_TAKEN,
        "point.sealed", PlayerActionKind.POINT_SEALED,
        "objective.part.fitted", PlayerActionKind.OBJECTIVE_PART_FITTED,
        "objective.repaired", PlayerActionKind.OBJECTIVE_REPAIRED,
        "follower.found", PlayerActionKind.FOLLOWER_FOUND,
        "follower.home", PlayerActionKind.FOLLOWER_HOME
    );

    private static final Pattern NAMED_BOSS = Pattern.compile("boss\\.([^.]+)\\.(made|dead)");

    RunSnapshot run(LweRun run) {
        var steps = new HashMap<StepKey, String>();
        run.steps().forEach((name, value) -> parseStep(name).ifPresent(key -> steps.put(key, value)));
        return new RunSnapshot(run.world(), run.eventId(), run.eventName(), run.token(), run.phase(),
            run.secondsIn(), run.position(), run.participants(), steps, run.result());
    }

    RunOutcome outcome(LweRunEndedEvent event) {
        return outcome(event.run(), event.ending().name(), event.reason(), event.result(), event.stage());
    }

    RunOutcome outcome(LweRun run, String ending, String reason, @Nullable String result, int stage) {
        return new RunOutcome(run(run), known(ENDINGS_BY_NAME, ending), reason, result, stage);
    }

    RunJoin join(LweRunJoinedEvent event) {
        return new RunJoin(run(event.run()), event.player());
    }

    Optional<RunStepReached> step(LweRunStepEvent event) {
        return parseStep(event.step()).map(key ->
            new RunStepReached(run(event.run()), key.step(), key.bossId(), event.value(), event.previous()));
    }

    Optional<PlayerAction> action(LwePlayerActionEvent event) {
        return known(ACTIONS_BY_NAME, event.action()).map(kind ->
            new PlayerAction(run(event.run()), kind, event.player(), event.details()));
    }

    RewardShare reward(LweRewardsPaidEvent event) {
        var items = event.items().stream().map(item -> new RewardItem(item.itemId(), item.count())).toList();
        return new RewardShare(event.world(), event.eventId(), event.source(), event.player(), items);
    }

    EventInfo event(LweEventInfo event) {
        return new EventInfo(event.id(), event.name(), event.category(), event.enabled(), event.results());
    }

    Optional<Forecast> forecast(@Nullable LweForecast forecast) {
        if (forecast == null) return Optional.empty();

        return known(FORECASTS_BY_NAME, forecast.kind()).map(kind ->
            new Forecast(forecast.eventId(), kind, forecast.chance(), forecast.line()));
    }

    Optional<ForecastChange> forecastChange(LweForecastChangedEvent event) {
        return forecast(event.forecast()).map(current ->
            new ForecastChange(event.world(), current, forecast(event.previous()).orElse(null)));
    }

    private static Optional<StepKey> parseStep(@Nullable String name) {
        if (name == null) return Optional.empty();

        var step = STEPS_BY_NAME.get(name);
        if (step != null) return Optional.of(new StepKey(step, null));

        var namedBoss = NAMED_BOSS.matcher(name);
        if (!namedBoss.matches()) return Optional.empty();

        var bossStep = "made".equals(namedBoss.group(2)) ? RunStep.BOSS_MADE : RunStep.BOSS_DEAD;
        return Optional.of(new StepKey(bossStep, namedBoss.group(1)));
    }

    private static <T> Optional<T> known(Map<String, T> vocabulary, @Nullable String name) {
        return name == null ? Optional.empty() : Optional.ofNullable(vocabulary.get(name));
    }
}
