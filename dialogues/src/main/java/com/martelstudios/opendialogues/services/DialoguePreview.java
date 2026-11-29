package com.martelstudios.opendialogues.services;

import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.characters.OpenDialogueCharacterAsset;
import com.martelstudios.opendialogues.characters.traits.CharacterTrait;
import com.martelstudios.opendialogues.conditions.ConditionContext;
import com.martelstudios.opendialogues.dialogues.OpenDialogueAsset;
import com.martelstudios.opendialogues.dialogues.OpenDialoguesResponse;
import com.martelstudios.opendialogues.dialogues.traits.OpenDialoguesDialogueTrait;
import com.martelstudios.opendialogues.history.DialogueHistory;
import com.martelstudios.opendialogues.routers.OpenDialogueRouterAsset;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import com.martelstudios.opendialogues.sessions.DialogueSource;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Replays the conversation pressing F on an NPC would start, without showing it, to tell whether
 * one of its answers would run a wanted action. Reads the history only, so call it where that may be read.
 */
public class DialoguePreview {

    @Nonnull
    private final DialogueResolver resolver;

    @Nonnull
    private final Function<String, OpenDialogueCharacterAsset> characters;

    /**
     * @param characters finds a loaded character by id, {@code null} for none.
     */
    public DialoguePreview(@Nonnull DialogueResolver resolver, @Nonnull Function<String, OpenDialogueCharacterAsset> characters) {
        this.resolver = resolver;
        this.characters = characters;
    }

    /**
     * Follows every answer the player would see and every dialogue an answer opens, as the history
     * would stand by then, so routers pick what a real conversation would.
     *
     * @param context the player, judged for a conversation with the NPC its source names.
     * @return whether an answer of that conversation runs an action the predicate accepts.
     */
    public boolean offers(@Nonnull ConditionContext context, @Nonnull Predicate<DialogueAction> wanted) {
        DialogueSource source = context.source();
        OpenDialoguesTarget entry = source == null ? null : entry(characters.apply(source.character()));
        OpenDialogueAsset dialogue = entry == null ? null : resolver.resolve(entry, context);
        return dialogue != null && offers(dialogue, context, source, wanted, new HashSet<>(), 0);
    }

    /**
     * Walks every route and answer whatever their conditions, so a character that can never offer
     * the action is skipped without judging anything.
     *
     * @return whether some conversation with the character could run an action the predicate accepts.
     */
    public boolean mayOffer(@Nonnull String characterId, @Nonnull Predicate<DialogueAction> wanted) {
        OpenDialoguesTarget entry = entry(characters.apply(characterId));
        if (entry == null) return false;
        Set<String> seen = new HashSet<>();
        Deque<OpenDialoguesTarget> next = new ArrayDeque<>(List.of(entry));
        while (!next.isEmpty()) {
            OpenDialoguesTarget target = next.pop();
            if (target.getRouter() != null && seen.add("Router:" + target.getRouter())) {
                OpenDialogueRouterAsset router = resolver.router(target.getRouter());
                if (router != null) next.addAll(router.getSelector().targets());
            }
            OpenDialogueAsset dialogue = target.getDialogue() != null && seen.add("Dialogue:" + target.getDialogue()) ? resolver.dialogue(target.getDialogue()) : null;
            if (dialogue == null) continue;
            for (OpenDialoguesResponse response : dialogue.getResponses()) {
                for (DialogueAction action : response.getActions()) {
                    if (wanted.test(action)) return true;
                    if (action.opens() != null) next.add(action.opens());
                }
            }
        }
        return false;
    }

    /**
     * The first trait taking F answers it, as {@code CharacterService.use} asks them in order.
     *
     * @return what pressing F on the character opens, {@code null} when it opens no dialogue.
     */
    @Nullable
    private static OpenDialoguesTarget entry(@Nullable OpenDialogueCharacterAsset character) {
        if (character == null) return null;
        for (CharacterTrait trait : character.getTraits()) {
            if (trait.consumesUse()) return trait instanceof OpenDialoguesDialogueTrait dialogue ? dialogue.getDialogue() : null;
        }
        return null;
    }

    private boolean offers(@Nonnull OpenDialogueAsset dialogue, @Nonnull ConditionContext context, @Nonnull DialogueSource source, @Nonnull Predicate<DialogueAction> wanted, @Nonnull Set<String> visited, int depth) {
        if (depth > DialogueResolver.MAX_DEPTH || !visited.add(dialogue.getId())) return false;
        for (OpenDialoguesResponse response : dialogue.visibleResponses(context)) {
            for (DialogueAction action : response.getActions()) {
                if (wanted.test(action)) return true;
                OpenDialoguesTarget opens = action.opens();
                if (opens == null) continue;
                ConditionContext next = answered(context, source, dialogue, response);
                OpenDialogueAsset opened = resolver.resolve(opens, next);
                if (opened != null && offers(opened, next, source, wanted, visited, depth + 1)) return true;
            }
        }
        return false;
    }

    /**
     * The history as the next dialogue would find it: this one counted open and the answer picked,
     * both recorded before an answer's actions run. Only a copy changes.
     */
    @Nonnull
    private static ConditionContext answered(@Nonnull ConditionContext context, @Nonnull DialogueSource source, @Nonnull OpenDialogueAsset dialogue, @Nonnull OpenDialoguesResponse response) {
        DialogueHistory history = (DialogueHistory) context.history().clone();
        Instant now = Instant.now();
        history.recordOpened(source.character(), source.npc(), dialogue.getId(), now);
        history.recordAnswer(source.character(), source.npc(), dialogue.getId(), dialogue.answerKey(response), now);
        return new ConditionContext(context.player(), context.entity(), context.store(), history, source);
    }
}
