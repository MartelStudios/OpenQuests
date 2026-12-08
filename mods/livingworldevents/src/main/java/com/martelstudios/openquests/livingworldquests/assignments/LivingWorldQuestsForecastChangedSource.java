package com.martelstudios.openquests.livingworldquests.assignments;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.codec.codecs.array.ArrayCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.livingworldquests.editor.DataSets;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import com.martelstudios.openquests.livingworldquests.spec.ForecastSpec;

import javax.annotation.Nullable;
import java.util.Set;

/** Offers an assignment to a world's players when an event's outlook starts to match. */
public final class LivingWorldQuestsForecastChangedSource extends AssignmentSource {

    public static final BuilderCodec<LivingWorldQuestsForecastChangedSource> CODEC =
        BuilderCodec.builder(LivingWorldQuestsForecastChangedSource.class, LivingWorldQuestsForecastChangedSource::new,
                AssignmentSource.BASE_CODEC)
            .append(new KeyedCodec<>("Event", Codec.STRING, true), (source, event) -> source.event = event, source -> source.event)
            .addValidator(Validators.nonNull())
            .metadata(DataSets.EVENT_DROPDOWN)
            .documentation("ID of the event whose forecast offers the assignment.")
            .add()
            .append(new KeyedCodec<>("Kinds", new ArrayCodec<>(new EnumCodec<>(ForecastKind.class), ForecastKind[]::new)),
                (source, kinds) -> source.kinds = kinds, source -> source.kinds)
            .documentation("Forecast kinds that offer the assignment, with an empty list accepting any kind.")
            .add()
            .append(new KeyedCodec<>("MinChance", Codec.DOUBLE), (source, min) -> source.minChance = min, source -> source.minChance)
            .documentation("Inclusive minimum chance from 0 to 1, which only Chance, Called and Overdue forecasts carry, unset by default.")
            .add()
            .validator((source, results) -> {
                if (source.minChance != null && (source.minChance < 0 || source.minChance > 1)) {
                    results.fail("MinChance must be between 0 and 1.");
                }
            })
            .documentation("Offers quests to the players of a world when a Living World Events forecast starts to match.")
            .build();

    private String event;
    private ForecastKind[] kinds = new ForecastKind[0];
    @Nullable
    private Double minChance;

    /** Makes the authored event ID available to reference validation. */
    public String getEvent() {
        return event;
    }

    /** Gives the episode memory a value identity that survives asset reloads. */
    public ForecastSpec spec() {
        return new ForecastSpec(event, Set.of(kinds), minChance);
    }

    /** A forecast episode lasts, so each holder is handed it once while it does. */
    @Override
    public boolean instant() {
        return false;
    }

    /** Lets a world scope use the forecast's world as its holder. */
    @Override
    public boolean placed() {
        return true;
    }

    /** Lets a world group include any world with a forecast. */
    @Override
    public boolean happensIn(World world) {
        return true;
    }
}
