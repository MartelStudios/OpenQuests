package com.martelstudios.openquests.extension.visibility;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestVisibility;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Objects;

/**
 * Lists a quest only when every visibility it combines would, such as started and inside its period.
 */
public final class AllVisibility extends QuestVisibility {

    public static final String TYPE = "All";

    public static final BuilderCodec<AllVisibility> CODEC = BuilderCodec.builder(AllVisibility.class, AllVisibility::new)
                                                                        .append(new KeyedCodec<>("Of", new ArrayCodec<>(QuestVisibility.CODEC, QuestVisibility[]::new), true), (all, of) -> all.of = of, all -> all.of)
                                                                        .addValidator(Validators.nonNull())
                                                                        .documentation("Visibilities that must all list the quest: names such as WhenStarted, or objects with a Type.")
                                                                        .add()
                                                                        .validator((all, results) -> {
                                                                            if (all.of != null && all.of.length == 0) results.fail("Of must list at least one visibility");
                                                                        })
                                                                        .documentation("Lists the quest only when every visibility listed would.")
                                                                        .build();

    private QuestVisibility[] of;

    private AllVisibility() {}

    AllVisibility(@Nonnull QuestVisibility... of) {
        this.of = of;
    }

    @Override
    public boolean isReachedBy(@Nullable AbstractQuestProgression<?> quest) {
        return Arrays.stream(of).allMatch(visibility -> visibility.isReachedBy(quest));
    }

    @Override
    public boolean isReachedByOutcome(@Nullable QuestState outcome) {
        return Arrays.stream(of).allMatch(visibility -> visibility.isReachedByOutcome(outcome));
    }

    @Override
    public boolean isReachedByNext() {
        return Arrays.stream(of).allMatch(QuestVisibility::isReachedByNext);
    }

    @Nonnull
    @Override
    public QuestVisibility forAsset(@Nonnull OpenQuestAsset asset) {
        return new AllVisibility(Arrays.stream(of).map(visibility -> visibility.forAsset(asset)).toArray(QuestVisibility[]::new));
    }

    @Nullable
    @Override
    public String validate(@Nonnull OpenQuestAsset asset) {
        return Arrays.stream(of).map(visibility -> visibility.validate(asset)).filter(Objects::nonNull).findFirst().orElse(null);
    }
}
