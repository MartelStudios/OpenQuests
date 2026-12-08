package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.assignments.pick.AssignmentDraw;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.policy.AssignmentHistory;
import com.martelstudios.openquests.core.assignments.policy.AssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.Decision;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestOrigin;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Offers one quest of an assignment to one holder: lets the policy decide on what the holder
 * already had, then carries the decision out. The same for every kind of holder.
 */
public final class AssignmentOffer {

    /**
     * The pseudo quest id an assignment's draws are recorded under, among its quests' records:
     * the last occasion drawn and how many draws, hit or miss.
     */
    public static final String DRAWN = "*";

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    @Nonnull
    private final Consumer<List<UUID>> failLine;

    @Nonnull
    private final Clock clock;

    /**
     * @param failLine fails what a replaced hand-out had opened and still runs
     * @param clock dates each hand-out
     */
    public AssignmentOffer(@Nonnull Consumer<List<UUID>> failLine, @Nonnull Clock clock) {
        this.failLine = failLine;
        this.clock = clock;
    }

    /**
     * A replaced line fails only once the new quest is out, so a refused hand-out leaves it be. A
     * hand-out another server wrote first is decided once more, on what it wrote.
     *
     * @param occasion the key of the occasion, as that holder tells hand-outs apart
     * @param lasting whether the occasion lasts, as a period or an event does, reaching the holder again
     * @return whether the holder now has this occasion handed out, by this call or an earlier one.
     */
    public boolean offer(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        for (int attempt = 0; ; attempt++) {
            Boolean outcome = tryOffer(assignment, asset, holder, occasion, lasting);
            if (outcome != null) return outcome;
            if (attempt > 0 || !holder.refresh()) return false;
        }
    }

    /**
     * For an assignment that draws: rolls its chance once, then picks, among the quests the policy,
     * {@code Max} and the constraints let through. A draw, hit or miss, settles the occasion as a
     * hand-out does; nothing eligible draws nothing and writes nothing.
     *
     * @param assets the loaded quests the assignment lists, in its order
     * @return whether the holder now has this occasion drawn, by this call or an earlier one.
     */
    public boolean offerDrawn(@Nonnull OpenQuestAssignment assignment, @Nonnull List<OpenQuestAsset> assets, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        for (int attempt = 0; ; attempt++) {
            Boolean outcome = tryDraw(assignment, assets, holder, occasion, lasting);
            if (outcome != null) return outcome;
            if (attempt > 0 || !holder.refresh()) return false;
        }
    }

    /**
     * @return the outcome of the offer, {@code null} for a hand-out refused, which may be decided
     * once more.
     */
    @Nullable
    private Boolean tryOffer(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        String assignmentId = assignment.getId();
        String questAssetId = asset.getId();

        AssignmentRecord record = holder.getRecord(assignmentId, questAssetId);
        AssignmentHistory history = new AssignmentHistory(record, occasion, lasting, () -> readLine(holder, assignmentId, questAssetId, occasion));

        Decision decision = assignment.getPolicy().decide(history);
        if (decision == Decision.SKIP) return history.isHandedAlready();

        // Read before the new quest is out, which would otherwise count as part of the line
        List<UUID> replaced = decision == Decision.REPLACE ? history.getRunningLine() : List.of();

        if (!handOut(assignment, asset, holder, record, occasion)) return null;

        if (!replaced.isEmpty()) failLine.accept(replaced);
        return true;
    }

