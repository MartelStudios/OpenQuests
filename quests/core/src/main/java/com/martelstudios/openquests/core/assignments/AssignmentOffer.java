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
import com.martelstudios.openquests.core.models.QuestGiver;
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
     * @return what this call handed out; a lasting occasion handed out earlier reports
     * {@link AssignmentResult#HANDED_OUT}, which settles it, an instant one nothing eligible.
     */
    @Nonnull
    public AssignmentResult offer(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        return offer(assignment, asset, holder, occasion, lasting, null, null);
    }

    /**
     * @param chain the chain the quest carries on, {@code null} for a quest opening its own line
     * @param giver who hands a quest opening its own line out, {@code null} for nobody in particular
     * @see #offer(OpenQuestAssignment, OpenQuestAsset, AssignmentHolder, String, boolean)
     */
    @Nonnull
    public AssignmentResult offer(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting, @Nullable Chain chain, @Nullable QuestGiver giver) {
        for (int attempt = 0; ; attempt++) {
            AssignmentResult outcome = tryOffer(assignment, asset, holder, occasion, lasting, chain, giver, false);
            if (outcome != null) return outcome;
            if (attempt > 0 || !holder.refresh()) return AssignmentResult.NOTHING_ELIGIBLE;
        }
    }

    /**
     * For an assignment that draws: rolls its chance once, then picks, among the quests the policy,
     * {@code Max} and the constraints let through. A draw, hit or miss, settles the occasion as a
     * hand-out does; nothing eligible draws nothing and writes nothing.
     *
     * @param assets the loaded quests the assignment lists, in its order
     * @return what this call drew; a lasting occasion drawn earlier reports
     * {@link AssignmentResult#HANDED_OUT}, which settles it, an instant one nothing eligible.
     */
    @Nonnull
    public AssignmentResult offerDrawn(@Nonnull OpenQuestAssignment assignment, @Nonnull List<OpenQuestAsset> assets, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        return offerDrawn(assignment, assets, holder, occasion, lasting, null, null);
    }

    /**
     * @param chain the chain the quest drawn carries on, {@code null} for a quest opening its own line
     * @param giver who hands a quest opening its own line out, {@code null} for nobody in particular
     * @see #offerDrawn(OpenQuestAssignment, List, AssignmentHolder, String, boolean)
     */
    @Nonnull
    public AssignmentResult offerDrawn(@Nonnull OpenQuestAssignment assignment, @Nonnull List<OpenQuestAsset> assets, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting, @Nullable Chain chain, @Nullable QuestGiver giver) {
        for (int attempt = 0; ; attempt++) {
            AssignmentResult outcome = tryDraw(assignment, assets, holder, occasion, lasting, chain, giver, false);
            if (outcome != null) return outcome;
            if (attempt > 0 || !holder.refresh()) return AssignmentResult.NOTHING_ELIGIBLE;
        }
    }

    /**
     * Decides as {@link #offer} would, writing and handing out nothing, so a caller can tell what
     * the next use hands out. A quest the holder's constraints refuse previews nothing eligible.
     */
    @Nonnull
    public AssignmentResult preview(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        return tryOffer(assignment, asset, holder, occasion, lasting, null, null, true);
    }

    /**
     * Rolls the same seeded draw as {@link #offerDrawn} would, writing and handing out nothing:
     * the quest it names is the one the next use hands out.
     */
    @Nonnull
    public AssignmentResult previewDrawn(@Nonnull OpenQuestAssignment assignment, @Nonnull List<OpenQuestAsset> assets, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting) {
        return tryDraw(assignment, assets, holder, occasion, lasting, null, null, true);
    }

    /**
     * @param preview whether to stop once decided, writing nothing
     * @return the outcome of the offer, {@code null} for a hand-out refused, which may be decided
     * once more; never {@code null} for a preview.
     */
    @Nullable
    private AssignmentResult tryOffer(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting, @Nullable Chain chain, @Nullable QuestGiver giver, boolean preview) {
        String assignmentId = assignment.getId();
        String questAssetId = asset.getId();

        AssignmentRecord record = holder.getRecord(assignmentId, questAssetId);
        AssignmentHistory history = new AssignmentHistory(record, occasion, lasting, () -> readLine(holder, assignment, questAssetId, occasion));

        Decision decision = assignment.getPolicy().decide(history);
        if (decision == Decision.SKIP) return settled(lasting, history.isHandedAlready());
        if (preview) return holder.isEligible(asset) ? AssignmentResult.HANDED_OUT : AssignmentResult.NOTHING_ELIGIBLE;

        // Read before the new quest is out, which would otherwise count as part of the line
        List<UUID> replaced = decision == Decision.REPLACE ? history.getRunningLine() : List.of();

        if (!handOut(assignment, asset, holder, record, occasion, chain, giver)) return null;

        if (!replaced.isEmpty()) failLine.accept(replaced);
        return AssignmentResult.HANDED_OUT;
    }

    /**
     * Only a lasting occasion comes back while it runs, so only there is an earlier hand-out
     * worth reporting, for the caller to settle it.
     */
    @Nonnull
    private static AssignmentResult settled(boolean lasting, boolean handedAlready) {
        return lasting && handedAlready ? AssignmentResult.HANDED_OUT : AssignmentResult.NOTHING_ELIGIBLE;
    }

    /**
     * The draw record is claimed first: once it is written the draw is spent, so a quest refused
     * afterwards is not drawn again.
     *
     * @return the outcome of the draw, {@code null} for a draw record another server wrote first.
     */
    @Nullable
    private AssignmentResult tryDraw(@Nonnull OpenQuestAssignment assignment, @Nonnull List<OpenQuestAsset> assets, @Nonnull AssignmentHolder holder, @Nonnull String occasion, boolean lasting, @Nullable Chain chain, @Nullable QuestGiver giver, boolean preview) {
        String assignmentId = assignment.getId();
        AssignmentPolicy policy = assignment.getPolicy();
        AssignmentPick pick = assignment.getPick();
        AssignmentRecord drawn = holder.getRecord(assignmentId, DRAWN);

        // shortcut: the draw record keeps the last occasion only, so a miss in a world entered before may be drawn again there; keep every occasion drawn if authors rely on it
        if ((lasting || policy.getPerOccasion() == PerOccasion.ONCE) && drawn != null && occasion.equals(drawn.getOccasion())) return settled(lasting, true);

        // By quest id, in the assignment's order: the line each hand-out replaces
        Map<String, List<UUID>> eligible = new LinkedHashMap<>();
        Map<String, OpenQuestAsset> byId = new HashMap<>();
        if (pick.drawsOne()) {
            AssignmentHistory history = new AssignmentHistory(drawn, occasion, lasting, () -> readLine(holder, assignment, null, occasion));
            Decision decision = policy.decideOccasion(history);
            if (decision == Decision.SKIP) return settled(lasting, history.isHandedAlready());

            List<UUID> line = decision == Decision.REPLACE ? history.getRunningLine() : List.of();
            for (OpenQuestAsset asset : assets) {
                if (policy.isCapped(holder.getRecord(assignmentId, asset.getId())) || !holder.isEligible(asset)) continue;
                eligible.put(asset.getId(), line);
                byId.put(asset.getId(), asset);
            }
        } else {
            for (OpenQuestAsset asset : assets) {
                String questAssetId = asset.getId();
                AssignmentHistory history = new AssignmentHistory(holder.getRecord(assignmentId, questAssetId), occasion, lasting, () -> readLine(holder, assignment, questAssetId, occasion));
                Decision decision = policy.decide(history);
                if (decision == Decision.SKIP || !holder.isEligible(asset)) continue;

                eligible.put(questAssetId, decision == Decision.REPLACE ? history.getRunningLine() : List.of());
                byId.put(questAssetId, asset);
            }
        }
        if (eligible.isEmpty()) return AssignmentResult.NOTHING_ELIGIBLE;

        AssignmentDraw draw = AssignmentDraw.seeded(assignmentId, holder.getKey(), occasion, drawn == null ? 0 : drawn.getCount());
        List<String> handed;
        if (!draw.hits(assignment.getChance())) handed = List.of();
        else if (pick.drawsOne()) handed = draw.pick(List.copyOf(eligible.keySet()), pick).map(List::of).orElse(List.of());
        else handed = List.copyOf(eligible.keySet());
        if (preview) return handed.isEmpty() ? AssignmentResult.MISSED : AssignmentResult.HANDED_OUT;

        if (!holder.writeRecord(assignmentId, DRAWN, drawn, AssignmentRecord.next(drawn, occasion, clock.instant()))) return null;

        // A drawn quest refused as it is handed out still spent the draw, as a miss does
        AssignmentResult result = AssignmentResult.MISSED;
        for (String questAssetId : handed) {
            if (!handOut(assignment, byId.get(questAssetId), holder, holder.getRecord(assignmentId, questAssetId), occasion, chain, giver)) {
                LOGGER.atWarning().log("Assignment %s drew %s for %s, which was refused as it was handed out", assignmentId, questAssetId, holder.getKey());
                continue;
            }
            result = AssignmentResult.HANDED_OUT;
            List<UUID> replaced = eligible.get(questAssetId);
            if (!replaced.isEmpty()) failLine.accept(replaced);
        }
        return result;
    }

    private boolean handOut(@Nonnull OpenQuestAssignment assignment, @Nonnull OpenQuestAsset asset, @Nonnull AssignmentHolder holder, @Nullable AssignmentRecord record, @Nonnull String occasion, @Nullable Chain chain, @Nullable QuestGiver giver) {
        String assignmentId = assignment.getId();
        String questAssetId = asset.getId();

        AbstractQuestProgression<?> quest = chain == null
            ? asset.builder().origin(new QuestOrigin(assignmentId, questAssetId, occasion)).giver(giver).build()
            : chain.followUp(asset);
        return holder.handOut(quest, assignmentId, questAssetId, record, AssignmentRecord.next(record, occasion, clock.instant()));
    }

    /**
     * Everything one occasion opened carries its origin down the chain, so the line is found on
     * the holder's quests without following any chain. A follow-up carries the origin of the chain
     * it continues, so it is told by the quest it follows instead.
     *
     * @param questAssetId the quest whose line it is, {@code null} for every quest of the assignment
     */
    @Nonnull
    private static AssignmentHistory.Line readLine(@Nonnull AssignmentHolder holder, @Nonnull OpenQuestAssignment assignment, @Nullable String questAssetId, @Nonnull String occasion) {
        String assignmentId = assignment.getId();
        boolean openedOnOccasion = false;
        List<UUID> running = new ArrayList<>();

        for (AbstractQuestProgression<?> held : holder.getQuests()) {
            if (held.getGrantedBy() != null && occasion.equals(Occasion.AFTER + held.getGrantedBy()) && isHandedBy(held, assignment, questAssetId)) {
                openedOnOccasion = true;
                continue;
            }

            QuestOrigin origin = held.getOrigin();
            if (origin == null) continue;
            if (questAssetId == null ? !assignmentId.equals(origin.getAssignmentId()) : !origin.isLineOf(assignmentId, questAssetId)) continue;

            if (occasion.equals(origin.getOccasion())) openedOnOccasion = true;
            if (holder.isRunning(held)) running.add(held.getId());
        }
        return new AssignmentHistory.Line(openedOnOccasion, running);
    }

    /**
     * @param questAssetId the quest asked about, {@code null} for any the assignment lists
     */
    private static boolean isHandedBy(@Nonnull AbstractQuestProgression<?> quest, @Nonnull OpenQuestAssignment assignment, @Nullable String questAssetId) {
        OpenQuestAsset asset = quest.getAsset();
        if (asset == null) return false;

        return questAssetId == null ? List.of(assignment.getQuestAssetIds()).contains(asset.getId()) : questAssetId.equals(asset.getId());
    }

    /**
     * The chain a follow-up carries on.
     *
     * @param parent the quest the occasion follows, which grants the follow-up
     * @param head the outermost group of that quest, whose origin and giver the follow-up takes
     */
    public record Chain(@Nonnull AbstractQuestProgression<?> parent, @Nonnull AbstractQuestProgression<?> head) {

        /**
         * Told where it came from before it is registered: part of the line the head's occasion
         * opened and its NPC handed out, so that line's {@code Wait} and {@code Replace} see it.
         */
        @Nonnull
        public AbstractQuestProgression<?> followUp(@Nonnull OpenQuestAsset asset) {
            return asset.builder().grantedBy(parent.getId()).origin(head.getOrigin()).giver(head.getGiver()).build();
        }
    }
}
