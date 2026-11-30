package com.martelstudios.openquests.livingworldquests.validation;

import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.LoadAssetEvent;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.livingworldquests.assignments.LivingWorldQuestsForecastChangedTrigger;
import com.martelstudios.openquests.livingworldquests.assignments.LivingWorldQuestsRunStartedTrigger;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.quests.LivingWorldQuestsQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.runended.LivingWorldQuestsRunEndedQuestAsset;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Reports invalid catalog references together so an author can fix a file in one pass. */
public final class LweReferenceValidator {

    private final LweSource source;
    private final HytaleLogger logger;
    private final AtomicBoolean checked = new AtomicBoolean();

    /** Keeps catalog validation usable with either the live adapter or a test source. */
    public LweReferenceValidator(LweSource source, HytaleLogger logger) {
        this.source = source;
        this.logger = logger;
    }

    /** Waits for quest and assignment assets to load before reviewing their references. */
    public void register(IEventRegistry events) {
        events.registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, event -> validateWhenReady());
    }

    /** Provides a second opportunity at start if the API was absent during asset loading. */
    public void validateWhenReady() {
        if (!source.ready() || !checked.compareAndSet(false, true)) return;

        var check = new LweReferenceCheck(source.events());
        Map<String, Set<String>> byFile = new LinkedHashMap<>();
        var quests = OpenQuestAsset.getAssetMap();
        for (var asset : quests.getAssetMap().values()) {
            if (!(asset instanceof LivingWorldQuestsQuestAsset quest)) continue;

            var results = quest instanceof LivingWorldQuestsRunEndedQuestAsset ended
                ? List.of(ended.getResults()) : List.<String>of();
            collect(byFile, quests.getPath(quest.getId()), quest.getId(), check.problems(quest.getEvent(), results));
        }

        var assignments = OpenQuestAssignment.getAssetMap();
        for (var asset : assignments.getAssetMap().values()) {
            if (asset.getTrigger() instanceof LivingWorldQuestsRunStartedTrigger trigger) {
                collect(byFile, assignments.getPath(asset.getId()), asset.getId(), check.problems(trigger.getEvent(), List.of()));
            } else if (asset.getTrigger() instanceof LivingWorldQuestsForecastChangedTrigger trigger) {
                collect(byFile, assignments.getPath(asset.getId()), asset.getId(), check.problems(trigger.getEvent(), List.of()));
            }
        }

        byFile.forEach((file, problems) ->
            logger.atWarning().log("Living World Events references in '%s': %s", file, String.join(", ", problems)));
    }

    private static void collect(Map<String, Set<String>> byFile, @Nullable Path path, String asset, List<String> problems) {
        if (problems.isEmpty()) return;

        String file = path == null ? asset : path.toString();
        byFile.computeIfAbsent(file, ignored -> new LinkedHashSet<>()).addAll(problems);
    }
}
