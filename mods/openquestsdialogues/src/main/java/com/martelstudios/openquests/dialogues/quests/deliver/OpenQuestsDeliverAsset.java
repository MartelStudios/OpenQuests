package com.martelstudios.openquests.dialogues.quests.deliver;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.opendialogues.routers.OpenDialoguesTarget;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.targets.QuestTarget;
import com.martelstudios.openquests.dialogues.givers.TargetMode;
import com.martelstudios.openquests.core.targets.TargetedQuest;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Bring items to an NPC character, in one go or several. F on the character shows a delivery
 * screen before its normal behaviour while the player carries something still missing.
 */
public class OpenQuestsDeliverAsset extends QuantityQuestAsset implements TargetedQuest {

    /**
     * One requested item and how many of it.
     */
    public static class OpenQuestsDeliverItem {

        public static final BuilderCodec<OpenQuestsDeliverItem> CODEC = BuilderCodec.builder(OpenQuestsDeliverItem.class, OpenQuestsDeliverItem::new)
                                                                           .append(new KeyedCodec<>("Item", OpenQuestsItemFilter.CODEC, true), (item, filter) -> item.item = filter, item -> item.item)
                                                                           .addValidator(Validators.nonNull())
                                                                           .documentation("Criteria for inventory items that can satisfy this delivery requirement.")
                                                                           .add()
                                                                           .append(new KeyedCodec<>("Quantity", Codec.INTEGER, true), (item, quantity) -> item.quantity = quantity, item -> item.quantity)
                                                                           .addValidator(Validators.min(1))
                                                                           .documentation("Number of matching items to deliver, defaulting to 1.")
                                                                           .add()
                                                                           .documentation("Defines which items to deliver and how many.")
                                                                           .build();

        protected OpenQuestsItemFilter item;

        protected int quantity = 1;

        protected OpenQuestsDeliverItem() {}

        /**
         * @return which items count towards this entry.
         */
        public OpenQuestsItemFilter getItem() {
            return item;
        }

        /**
         * @return how many the character wants, at least 1.
         */
        public int getQuantity() {
            return quantity;
        }
    }

    public static final BuilderCodec<OpenQuestsDeliverAsset> CODEC =
        BuilderCodec.builder(OpenQuestsDeliverAsset.class, OpenQuestsDeliverAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("Character", Codec.STRING), (asset, character) -> asset.character = character, asset -> asset.character)
                    .documentation("ID of the character the items go to, required with Target Character.")
                    .add()
                    .append(new KeyedCodec<>("Target", new EnumCodec<>(TargetMode.class)), (asset, target) -> asset.target = target, asset -> asset.target)
                    .documentation(TargetMode.DOCUMENTATION)
                    .add()
                    .append(new KeyedCodec<>("Items", new ArrayCodec<>(OpenQuestsDeliverItem.CODEC, OpenQuestsDeliverItem[]::new), true), (asset, items) -> asset.items = items, asset -> asset.items)
                    .addValidator(Validators.nonEmptyArray())
                    .documentation("Item requirements the player must fulfill to complete the delivery.")
                    .add()
                    .append(new KeyedCodec<>("Dialogue", OpenDialoguesTarget.CODEC), (asset, dialogue) -> asset.dialogue = dialogue, asset -> asset.dialogue)
                    .documentation("Dialogue or router opened for the handoff, with a generated delivery screen by default.")
                    .add()
                    .append(new KeyedCodec<>("Take", Codec.BOOLEAN), (asset, take) -> asset.take = take, asset -> asset.take)
                    .documentation("Whether delivered items leave the inventory, true by default; false only shows them.")
                    .add()
                    .append(new KeyedCodec<>("Partial", Codec.BOOLEAN), (asset, partial) -> asset.partial = partial, asset -> asset.partial)
                    .documentation("Whether items may be handed over a few at a time, true by default; false hands everything at once or nothing.")
                    .add()
                    .validator((asset, results) -> {
                        if (asset.target == TargetMode.Character && asset.character == null) results.fail("Character is required with Target Character");
                    })
                    .documentation("Defines a quest to bring items to an OpenDialogues NPC picked by Target.")
                    .build();

    @Nullable
    protected String character;

    @Nonnull
    protected TargetMode target = TargetMode.Character;

    protected OpenQuestsDeliverItem[] items = new OpenQuestsDeliverItem[0];

    /**
     * The author's delivery dialogue or router, {@code null} for a generated screen.
     */
    @Nullable
    protected OpenDialoguesTarget dialogue;

    protected boolean take = true;

    protected boolean partial = true;

    OpenQuestsDeliverAsset() {}

    /**
     * @return whether delivered items leave the inventory, false for a quest that only shows them.
     */
    public boolean isTake() {
        return take;
    }

    /**
     * @return whether items may be handed over a few at a time, false for all at once or nothing.
     */
    public boolean isPartial() {
        return partial;
    }

    @Override
    public QuantityQuestProgression.Builder<DeliverQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new DeliverQuestProgression(), getId());
    }

    /**
     * The tracker counts units over every item, so its target is their sum.
     */
    @Override
    public int getTargetQuantity() {
        int total = 0;
        for (OpenQuestsDeliverItem item : items) total += item.quantity;
        return total;
    }

    /**
     * @return the id of the fixed character the items go to, {@code null} for a quest aimed at its giver.
     */
    @Nullable
    public String getCharacter() {
        return target == TargetMode.Character ? character : null;
    }

    /**
     * @return whom the quest aims at.
     */
    @Nonnull
    public TargetMode getTargetMode() {
        return target;
    }

    @Nullable
    @Override
    public QuestTarget target() {
        return getCharacter() == null ? null : new QuestTarget.Character(character);
    }

    @Nullable
    @Override
    public QuestTarget target(@Nonnull AbstractQuestProgression<?> quest) {
        return target.resolve(character, quest);
    }

    /**
     * @return the requested items, in the order their counts are kept.
     */
    @Nonnull
    public OpenQuestsDeliverItem[] getItems() {
        return items;
    }

    /**
     * @return the author's delivery dialogue or router, {@code null} for the generated screen.
     */
    @Nullable
    public OpenDialoguesTarget getDialogue() {
        return dialogue;
    }

    /**
     * @return each item's requested quantity, in order.
     */
    @Nonnull
    public int[] quantities() {
        int[] quantities = new int[items.length];
        for (int i = 0; i < items.length; i++) quantities[i] = items[i].quantity;
        return quantities;
    }
}
