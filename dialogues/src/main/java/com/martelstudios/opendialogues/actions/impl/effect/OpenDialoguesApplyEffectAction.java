package com.martelstudios.opendialogues.actions.impl.effect;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opendialogues.actions.DialogueAction;
import com.martelstudios.opendialogues.api.DialogueContext;

import javax.annotation.Nonnull;

/**
 * Puts one of the game's entity effects on the player, for the effect's own duration and overlap
 * behavior. The dialogue stays open.
 */
public class OpenDialoguesApplyEffectAction extends DialogueAction {

    public static final String TYPE = "ApplyEffect";

    public static final BuilderCodec<OpenDialoguesApplyEffectAction> CODEC = BuilderCodec.builder(OpenDialoguesApplyEffectAction.class, OpenDialoguesApplyEffectAction::new, DialogueAction.BASE_CODEC)
                                                                                         .append(new KeyedCodec<>("Effect", Codec.STRING, true), (action, effect) -> action.effect = effect, action -> action.effect)
                                                                                         .addValidator(Validators.nonNull())
                                                                                         .addValidatorLate(() -> EntityEffect.VALIDATOR_CACHE.getValidator().late())
                                                                                         .documentation("Asset ID of the entity effect to apply, for its own duration.")
                                                                                         .add()
                                                                                         .documentation("Applies an entity effect to the player while leaving the conversation open.")
                                                                                         .build();

    private String effect;

    /**
     * Applied on the world thread, where the player's components may be changed.
     */
    @Override
    public void execute(@Nonnull DialogueContext context) {
        Ref<EntityStore> ref = context.player().getReference();
        if (ref == null || !ref.isValid()) return;
        Store<EntityStore> store = ref.getStore();
        store.getExternalData().getWorld().execute(() -> {
            if (!ref.isValid()) return;
            EntityEffect asset = EntityEffect.getAssetMap().getAsset(effect);
            EffectControllerComponent controller = store.getComponent(ref, EffectControllerComponent.getComponentType());
            if (asset != null && controller != null) controller.addEffect(ref, asset, store);
        });
    }

    /**
     * @return the id of the effect put on the player.
     */
    public String getEffect() {
        return effect;
    }
}
