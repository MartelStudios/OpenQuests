package com.martelstudios.openquests.extension.constraints.time;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.martelstudios.openquests.core.constraints.AssignmentRequest;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;

import javax.annotation.Nonnull;
import java.time.Instant;
import java.util.UUID;

/**
 * Ends every quest made from the asset at one moment, whenever it started: the close of an event.
 * Written as an ISO-8601 instant, {@code "2026-12-31T23:00:00Z"}.
 */
public class OpenQuestsDeadlineConstraint extends ExpiringConstraint {

    public static final BuilderCodec<OpenQuestsDeadlineConstraint> CODEC = BuilderCodec.builder(OpenQuestsDeadlineConstraint.class, OpenQuestsDeadlineConstraint::new, ExpiringConstraint.BASE_CODEC)
                                                                             .append(new KeyedCodec<>("At", Codec.INSTANT, true), (constraint, at) -> constraint.at = at, constraint -> constraint.at)
                                                                             .addValidator(Validators.nonNull())
                                                                             .documentation("Expiration instant in ISO 8601 format, after which the quest can no longer be assigned.")
                                                                             .add()
                                                                             .documentation("Sets a fixed expiration time for quests from the asset.")
                                                                             .build();

    protected Instant at;

    protected OpenQuestsDeadlineConstraint() {}

    /**
     * Nothing is handed out once the moment has passed: it would only end a few seconds later.
     */
    @Override
    public boolean allowsAssignment(@Nonnull AssignmentRequest request) {
        return request.getNow().isBefore(at);
    }

    @Nonnull
    @Override
    public Instant getDeadline(@Nonnull AbstractQuestProgression<?> quest) {
        return at;
    }

    /**
     * @return the moment every quest from the asset ends.
     */
    @Nonnull
    public Instant getAt() {
        return at;
    }
}