    /**
     * The draw record is claimed first: once it is written the draw is spent, so a quest refused
     * afterwards is not drawn again.
     *
     * @return the outcome of the draw, {@code null} for a draw record another server wrote first.
     */
    @Nullable
    private Boolean tryDraw(@Nonnull OpenQuestAssignment assignment, @Nonnull List<OpenQuestAsset> assets, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        String assignmentId = assignment.getId();
        AssignmentPolicy policy = assignment.getPolicy();
        AssignmentPick pick = assignment.getPick();
        AssignmentRecord drawn = holder.getRecord(assignmentId, DRAWN);

        // shortcut: the draw record keeps the last occasion only, so a miss in a world entered before may be drawn again there; keep every occasion drawn if authors rely on it
        if ((lasting || policy.getPerOccasion() == PerOccasion.ONCE) && drawn != null && occasion.equals(drawn.getOccasion())) return true;

        // By quest id, in the assignment's order: the line each hand-out replaces
        Map<String, List<UUID>> eligible = new LinkedHashMap<>();
        Map<String, OpenQuestAsset> byId = new HashMap<>();
        if (pick.drawsOne()) {
            AssignmentHistory history = new AssignmentHistory(drawn, occasion, lasting, () -> readLine(holder, assignmentId, null, occasion));
            Decision decision = policy.decideOccasion(history);
            if (decision == Decision.SKIP) return history.isHandedAlready();

            List<UUID> line = decision == Decision.REPLACE ? history.getRunningLine() : List.of();
            for (OpenQuestAsset asset : assets) {
                if (policy.isCapped(holder.getRecord(assignmentId, asset.getId())) || !holder.isEligible(asset)) continue;
                eligible.put(asset.getId(), line);
                byId.put(asset.getId(), asset);
            }
        } else {
            for (OpenQuestAsset asset : assets) {
                String questAssetId = asset.getId();
                AssignmentHistory history = new AssignmentHistory(holder.getRecord(assignmentId, questAssetId), occasion, lasting, () -> readLine(holder, assignmentId, questAssetId, occasion));
                Decision decision = policy.decide(history);
                if (decision == Decision.SKIP || !holder.isEligible(asset)) continue;

                eligible.put(questAssetId, decision == Decision.REPLACE ? history.getRunningLine() : List.of());
                byId.put(questAssetId, asset);
            }
        }
        if (eligible.isEmpty()) return false;

        AssignmentDraw draw = AssignmentDraw.seeded(assignmentId, holder.getKey(), occasion, drawn == null ? 0 : drawn.getCount());
        List<String> handed;
        if (!draw.hits(assignment.getChance())) handed = List.of();
        else if (pick.drawsOne()) handed = draw.pick(List.copyOf(eligible.keySet()), pick).map(List::of).orElse(List.of());
        else handed = List.copyOf(eligible.keySet());

        if (!holder.writeRecord(assignmentId, DRAWN, drawn, AssignmentRecord.next(drawn, occasion, clock.instant()))) return null;

        for (String questAssetId : handed) {
            if (!handOut(assignment, byId.get(questAssetId), holder, holder.getRecord(assignmentId, questAssetId), occasion)) {
                LOGGER.atWarning().log("Assignment %s drew %s for %s, which was refused as it was handed out", assignmentId, questAssetId, holder.getKey());
                continue;
            }
            List<UUID> replaced = eligible.get(questAssetId);
            if (!replaced.isEmpty()) failLine.accept(replaced);
        }
        return true;
    }

    private boolean handOut(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nullable AssignmentRecord record, @Nonnull String occasion) {
        String assignmentId = assignment.getId();
        String questAssetId = asset.getId();

        AbstractQuestProgression<?> quest = asset.builder().origin(new QuestOrigin(assignmentId, questAssetId, occasion)).build();
        return holder.handOut(quest, assignmentId, questAssetId, record, AssignmentRecord.next(record, occasion, clock.instant()));
    }

    /**
     * Everything one occasion opened carries its origin down the chain, so the line is found on
     * the holder's quests without following any chain.
     *
     * @param questAssetId the quest whose line it is, {@code null} for every quest of the assignment
     */
    @Nonnull
    private static AssignmentHistory.Line readLine(@Nonnull AssignmentHolder holder, @Nonnull String assignmentId, @Nullable String questAssetId, @Nonnull String occasion) {
        boolean openedOnOccasion = false;
        List<UUID> running = new ArrayList<>();

        for (AbstractQuestProgression<?> held : holder.getQuests()) {
            QuestOrigin origin = held.getOrigin();
            if (origin == null) continue;
            if (questAssetId == null ? !assignmentId.equals(origin.getAssignmentId()) : !origin.isLineOf(assignmentId, questAssetId)) continue;

            if (occasion.equals(origin.getOccasion())) openedOnOccasion = true;
            if (holder.isRunning(held)) running.add(held.getId());
        }
        return new AssignmentHistory.Line(openedOnOccasion, running);
    }
}
